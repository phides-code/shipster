package shipster.api;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.net.http.HttpResponse;
import java.util.stream.Stream;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.ValueSource;

class AuthenticationApiTest {

    private static final ObjectMapper JSON = new ObjectMapper();

    private ApiTestClient client;

    @BeforeEach
    void startClient() {
        client = new ApiTestClient();
    }

    @AfterEach
    void stopClient() {
        client.stop();
    }

    @Test
    void tokenIdentifiesItsAgent() throws Exception {
        String philosopherToken = client.register("PHILOSOPHER");
        String skepticToken = client.register("SKEPTIC");

        assertAgent(client.get("/my/agent", "Bearer " + philosopherToken), "PHILOSOPHER");
        assertAgent(client.get("/my/agent", "Bearer " + skepticToken), "SKEPTIC");
    }

    @ParameterizedTest
    @ValueSource(strings = {"bearer", "BEARER"})
    void bearerSchemeIsAcceptedRegardlessOfCase(String scheme) throws Exception {
        String token = client.register("PHILOSOPHER");

        assertAgent(client.get("/my/agent", scheme + " " + token), "PHILOSOPHER");
    }

    @ParameterizedTest
    @MethodSource("myReads")
    void missingOrInvalidTokenIsRefused(String path) throws Exception {
        String token = client.register("PHILOSOPHER");

        assertUnauthorized(client.get(path, null));
        assertUnauthorized(client.get(path, "Basic " + token));
        assertUnauthorized(client.get(path, "Bearer not-a-real-token"));
    }

    @ParameterizedTest
    @MethodSource("myReads")
    void tokenIsShownOnlyAtRegistration(String path) throws Exception {
        String token = client.register("PHILOSOPHER");

        assertTokenAbsent(client.get(path, "Bearer " + token), token);
    }

    static Stream<String> myReads() {
        return Stream.of("/my/agent", "/my/ships", "/my/ships/PHILOSOPHER-1");
    }

    private static void assertUnauthorized(HttpResponse<String> response) throws Exception {
        assertEquals(401, response.statusCode());
        JsonNode error = JSON.readTree(response.body()).path("error");
        assertEquals("UNAUTHORIZED", error.path("code").asText());
        assertFalse(error.path("message").asText().isBlank());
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
}
