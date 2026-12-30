package shipster.api;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.util.stream.Stream;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;
import shipster.domain.Universe;

class AuthenticationApiTest {

    private static final int ANY_FREE_PORT = 0;
    private static final ObjectMapper JSON = new ObjectMapper();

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
    void tokenIdentifiesItsAgent() throws Exception {
        String philosopherToken = register("PHILOSOPHER");
        String skepticToken = register("SKEPTIC");

        assertAgent(getMyAgent(philosopherToken), "PHILOSOPHER");
        assertAgent(getMyAgent(skepticToken), "SKEPTIC");
    }

    @ParameterizedTest
    @MethodSource("myReads")
    void missingOrInvalidTokenIsRefused(String path) throws Exception {
        String token = register("PHILOSOPHER");

        assertUnauthorized(get(path, null));
        assertUnauthorized(get(path, "Basic " + token));
        assertUnauthorized(get(path, "Bearer not-a-real-token"));
    }

    @ParameterizedTest
    @MethodSource("myReads")
    void tokenIsShownOnlyAtRegistration(String path) throws Exception {
        String token = register("PHILOSOPHER");

        assertTokenAbsent(get(path, "Bearer " + token), token);
    }

    static Stream<String> myReads() {
        return Stream.of("/my/agent", "/my/ships", "/my/ships/PHILOSOPHER-1");
    }

    private String register(String callsign) throws Exception {
        HttpResponse<String> response = postRegister("{\"callsign\":\"" + callsign + "\"}");
        assertEquals(201, response.statusCode());
        return JSON.readTree(response.body()).path("token").asText();
    }

    private HttpResponse<String> getMyAgent(String token) throws Exception {
        return get("/my/agent", "Bearer " + token);
    }

    private HttpResponse<String> get(String path, String authorization) throws Exception {
        URI uri = URI.create("http://localhost:" + server.port() + path);
        HttpRequest.Builder request = HttpRequest.newBuilder(uri).GET();
        if (authorization != null) {
            request.header("Authorization", authorization);
        }
        return HttpClient.newHttpClient().send(request.build(), HttpResponse.BodyHandlers.ofString());
    }

    private static void assertUnauthorized(HttpResponse<String> response) throws Exception {
        assertEquals(401, response.statusCode());
        JsonNode error = JSON.readTree(response.body()).path("error");
        assertEquals("UNAUTHORIZED", error.path("code").asText());
    }

    private static void assertTokenAbsent(HttpResponse<String> response, String token) {
        assertEquals(200, response.statusCode());
        assertFalse(response.body().contains(token));
    }

    private static void assertAgent(HttpResponse<String> response, String callsign) throws Exception {
        assertEquals(200, response.statusCode());
        JsonNode agent = JSON.readTree(response.body());
        assertEquals(callsign, agent.path("callsign").asText());
        assertEquals(1_000, agent.path("credits").asInt());
    }

    private HttpResponse<String> postRegister(String body) throws Exception {
        URI uri = URI.create("http://localhost:" + server.port() + "/register");
        HttpRequest request = HttpRequest.newBuilder(uri)
                .header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(body))
                .build();
        return HttpClient.newHttpClient().send(request, HttpResponse.BodyHandlers.ofString());
    }
}
