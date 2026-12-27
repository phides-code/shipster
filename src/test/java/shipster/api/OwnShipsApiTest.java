package shipster.api;

import static org.junit.jupiter.api.Assertions.assertEquals;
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
import shipster.domain.Universe;

class OwnShipsApiTest {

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
    void listsOnlyTheCallersShips() throws Exception {
        String philosopherToken = register("PHILOSOPHER");
        String skepticToken = register("SKEPTIC");

        assertOnlyStarterShip(getMyShips(philosopherToken), "PHILOSOPHER-1");
        assertOnlyStarterShip(getMyShips(skepticToken), "SKEPTIC-1");
    }

    @Test
    void readsOneOfTheCallersShips() throws Exception {
        String token = register("PHILOSOPHER");

        HttpResponse<String> response = getMyShip(token, "PHILOSOPHER-1");

        assertEquals(200, response.statusCode());
        assertStarterShip(JSON.readTree(response.body()), "PHILOSOPHER-1");
    }

    @Test
    void anotherAgentsShipLooksLikeAnUnknownShip() throws Exception {
        String philosopherToken = register("PHILOSOPHER");
        register("SKEPTIC");

        HttpResponse<String> otherAgentsShip = getMyShip(philosopherToken, "SKEPTIC-1");
        HttpResponse<String> unknownShip = getMyShip(philosopherToken, "NO-SUCH-SHIP");

        assertNotFound(otherAgentsShip);
        assertNotFound(unknownShip);
        assertEquals(unknownShip.body(), otherAgentsShip.body());
    }

    private String register(String callsign) throws Exception {
        HttpResponse<String> response = postRegister("{\"callsign\":\"" + callsign + "\"}");
        assertEquals(201, response.statusCode());
        return JSON.readTree(response.body()).path("token").asText();
    }

    private HttpResponse<String> getMyShips(String token) throws Exception {
        return get("/my/ships", token);
    }

    private HttpResponse<String> getMyShip(String token, String ship) throws Exception {
        return get("/my/ships/" + ship, token);
    }

    private HttpResponse<String> get(String path, String token) throws Exception {
        URI uri = URI.create("http://localhost:" + server.port() + path);
        HttpRequest request = HttpRequest.newBuilder(uri)
                .header("Authorization", "Bearer " + token)
                .GET()
                .build();
        return HttpClient.newHttpClient().send(request, HttpResponse.BodyHandlers.ofString());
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

    private HttpResponse<String> postRegister(String body) throws Exception {
        URI uri = URI.create("http://localhost:" + server.port() + "/register");
        HttpRequest request = HttpRequest.newBuilder(uri)
                .header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(body))
                .build();
        return HttpClient.newHttpClient().send(request, HttpResponse.BodyHandlers.ofString());
    }
}
