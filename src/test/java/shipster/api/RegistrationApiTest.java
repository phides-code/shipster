package shipster.api;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;
import shipster.domain.Universe;

class RegistrationApiTest {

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
    void registeringReturnsATokenTheAgentAndItsShip() throws Exception {
        HttpResponse<String> response = postRegister("{\"callsign\":\"PHILOSOPHER\"}");

        assertEquals(201, response.statusCode());

        JsonNode body = JSON.readTree(response.body());
        assertFalse(body.path("token").asText().isBlank());

        JsonNode agent = body.path("agent");
        assertEquals("PHILOSOPHER", agent.path("callsign").asText());
        assertEquals(1_000, agent.path("credits").asInt());

        JsonNode ship = body.path("ship");
        assertEquals("PHILOSOPHER-1", ship.path("symbol").asText());
        assertEquals("SMALL", ship.path("class").asText());
        assertEquals("IDLE", ship.path("status").asText());
        assertEquals(40, ship.path("holdCapacity").asInt());
        assertEquals(100, ship.path("tankCapacity").asInt());
        assertEquals(20, ship.path("cruiseSpeed").asInt());
        assertEquals(50, ship.path("tankHydrogen").asInt());
        assertTrue(ship.path("cargo").isArray());
        assertEquals(0, ship.path("cargo").size());
        assertEquals("SOL", ship.path("location").path("system").asText());
        assertEquals("SOL-STATION", ship.path("location").path("waypoint").asText());
    }

    @ParameterizedTest
    @CsvSource({
            "AB, 400",
            "ABCDEFGHIJKLM, 400",
            "ABC, 201",
            "ABCDEFGHIJKL, 201",
            "philosopher, 400",
            "PHI LOSOPHER, 400"
    })
    void callsignMustMatchTheFormat(String callsign, int expectedStatus) throws Exception {
        HttpResponse<String> response = postRegister("{\"callsign\":\"" + callsign + "\"}");

        if (expectedStatus == 400) {
            assertError(response, 400, "INVALID_REQUEST");
            return;
        }
        assertEquals(expectedStatus, response.statusCode());
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "{",
            "",
            "{}",
            "null"
    })
    void unreadableRegistrationIsRefused(String body) throws Exception {
        HttpResponse<String> response = postRegister(body);

        assertError(response, 400, "INVALID_REQUEST");
    }

    @Test
    void duplicateCallsignReturnsConflict() throws Exception {
        HttpResponse<String> first = postRegister("{\"callsign\":\"PHILOSOPHER\"}");
        assertEquals(201, first.statusCode());

        HttpResponse<String> response = postRegister("{\"callsign\":\"PHILOSOPHER\"}");

        assertError(response, 409, "CALLSIGN_TAKEN");
    }

    private static void assertError(HttpResponse<String> response, int status, String code)
            throws Exception {
        assertEquals(status, response.statusCode());
        JsonNode error = JSON.readTree(response.body()).path("error");
        assertEquals(code, error.path("code").asText());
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
