package shipster.api;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import java.net.http.HttpResponse;
import java.util.HashSet;
import java.util.Set;
import java.util.stream.Stream;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.ValueSource;

class SystemsApiTest {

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
    void listsSystemsWithTheirCoordinates() throws Exception {
        String token = client.register("PHILOSOPHER");

        HttpResponse<String> response = client.get("/systems", "Bearer " + token);

        assertEquals(200, response.statusCode());
        JsonNode systems = JSON.readTree(response.body());
        assertTrue(systems.isArray());
        assertEquals(3, systems.size());
        assertSystem(
                findSystem(systems, "SOL"),
                "SOL",
                0, 0, 0,
                Set.of("SOL-GATE", "SOL-STATION", "EARTH", "SOL-BELT"));
        assertSystem(
                findSystem(systems, "PROXIMA"),
                "PROXIMA",
                10, 0, 0,
                Set.of("PROXIMA-GATE", "PROXIMA-B", "PROXIMA-BELT"));
        assertSystem(
                findSystem(systems, "SIRIUS"),
                "SIRIUS",
                0, 18, 0,
                Set.of("SIRIUS-GATE", "SIRIUS-STATION", "SIRIUS-B", "SIRIUS-BELT"));
    }

    @Test
    void readsOneSystem() throws Exception {
        String token = client.register("PHILOSOPHER");

        HttpResponse<String> response = client.get("/systems/SOL", "Bearer " + token);

        assertEquals(200, response.statusCode());
        assertSystem(
                JSON.readTree(response.body()),
                "SOL",
                0, 0, 0,
                Set.of("SOL-GATE", "SOL-STATION", "EARTH", "SOL-BELT"));
    }

    @Test
    void listsWaypointsInSol() throws Exception {
        String token = client.register("PHILOSOPHER");

        HttpResponse<String> response = client.get("/systems/SOL/waypoints", "Bearer " + token);

        assertEquals(200, response.statusCode());
        JsonNode waypoints = JSON.readTree(response.body());
        assertTrue(waypoints.isArray());
        assertEquals(4, waypoints.size());

        JsonNode gate = findWaypoint(waypoints, "SOL-GATE");
        assertWaypointDetails(gate, "SOL-GATE", "JUMP_GATE", 0, 0, 0);
        assertOnlyCapability(gate, "jumpGate");

        JsonNode station = findWaypoint(waypoints, "SOL-STATION");
        assertWaypointDetails(station, "SOL-STATION", "STATION", 2, 0, 0);
        assertOnlyCapability(station, "market");

        JsonNode earth = findWaypoint(waypoints, "EARTH");
        assertWaypointDetails(earth, "EARTH", "PLANET", 0, 2, 0);
        assertOnlyCapability(earth, "mineable");

        JsonNode belt = findWaypoint(waypoints, "SOL-BELT");
        assertWaypointDetails(belt, "SOL-BELT", "ASTEROID_FIELD", 2, 2, 0);
        assertOnlyCapability(belt, "mineable");
    }

    @Test
    void solStationReportsAMarketAndItsPopulation() throws Exception {
        String token = client.register("PHILOSOPHER");

        HttpResponse<String> response =
                client.get("/systems/SOL/waypoints/SOL-STATION", "Bearer " + token);

        assertEquals(200, response.statusCode());
        JsonNode station = JSON.readTree(response.body());
        assertWaypointDetails(station, "SOL-STATION", "STATION", 2, 0, 0);
        assertEquals(1_000, station.path("population").asInt());
        assertOnlyCapability(station, "market");
    }

    @Test
    void earthReportsAMineablePlanetWithNoMarket() throws Exception {
        String token = client.register("PHILOSOPHER");

        HttpResponse<String> response = client.get("/systems/SOL/waypoints/EARTH", "Bearer " + token);

        assertEquals(200, response.statusCode());
        JsonNode earth = JSON.readTree(response.body());
        assertWaypointDetails(earth, "EARTH", "PLANET", 0, 2, 0);
        assertEquals(10_000, earth.path("population").asInt());
        assertOnlyCapability(earth, "mineable");
    }

    @Test
    void solBeltReportsIronOreAndHydrogenStock() throws Exception {
        String token = client.register("PHILOSOPHER");

        HttpResponse<String> beltResponse =
                client.get("/systems/SOL/waypoints/SOL-BELT", "Bearer " + token);
        HttpResponse<String> stationResponse =
                client.get("/systems/SOL/waypoints/SOL-STATION", "Bearer " + token);

        assertEquals(200, beltResponse.statusCode());
        JsonNode belt = JSON.readTree(beltResponse.body());
        assertWaypointDetails(belt, "SOL-BELT", "ASTEROID_FIELD", 2, 2, 0);
        JsonNode mineSite = belt.path("mineSite");
        assertTrue(mineSite.isObject());
        assertStock(mineSite, "IRON_ORE", 200, 200);
        assertStock(mineSite, "HYDROGEN", 200, 200);
        assertEquals(2, mineSite.path("stocks").size());

        assertEquals(200, stationResponse.statusCode());
        JsonNode station = JSON.readTree(stationResponse.body());
        assertTrue(station.path("mineSite").isNull());
    }

