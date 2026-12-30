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

class OwnShipsApiTest {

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
    void listsOnlyTheCallersShips() throws Exception {
        String philosopherToken = client.register("PHILOSOPHER");
        String skepticToken = client.register("SKEPTIC");

        assertOnlyStarterShip(client.get("/my/ships", "Bearer " + philosopherToken), "PHILOSOPHER-1");
        assertOnlyStarterShip(client.get("/my/ships", "Bearer " + skepticToken), "SKEPTIC-1");
    }

    @Test
    void readsOneOfTheCallersShips() throws Exception {
        String token = client.register("PHILOSOPHER");

        HttpResponse<String> response = client.get("/my/ships/PHILOSOPHER-1", "Bearer " + token);

        assertEquals(200, response.statusCode());
        assertStarterShip(JSON.readTree(response.body()), "PHILOSOPHER-1");
    }

    @Test
    void anotherAgentsShipLooksLikeAnUnknownShip() throws Exception {
        String philosopherToken = client.register("PHILOSOPHER");
        client.register("SKEPTIC");

        HttpResponse<String> otherAgentsShip =
                client.get("/my/ships/SKEPTIC-1", "Bearer " + philosopherToken);
        HttpResponse<String> unknownShip =
                client.get("/my/ships/NO-SUCH-SHIP", "Bearer " + philosopherToken);

        assertNotFound(otherAgentsShip);
        assertNotFound(unknownShip);
        assertEquals(unknownShip.body(), otherAgentsShip.body());
    }

    private static void assertOnlyStarterShip(HttpResponse<String> response, String symbol)
            throws Exception {
        assertEquals(200, response.statusCode());
        JsonNode ships = JSON.readTree(response.body());
        assertTrue(ships.isArray());
        assertEquals(1, ships.size());
        assertStarterShip(ships.get(0), symbol);
    }

    private static void assertNotFound(HttpResponse<String> response) throws Exception {
        assertEquals(404, response.statusCode());
        JsonNode error = JSON.readTree(response.body()).path("error");
        assertEquals("NOT_FOUND", error.path("code").asText());
        assertFalse(error.path("message").asText().isBlank());
    }

    private static void assertStarterShip(JsonNode ship, String symbol) {
        assertEquals(symbol, ship.path("symbol").asText());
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
}
