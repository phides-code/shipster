package shipster.api;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.ResultSet;
import java.sql.Statement;
import java.util.HexFormat;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class PersistenceApiTest {

    private static final ObjectMapper JSON = new ObjectMapper();

    @TempDir
    Path directory;

    private Path database;
    private ApiTestClient client;

    @BeforeEach
    void startServer() {
        database = directory.resolve("shipster.db");
        client = new ApiTestClient(database);
    }

    @AfterEach
    void stopServer() {
        client.stop();
    }

    @Test
    void sameTokenReadsTheSameAgentAndShipAfterRestart() throws Exception {
        JsonNode philosopher = register("PHILOSOPHER");
        JsonNode skeptic = register("SKEPTIC");

        restartServer();

        assertReadsRegisteredState(philosopher);
        assertReadsRegisteredState(skeptic);
    }

    @Test
    void databaseHoldsOnlyAHashOfEachToken() throws Exception {
        String token = client.register("PHILOSOPHER");
        client.stop();

        assertEquals(sha256(token), storedTokenHash());
        // ISO-8859-1 maps every byte to a character, so the binary file can be searched as text.
        String contents = Files.readString(database, StandardCharsets.ISO_8859_1);
        assertFalse(contents.contains(token), "The database file contains the raw token");
    }

    @Test
    void callsignTakenBeforeRestartIsStillRefused() throws Exception {
        JsonNode original = register("PHILOSOPHER");
        restartServer();

        HttpResponse<String> response = client.postRegister("{\"callsign\":\"PHILOSOPHER\"}");

        assertEquals(409, response.statusCode());
        assertEquals("CALLSIGN_TAKEN", JSON.readTree(response.body()).at("/error/code").asText());
        assertReadsRegisteredState(original);
    }

    @Test
    void failedSaveAnswersInternalErrorAndLeavesNoAgent() throws Exception {
        execute("""
                CREATE TRIGGER fail_token_insert BEFORE INSERT ON token
                BEGIN SELECT RAISE(ABORT, 'injected failure'); END""");

        HttpResponse<String> response = client.postRegister("{\"callsign\":\"PHILOSOPHER\"}");

        assertEquals(500, response.statusCode());
        String contentType = response.headers().firstValue("Content-Type").orElse("");
        assertEquals("application/json", contentType);
        JsonNode error = JSON.readTree(response.body()).path("error");
        assertEquals("INTERNAL_ERROR", error.path("code").asText());
        assertFalse(error.path("message").asText().isBlank());
        assertFalse(response.body().contains("injected failure"));

        execute("DROP TRIGGER fail_token_insert");
        assertReadsRegisteredState(register("PHILOSOPHER"));
    }

    private void execute(String sql) throws Exception {
        try (Connection connection = DriverManager.getConnection("jdbc:sqlite:" + database);
                Statement statement = connection.createStatement()) {
            statement.execute(sql);
        }
    }

    private static String sha256(String token) throws Exception {
        MessageDigest digest = MessageDigest.getInstance("SHA-256");
        byte[] hash = digest.digest(token.getBytes(StandardCharsets.UTF_8));
        return HexFormat.of().formatHex(hash);
    }

    private String storedTokenHash() throws Exception {
        try (Connection connection = DriverManager.getConnection("jdbc:sqlite:" + database);
                Statement statement = connection.createStatement();
                ResultSet rows = statement.executeQuery("SELECT token_hash FROM token")) {
            assertTrue(rows.next());
            return rows.getString("token_hash");
        }
    }

    private void restartServer() {
        client.stop();
        client = new ApiTestClient(database);
    }

    private JsonNode register(String callsign) throws Exception {
        HttpResponse<String> response =
                client.postRegister("{\"callsign\":\"" + callsign + "\"}");
        assertEquals(201, response.statusCode());
        return JSON.readTree(response.body());
    }

    private void assertReadsRegisteredState(JsonNode registration) throws Exception {
        String authorization = "Bearer " + registration.path("token").asText();
        JsonNode ship = registration.path("ship");

        assertEquals(registration.path("agent"), read("/my/agent", authorization));
        assertEquals(ship, read("/my/ships/" + ship.path("symbol").asText(), authorization));
    }

    private JsonNode read(String path, String authorization) throws Exception {
        HttpResponse<String> response = client.get(path, authorization);
        assertEquals(200, response.statusCode());
        return JSON.readTree(response.body());
    }
}
