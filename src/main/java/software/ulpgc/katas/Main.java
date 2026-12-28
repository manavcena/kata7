package software.ulpgc.katas;

import io.javalin.Javalin;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;

public class Main {
    public static void main(String[] args) {
        String serviceName = env("SERVICE_NAME", "catalog-v1");
        String nodeId = env("NODE_ID", "node-1");
        String serviceHost = env("SERVICE_HOST", "localhost");
        int port = Integer.parseInt(env("PORT", "8080"));
        String consulUrl = env("CONSUL_URL", "http://consul:8500");

        Javalin app = createApp(nodeId).start(port);

        registerInConsul(consulUrl, serviceName, nodeId, serviceHost, port);

        Runtime.getRuntime().addShutdownHook(new Thread(() -> {
            deregisterFromConsul(consulUrl, nodeId);
            app.stop();
        }));
    }

    public static Javalin createApp(String nodeId) {
        Javalin app = Javalin.create();

        app.get("/health", ctx -> ctx.result("OK"));

        app.get("/api/v1/books", ctx -> {
            ctx.header("X-Catalog-Node", nodeId);
            ctx.contentType("application/json");
            ctx.result("{\"version\":\"v1\",\"node\":\"" + nodeId + "\",\"books\":[\"Clean Code\",\"DDIA\"]}");
        });

        app.get("/api/v2/books", ctx -> {
            ctx.header("X-Catalog-Node", nodeId);
            ctx.contentType("application/json");
            ctx.result("{\"version\":\"v2\",\"node\":\"" + nodeId + "\",\"books\":[{\"title\":\"Clean Code\"},{\"title\":\"DDIA\"}]}");
        });

        return app;
    }

    public static boolean registerInConsul(String consulUrl, String name, String id, String host, int port) {
        String json = String.format("""
                {
                  "ID": "%s",
                  "Name": "%s",
                  "Address": "%s",
                  "Port": %d,
                  "Check": {
                    "HTTP": "http://%s:%d/health",
                    "Interval": "5s",
                    "Timeout": "2s",
                    "DeregisterCriticalServiceAfter": "15s"
                  }
                }
                """, id, name, host, port, host, port);

        try {
            HttpRequest req = HttpRequest.newBuilder()
                    .uri(URI.create(consulUrl + "/v1/agent/service/register"))
                    .header("Content-Type", "application/json")
                    .PUT(HttpRequest.BodyPublishers.ofString(json))
                    .build();
            HttpResponse<String> res = HttpClient.newHttpClient().send(req, HttpResponse.BodyHandlers.ofString());
            System.out.println("Registered in Consul: " + id + " (" + name + ")");
            return res.statusCode() >= 200 && res.statusCode() < 300;
        } catch (Exception e) {
            System.err.println("Error registering in Consul: " + e.getMessage());
            return false;
        }
    }

    public static boolean deregisterFromConsul(String consulUrl, String id) {
        try {
            HttpRequest req = HttpRequest.newBuilder()
                    .uri(URI.create(consulUrl + "/v1/agent/service/deregister/" + id))
                    .PUT(HttpRequest.BodyPublishers.noBody())
                    .build();
            HttpResponse<String> res = HttpClient.newHttpClient().send(req, HttpResponse.BodyHandlers.ofString());
            return res.statusCode() >= 200 && res.statusCode() < 300;
        } catch (Exception ignored) {
            return false;
        }
    }

    private static String env(String key, String fallback) {
        String v = System.getenv(key);
        return (v == null || v.isBlank()) ? fallback : v;
    }
}