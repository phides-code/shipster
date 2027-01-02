package shipster.storage;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;

import java.nio.file.Path;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import shipster.domain.Agent;
import shipster.domain.Ship;
import shipster.domain.ShipClass;
import shipster.domain.ShipStatus;
import shipster.domain.Universe;
import shipster.domain.Waypoint;

class SqliteStorageTest {

    @TempDir
    Path directory;

    @Test
    void storedAgentAndShipStateSurviveReopening() {
        Path database = directory.resolve("shipster.db");
        Waypoint earth = Universe.milestoneOne().system("SOL").waypoint("EARTH");
        Ship ship = Ship.restore(
                "PHILOSOPHER-1", ShipClass.SMALL, ShipStatus.EXTRACTING, earth, 20);
        try (SqliteStorage storage = new SqliteStorage(database)) {
            storage.save(Agent.restore("PHILOSOPHER", 750, List.of(ship)), "token-hash");
        }

        Universe restored;
        try (SqliteStorage storage = new SqliteStorage(database)) {
            restored = Universe.milestoneOne(storage);
        }

        Agent agent = restored.agent("PHILOSOPHER");
        assertEquals(750, agent.credits());
        assertEquals(1, agent.ships().size());

        Ship restoredShip = agent.ships().getFirst();
        assertEquals("PHILOSOPHER-1", restoredShip.symbol());
        assertEquals(ShipClass.SMALL, restoredShip.shipClass());
        assertEquals(ShipStatus.EXTRACTING, restoredShip.status());
        assertSame(restored.system("SOL").waypoint("EARTH"), restoredShip.location());
        assertEquals(20, restoredShip.tankHydrogen());
    }
}
