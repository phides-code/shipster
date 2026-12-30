package shipster.api;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.fasterxml.jackson.databind.ObjectMapper;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import shipster.domain.Universe;

final class ApiTestClient {

    private static final int ANY_FREE_PORT = 0;
    private static final ObjectMapper JSON = new ObjectMapper();

    private final ApiServer server;
    private final HttpClient http = HttpClient.newHttpClient();

    ApiTestClient() {
        server = new ApiServer(Universe.milestoneOne());
        server.start(ANY_FREE_PORT);
    }

    void stop() {
        server.stop();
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
