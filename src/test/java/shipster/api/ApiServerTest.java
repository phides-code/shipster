package shipster.api;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import shipster.domain.Universe;

class ApiServerTest {

    private static final int ANY_FREE_PORT = 0;

    private ApiServer server;

    @BeforeEach
    void startServer() {
        server = new ApiServer(Universe.milestoneOne());
        server.start(ANY_FREE_PORT);
    }

    @AfterEach
    void stopServer() {
        server.stop();
    }

    @Test
    void healthReportsReadyWithTheNumberOfLoadedSystems() throws Exception {
        HttpResponse<String> response = get("/health");

        assertEquals(200, response.statusCode());
        assertEquals("{\"status\":\"UP\",\"systems\":3}", response.body());
    }

    private HttpResponse<String> get(String path) throws Exception {
        URI uri = URI.create("http://localhost:" + server.port() + path);
        return HttpClient.newHttpClient()
                .send(HttpRequest.newBuilder(uri).build(), HttpResponse.BodyHandlers.ofString());
    }
}
