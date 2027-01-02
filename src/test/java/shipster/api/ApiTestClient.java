package shipster.api;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.fasterxml.jackson.databind.ObjectMapper;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.file.Files;
import java.nio.file.Path;
import shipster.ShipsterServer;

final class ApiTestClient {

    private static final int ANY_FREE_PORT = 0;
    private static final ObjectMapper JSON = new ObjectMapper();

    private final ApiServer server;
    private final Path temporaryDatabase;
    private final HttpClient http = HttpClient.newHttpClient();

    /** Starts a server on a new database that is deleted on {@link #stop()}. */
    ApiTestClient() {
        temporaryDatabase = createTemporaryDatabase();
        server = start(temporaryDatabase);
    }

    /** Starts a server on {@code database}, which outlives this client. */
    ApiTestClient(Path database) {
        temporaryDatabase = null;
        server = start(database);
    }

    void stop() {
        server.stop();
        if (temporaryDatabase != null) {
            try {
                Files.deleteIfExists(temporaryDatabase);
            } catch (IOException exception) {
                throw new UncheckedIOException(exception);
            }
        }
    }

    private static ApiServer start(Path database) {
        ApiServer server = ShipsterServer.create(database);
        server.start(ANY_FREE_PORT);
        return server;
    }

    private static Path createTemporaryDatabase() {
        try {
            return Files.createTempFile("shipster-test", ".db");
        } catch (IOException exception) {
            throw new UncheckedIOException(exception);
        }
    }

    HttpResponse<String> postRegister(String body) throws Exception {
        HttpRequest request = HttpRequest.newBuilder(uri("/register"))
                .header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(body))
                .build();
        return http.send(request, HttpResponse.BodyHandlers.ofString());
    }

    String register(String callsign) throws Exception {
        HttpResponse<String> response = postRegister("{\"callsign\":\"" + callsign + "\"}");
        assertEquals(201, response.statusCode());
        return JSON.readTree(response.body()).path("token").asText();
    }

    HttpResponse<String> get(String path) throws Exception {
        return get(path, null);
    }

    HttpResponse<String> get(String path, String authorization) throws Exception {
        HttpRequest.Builder request = HttpRequest.newBuilder(uri(path)).GET();
        if (authorization != null) {
            request.header("Authorization", authorization);
        }
        return http.send(request.build(), HttpResponse.BodyHandlers.ofString());
    }

    private URI uri(String path) {
        return URI.create("http://localhost:" + server.port() + path);
    }
}