    @Test
    void earthReportsHydrogenAndFoodStock() throws Exception {
        String token = client.register("PHILOSOPHER");

        HttpResponse<String> response = client.get("/systems/SOL/waypoints/EARTH", "Bearer " + token);

        assertEquals(200, response.statusCode());
        JsonNode mineSite = JSON.readTree(response.body()).path("mineSite");
        assertTrue(mineSite.isObject());
        assertStock(mineSite, "HYDROGEN", 200, 200);
        assertStock(mineSite, "FOOD", 200, 200);
        assertEquals(2, mineSite.path("stocks").size());
    }

    @ParameterizedTest
    @ValueSource(strings = {"SOL-BELT", "SOL-GATE"})
    void unpopulatedWaypointReportsNullPopulation(String waypoint) throws Exception {
        String token = client.register("PHILOSOPHER");

        HttpResponse<String> response =
                client.get("/systems/SOL/waypoints/" + waypoint, "Bearer " + token);

        assertEquals(200, response.statusCode());
        assertTrue(JSON.readTree(response.body()).path("population").isNull());
    }

    @Test
    void unknownWaypointIsNotFound() throws Exception {
        String token = client.register("PHILOSOPHER");

        assertNotFound(client.get("/systems/SOL/waypoints/NO-SUCH-PLACE", "Bearer " + token));
        assertNotFound(client.get("/systems/PROXIMA/waypoints/EARTH", "Bearer " + token));
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "/systems/NOPE",
            "/systems/NOPE/waypoints",
            "/systems/NOPE/waypoints/EARTH"
    })
    void unknownSystemIsNotFound(String path) throws Exception {
        String token = client.register("PHILOSOPHER");

        HttpResponse<String> response = client.get(path, "Bearer " + token);

        assertNotFound(response);
    }

    @ParameterizedTest
    @MethodSource("mapReads")
    void missingOrUnknownTokenIsRefused(String path) throws Exception {
        assertUnauthorized(client.get(path));
        assertUnauthorized(client.get(path, "Bearer not-a-real-token"));
    }

    static Stream<String> mapReads() {
        return Stream.of(
                "/systems",
                "/systems/SOL",
                "/systems/SOL/waypoints",
                "/systems/SOL/waypoints/EARTH");
    }

    private static void assertNotFound(HttpResponse<String> response) throws Exception {
        assertEquals(404, response.statusCode());
        JsonNode error = JSON.readTree(response.body()).path("error");
        assertEquals("NOT_FOUND", error.path("code").asText());
        assertFalse(error.path("message").asText().isBlank());
    }

    private static void assertUnauthorized(HttpResponse<String> response) throws Exception {
        assertEquals(401, response.statusCode());
        JsonNode error = JSON.readTree(response.body()).path("error");
        assertEquals("UNAUTHORIZED", error.path("code").asText());
        assertFalse(error.path("message").asText().isBlank());
    }

    private static void assertSystem(
            JsonNode system,
            String symbol,
            double x,
            double y,
            double z,
            Set<String> waypointSymbols) {
        assertEquals(symbol, system.path("symbol").asText());
        JsonNode coordinates = system.path("coordinates");
        assertCoordinate(x, coordinates.path("x"));
        assertCoordinate(y, coordinates.path("y"));
        assertCoordinate(z, coordinates.path("z"));
        Set<String> listed = new HashSet<>();
        for (JsonNode waypoint : system.path("waypointSymbols")) {
            listed.add(waypoint.asText());
        }
        assertEquals(waypointSymbols, listed);
    }

    private static void assertCoordinate(double expected, JsonNode coordinate) {
        // asDouble() reads a missing field as 0, which would hide a missing coordinate.
        assertTrue(coordinate.isNumber(), "Coordinate is not a number: " + coordinate);
        assertEquals(expected, coordinate.asDouble());
    }

    private static void assertOnlyCapability(JsonNode waypoint, String expected) {
        ObjectNode expectedCapabilities = JSON.createObjectNode()
                .put("mineable", false)
                .put("market", false)
                .put("jumpGate", false)
                .put(expected, true);
        assertEquals(expectedCapabilities, waypoint.path("capabilities"));
    }

    private static void assertStock(JsonNode mineSite, String good, int current, int max) {
        for (JsonNode stock : mineSite.path("stocks")) {
            if (good.equals(stock.path("good").asText())) {
                assertTrue(stock.path("current").isNumber());
                assertTrue(stock.path("max").isNumber());
                assertEquals(current, stock.path("current").asInt());
                assertEquals(max, stock.path("max").asInt());
                return;
            }
        }
        throw new AssertionError("Mine site has no stock for " + good);
    }

    private static void assertWaypointDetails(
            JsonNode waypoint, String symbol, String type, double x, double y, double z) {
        assertEquals(symbol, waypoint.path("symbol").asText());
        assertEquals("SOL", waypoint.path("system").asText());
        assertEquals(type, waypoint.path("type").asText());
        JsonNode coordinates = waypoint.path("coordinates");
        assertCoordinate(x, coordinates.path("x"));
        assertCoordinate(y, coordinates.path("y"));
        assertCoordinate(z, coordinates.path("z"));
    }

    private static JsonNode findWaypoint(JsonNode waypoints, String symbol) {
        for (JsonNode waypoint : waypoints) {
            if (symbol.equals(waypoint.path("symbol").asText())) {
                return waypoint;
            }
        }
        throw new AssertionError("Waypoint not listed: " + symbol);
    }

    private static JsonNode findSystem(JsonNode systems, String symbol) {
        for (JsonNode system : systems) {
            if (symbol.equals(system.path("symbol").asText())) {
                return system;
            }
        }
        throw new AssertionError("System not listed: " + symbol);
    }
}
