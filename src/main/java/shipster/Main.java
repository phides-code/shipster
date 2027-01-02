package shipster;

import java.nio.file.Path;
import shipster.api.ApiServer;

public final class Main {

    private static final int PORT = 8080;
    private static final Path DATABASE = Path.of("shipster.db");

    private Main() {
    }

    public static void main(String[] args) {
        ApiServer server = ShipsterServer.create(DATABASE);
        Runtime.getRuntime().addShutdownHook(new Thread(server::stop));
        server.start(PORT);
    }
}
