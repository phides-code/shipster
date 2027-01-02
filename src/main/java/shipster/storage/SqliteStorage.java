package shipster.storage;

import java.nio.file.Path;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import shipster.api.RegistrationStore;
import shipster.api.StorageException;
import shipster.domain.Agent;
import shipster.domain.SavedAgentSource;
import shipster.domain.Ship;
import shipster.domain.ShipClass;
import shipster.domain.ShipStatus;
import shipster.domain.Waypoint;

public final class SqliteStorage implements SavedAgentSource, RegistrationStore {

    private final Connection connection;

    public SqliteStorage(Path database) {
        try {
            connection = DriverManager.getConnection("jdbc:sqlite:" + database);
            createTables();
        } catch (SQLException exception) {
            throw new IllegalStateException("Could not open database " + database, exception);
        }
    }

    @Override
    public void save(Agent agent, String tokenHash) {
        try {
            inTransaction(() -> {
                insertAgent(agent);
                for (Ship ship : agent.ships()) {
                    insertShip(agent.callsign(), ship);
                }
                insertTokenHash(agent.callsign(), tokenHash);
            });
        } catch (SQLException exception) {
            throw new StorageException("Could not save agent " + agent.callsign(), exception);
        }
    }

    private void inTransaction(SqlWork work) throws SQLException {
        execute("BEGIN");
        try {
            work.run();
            execute("COMMIT");
        } catch (SQLException | RuntimeException exception) {
            rollback(exception);
            throw exception;
        }
    }

    private void rollback(Exception cause) {
        try {
            execute("ROLLBACK");
        } catch (SQLException exception) {
            cause.addSuppressed(exception);
        }
    }

    private void execute(String sql) throws SQLException {
        try (Statement statement = connection.createStatement()) {
            statement.execute(sql);
        }
    }

    @Override
    public Map<String, String> callsignsByTokenHash() {
        Map<String, String> callsigns = new HashMap<>();
        try (Statement statement = connection.createStatement();
                ResultSet rows = statement.executeQuery("SELECT token_hash, callsign FROM token")) {
            while (rows.next()) {
                callsigns.put(rows.getString("token_hash"), rows.getString("callsign"));
            }
        } catch (SQLException exception) {
            throw new IllegalStateException("Could not load tokens", exception);
        }
        return callsigns;
    }

    @Override
    public List<Agent> load(Function<String, Waypoint> waypoints) {
        List<Agent> agents = new ArrayList<>();
        try (Statement statement = connection.createStatement();
                ResultSet rows = statement.executeQuery("SELECT callsign, credits FROM agent")) {
            while (rows.next()) {
                String callsign = rows.getString("callsign");
                agents.add(Agent.restore(
                        callsign, rows.getInt("credits"), loadShips(callsign, waypoints)));
            }
        } catch (SQLException exception) {
            throw new IllegalStateException("Could not load agents", exception);
        }
        return agents;
    }

    @Override
    public void close() {
        try {
            connection.close();
        } catch (SQLException exception) {
            throw new IllegalStateException("Could not close database", exception);
        }
    }

    private void createTables() throws SQLException {
        try (Statement statement = connection.createStatement()) {
            statement.execute("""
                    CREATE TABLE IF NOT EXISTS agent (
                        callsign TEXT PRIMARY KEY,
                        credits INTEGER NOT NULL
                    )""");
            statement.execute("""
                    CREATE TABLE IF NOT EXISTS ship (
                        symbol TEXT PRIMARY KEY,
                        callsign TEXT NOT NULL,
                        ship_class TEXT NOT NULL,
                        status TEXT NOT NULL,
                        waypoint TEXT NOT NULL,
                        tank_hydrogen INTEGER NOT NULL
                    )""");
            statement.execute("""
                    CREATE TABLE IF NOT EXISTS token (
                        token_hash TEXT PRIMARY KEY,
                        callsign TEXT NOT NULL
                    )""");
        }
    }

    private void insertAgent(Agent agent) throws SQLException {
        try (PreparedStatement insert = connection.prepareStatement(
                "INSERT INTO agent (callsign, credits) VALUES (?, ?)")) {
            insert.setString(1, agent.callsign());
            insert.setInt(2, agent.credits());
            insert.executeUpdate();
        }
    }

    private void insertShip(String callsign, Ship ship) throws SQLException {
        try (PreparedStatement insert = connection.prepareStatement("""
                INSERT INTO ship (symbol, callsign, ship_class, status, waypoint, tank_hydrogen)
                VALUES (?, ?, ?, ?, ?, ?)""")) {
            insert.setString(1, ship.symbol());
            insert.setString(2, callsign);
            insert.setString(3, ship.shipClass().name());
            insert.setString(4, ship.status().name());
            insert.setString(5, ship.location().symbol());
            insert.setInt(6, ship.tankHydrogen());
            insert.executeUpdate();
        }
    }

    private void insertTokenHash(String callsign, String tokenHash) throws SQLException {
        try (PreparedStatement insert = connection.prepareStatement(
                "INSERT INTO token (token_hash, callsign) VALUES (?, ?)")) {
            insert.setString(1, tokenHash);
            insert.setString(2, callsign);
            insert.executeUpdate();
        }
    }

    private List<Ship> loadShips(String callsign, Function<String, Waypoint> waypoints)
            throws SQLException {
        List<Ship> ships = new ArrayList<>();
        try (PreparedStatement select = connection.prepareStatement("""
                SELECT symbol, ship_class, status, waypoint, tank_hydrogen
                FROM ship WHERE callsign = ?""")) {
            select.setString(1, callsign);
            try (ResultSet rows = select.executeQuery()) {
                while (rows.next()) {
                    ships.add(Ship.restore(
                            rows.getString("symbol"),
                            ShipClass.valueOf(rows.getString("ship_class")),
                            ShipStatus.valueOf(rows.getString("status")),
                            waypoints.apply(rows.getString("waypoint")),
                            rows.getInt("tank_hydrogen")));
                }
            }
        }
        return ships;
    }

    @FunctionalInterface
    private interface SqlWork {
        void run() throws SQLException;
    }
}
