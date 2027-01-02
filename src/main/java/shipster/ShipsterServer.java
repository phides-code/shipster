package shipster;

import java.nio.file.Path;
import shipster.api.ApiServer;
import shipster.domain.Universe;
import shipster.storage.SqliteStorage;

public final class ShipsterServer {

    private ShipsterServer() {
    }

    /**
     * Builds a server from the agents saved in {@code database}.
     * Stopping the server closes the database.
     */
    public static ApiServer create(Path database) {
        SqliteStorage storage = new SqliteStorage(database);
        return new ApiServer(Universe.milestoneOne(storage), storage);
    }
}
