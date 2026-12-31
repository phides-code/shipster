package shipster.api;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.net.http.HttpResponse;
import java.util.HashSet;
import java.util.Set;
import java.util.stream.Stream;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;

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
    void unknownSystemIsNotFound() throws Exception {
        String token = client.register("PHILOSOPHER");

        HttpResponse<String> response = client.get("/systems/NOPE", "Bearer " + token);

        assertNotFound(response);
    }

    @ParameterizedTest
    @MethodSource("mapReads")
    void missingTokenIsRefused(String path) throws Exception {
        assertUnauthorized(client.get(path));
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

    private static JsonNode findSystem(JsonNode systems, String symbol) {
        for (JsonNode system : systems) {
            if (symbol.equals(system.path("symbol").asText())) {
                return system;
            }
        }
        throw new AssertionError("System not listed: " + symbol);
    }
}
