package shipster.api;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.net.http.HttpResponse;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class ApiServerTest {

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
    void healthReportsReadyWithTheNumberOfLoadedSystems() throws Exception {
        HttpResponse<String> response = client.get("/health");

        assertEquals(200, response.statusCode());
        assertEquals("{\"status\":\"UP\",\"systems\":3}", response.body());
    }
}
