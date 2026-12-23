package shipster;

import shipster.api.ApiServer;
import shipster.domain.Universe;

public final class Main {

    private static final int PORT = 8080;

    private Main() {
    }

    public static void main(String[] args) {
        ApiServer server = new ApiServer(Universe.milestoneOne());
        Runtime.getRuntime().addShutdownHook(new Thread(server::stop));
        server.start(PORT);
    }
}
