package vn.gumballz.pay.utils;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import vn.gumballz.pay.GumballZPayPlugin;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;

/**
 * HTTP client helper cho Java 11+
 */
public class HttpUtils {

    private final HttpClient client;
    private final GumballZPayPlugin plugin;

    public HttpUtils(GumballZPayPlugin plugin) {
        this.plugin = plugin;
        int timeout = plugin.getConfig().getInt("api.timeout_seconds", 10);
        this.client = HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(timeout))
                .build();
    }

    /**
     * POST với JSON body, trả về JsonObject
     */
    public JsonObject post(String endpoint, String jsonBody) throws IOException, InterruptedException {
        String baseUrl = plugin.getConfig().getString("api.url", "https://gumballzhub.vercel.app");
        String url = baseUrl + endpoint;

        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(url))
                .header("Content-Type", "application/json")
                .header("Accept", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(jsonBody))
                .timeout(Duration.ofSeconds(15))
                .build();

        HttpResponse<String> response = client.send(request, HttpResponse.BodyHandlers.ofString());
        return JsonParser.parseString(response.body()).getAsJsonObject();
    }

    /**
     * GET với query string, trả về JsonObject
     */
    public JsonObject get(String endpointWithQuery) throws IOException, InterruptedException {
        String baseUrl = plugin.getConfig().getString("api.url", "https://gumballzhub.vercel.app");
        String url = baseUrl + endpointWithQuery;

        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(url))
                .header("Accept", "application/json")
                .GET()
                .timeout(Duration.ofSeconds(15))
                .build();

        HttpResponse<String> response = client.send(request, HttpResponse.BodyHandlers.ofString());
        return JsonParser.parseString(response.body()).getAsJsonObject();
    }

    /**
     * Tạo VietQR payment URL
     */
    public static String buildPayPageUrl(String baseUrl, String orderCode, int amount, String packageId) {
        return baseUrl + "/minecraft/pay?code=" + orderCode
                + "&amount=" + amount
                + "&pkg=" + packageId;
    }
}
