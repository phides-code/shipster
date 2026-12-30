package shipster.api;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.net.http.HttpResponse;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class RegistrationApiTest {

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
    void registeringReturnsATokenTheAgentAndItsShip() throws Exception {
        HttpResponse<String> response = client.postRegister("{\"callsign\":\"PHILOSOPHER\"}");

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

    @Test
    void invalidCallsignReturnsBadRequest() throws Exception {
        HttpResponse<String> response = client.postRegister("{\"callsign\":\"AB\"}");

        assertError(response, 400, "INVALID_REQUEST");
    }

    @Test
    void nonStringCallsignIsRefused() throws Exception {
        HttpResponse<String> response = client.postRegister("{\"callsign\":789}");

        assertError(response, 400, "INVALID_REQUEST");
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "{",
            "",
            "{}",
            "null"
    })
    void unreadableRegistrationIsRefused(String body) throws Exception {
        HttpResponse<String> response = client.postRegister(body);

        assertError(response, 400, "INVALID_REQUEST");
    }

    @Test
    void duplicateCallsignReturnsConflict() throws Exception {
        HttpResponse<String> first = client.postRegister("{\"callsign\":\"PHILOSOPHER\"}");
        assertEquals(201, first.statusCode());

        HttpResponse<String> response = client.postRegister("{\"callsign\":\"PHILOSOPHER\"}");

        assertError(response, 409, "CALLSIGN_TAKEN");
    }

    private static void assertError(HttpResponse<String> response, int status, String code)
            throws Exception {
        assertEquals(status, response.statusCode());
        JsonNode error = JSON.readTree(response.body()).path("error");
        assertEquals(code, error.path("code").asText());
        assertFalse(error.path("message").asText().isBlank());
    }
}
