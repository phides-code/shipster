package shipster.api;

import io.javalin.Javalin;
import io.javalin.http.Context;
import shipster.domain.Universe;

public final class ApiServer {

    private final Universe universe;
    private final Javalin http;

    public ApiServer(Universe universe) {
        this.universe = universe;
        this.http = Javalin.create(config -> config.showJavalinBanner = false);
        http.get("/health", this::health);
    }

    /** Port 0 binds any free port; {@link #port()} reports the one chosen. */
    public void start(int port) {
        http.start(port);
    }

    public void stop() {
        http.stop();
    }

    public int port() {
        return http.port();
    }

    private void health(Context context) {
        context.json(new HealthResponse("UP", universe.systemSymbols().size()));
    }

    private record HealthResponse(String status, int systems) {
    }
}
