package shipster.api;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.util.stream.Stream;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Named;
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
    @MethodSource("invalidAuthorizations")
    void missingOrInvalidTokenIsRefused(String authorization) throws Exception {
        HttpResponse<String> response = getMyAgentWithAuthorization(authorization);

        assertEquals(401, response.statusCode());
        JsonNode error = JSON.readTree(response.body()).path("error");
        assertEquals("UNAUTHORIZED", error.path("code").asText());
    }

    static Stream<Named<String>> invalidAuthorizations() {
        return Stream.of(
                Named.of("no header", null),
                Named.of("wrong scheme", "Basic abc"),
                Named.of("unknown token", "Bearer not-a-real-token"));
    }

    private String register(String callsign) throws Exception {
        HttpResponse<String> response = postRegister("{\"callsign\":\"" + callsign + "\"}");
        assertEquals(201, response.statusCode());
        return JSON.readTree(response.body()).path("token").asText();
    }

    private HttpResponse<String> getMyAgent(String token) throws Exception {
        return getMyAgentWithAuthorization("Bearer " + token);
    }

    private HttpResponse<String> getMyAgentWithAuthorization(String authorization) throws Exception {
        URI uri = URI.create("http://localhost:" + server.port() + "/my/agent");
        HttpRequest.Builder request = HttpRequest.newBuilder(uri).GET();
        if (authorization != null) {
            request.header("Authorization", authorization);
        }
        return HttpClient.newHttpClient().send(request.build(), HttpResponse.BodyHandlers.ofString());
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
