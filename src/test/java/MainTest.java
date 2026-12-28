package software.ulpgc.katas;

import io.javalin.Javalin;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;

import static org.junit.jupiter.api.Assertions.*;

class MainTest {
    private static final String NODE_ID = "test-node-1";
    private Javalin app;
    private String baseUrl;
    private final HttpClient client = HttpClient.newHttpClient();

    @BeforeEach
    void setUp() {
        app = Main.createApp(NODE_ID).start(0);
        baseUrl = "http://localhost:" + app.port();
    }

    @AfterEach
    void tearDown() {
        if (app != null) {
            app.stop();
        }
    }

    @Test
    void healthEndpointReturnsOk() throws Exception {
        HttpRequest req = HttpRequest.newBuilder()
                .uri(URI.create(baseUrl + "/health"))
                .GET()
                .build();

        HttpResponse<String> res = client.send(req, HttpResponse.BodyHandlers.ofString());

        assertEquals(200, res.statusCode());
        assertEquals("OK", res.body());
    }

    @Test
    void apiV1BooksReturnsExpectedJsonAndHeader() throws Exception {
        HttpRequest req = HttpRequest.newBuilder()
                .uri(URI.create(baseUrl + "/api/v1/books"))
                .GET()
                .build();

        HttpResponse<String> res = client.send(req, HttpResponse.BodyHandlers.ofString());

        assertEquals(200, res.statusCode());
        assertEquals(NODE_ID, res.headers().firstValue("X-Catalog-Node").orElse(""));
        assertTrue(res.headers().firstValue("Content-Type").orElse("").contains("application/json"));
        assertEquals("{\"version\":\"v1\",\"node\":\"test-node-1\",\"books\":[\"Clean Code\",\"DDIA\"]}", res.body());
    }

    @Test
    void apiV2BooksReturnsExpectedJsonAndHeader() throws Exception {
        HttpRequest req = HttpRequest.newBuilder()
                .uri(URI.create(baseUrl + "/api/v2/books"))
                .GET()
                .build();

        HttpResponse<String> res = client.send(req, HttpResponse.BodyHandlers.ofString());

        assertEquals(200, res.statusCode());
        assertEquals(NODE_ID, res.headers().firstValue("X-Catalog-Node").orElse(""));
        assertTrue(res.headers().firstValue("Content-Type").orElse("").contains("application/json"));
        assertEquals("{\"version\":\"v2\",\"node\":\"test-node-1\",\"books\":[{\"title\":\"Clean Code\"},{\"title\":\"DDIA\"}]}", res.body());
    }

    @Test
    void registerInConsulSendsPutToFakeConsul() {
        Javalin fakeConsul = Javalin.create();
        final String[] receivedMethod = {null};
        final String[] receivedBody = {null};

        fakeConsul.put("/v1/agent/service/register", ctx -> {
            receivedMethod[0] = ctx.method().name();
            receivedBody[0] = ctx.body();
            ctx.status(200);
        });
        fakeConsul.start(0);

        try {
            String consulUrl = "http://localhost:" + fakeConsul.port();
            boolean ok = Main.registerInConsul(consulUrl, "catalog-v1", NODE_ID, "localhost", app.port());

            assertTrue(ok);
            assertEquals("PUT", receivedMethod[0]);
            assertNotNull(receivedBody[0]);
            assertTrue(receivedBody[0].contains("\"ID\": \"" + NODE_ID + "\""));
            assertTrue(receivedBody[0].contains("\"Name\": \"catalog-v1\""));
        } finally {
            fakeConsul.stop();
        }
    }

    @Test
    void registerInConsulReturnsFalseWhenUnavailable() {
        boolean ok = Main.registerInConsul("http://localhost:1", "catalog-v1", NODE_ID, "localhost", app.port());
        assertFalse(ok);
    }

    @Test
    void deregisterFromConsulReturnsFalseWhenUnavailable() {
        boolean ok = Main.deregisterFromConsul("http://localhost:1", NODE_ID);
        assertFalse(ok);
    }

    @Test
    void unknownEndpointReturns404() throws Exception {
        HttpRequest req = HttpRequest.newBuilder()
                .uri(URI.create(baseUrl + "/api/v1/unknown"))
                .GET()
                .build();

        HttpResponse<String> res = client.send(req, HttpResponse.BodyHandlers.ofString());

        assertEquals(404, res.statusCode());
    }
}