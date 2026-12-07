package common.api;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonDeserializer;
import com.google.gson.JsonPrimitive;
import com.google.gson.JsonSerializer;
import common.config.AppConfig;
import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

/**
 * Base HTTP Client untuk berkomunikasi dengan Application-Tier (PHP REST API).
 * Menggunakan java.net.http.HttpClient dan Gson dengan TypeAdapter khusus LocalDateTime
 * agar aman dari InaccessibleObjectException pada Java 21.
 */
public class ApiClient {

    private static final DateTimeFormatter ISO_FORMATTER = DateTimeFormatter.ISO_LOCAL_DATE_TIME;

    private static final HttpClient HTTP_CLIENT = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(5))
            .build();

    private static final Gson GSON = new GsonBuilder()
            .registerTypeAdapter(
                    LocalDateTime.class,
                    (JsonSerializer<LocalDateTime>) (src, typeOfSrc, context) ->
                            src == null ? null : new JsonPrimitive(src.format(ISO_FORMATTER)))
            .registerTypeAdapter(
                    LocalDateTime.class,
                    (JsonDeserializer<LocalDateTime>) (json, typeOfT, context) ->
                            json == null || json.getAsString().isEmpty()
                                    ? null
                                    : LocalDateTime.parse(json.getAsString(), ISO_FORMATTER))
            .setPrettyPrinting()
            .create();

    public static Gson getGson() {
        return GSON;
    }

    public static String get(String endpointPath) throws IOException, InterruptedException {
        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(buildUrl(endpointPath)))
                .timeout(Duration.ofSeconds(8))
                .header("Accept", "application/json")
                .GET()
                .build();
        HttpResponse<String> response = HTTP_CLIENT.send(request, HttpResponse.BodyHandlers.ofString());
        validateStatus(response);
        return response.body();
    }

    public static String post(String endpointPath, Object payload) throws IOException, InterruptedException {
        String jsonBody = GSON.toJson(payload);
        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(buildUrl(endpointPath)))
                .timeout(Duration.ofSeconds(8))
                .header("Content-Type", "application/json")
                .header("Accept", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(jsonBody))
                .build();
        HttpResponse<String> response = HTTP_CLIENT.send(request, HttpResponse.BodyHandlers.ofString());
        validateStatus(response);
        return response.body();
    }

    public static String put(String endpointPath, Object payload) throws IOException, InterruptedException {
        String jsonBody = GSON.toJson(payload);
        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(buildUrl(endpointPath)))
                .timeout(Duration.ofSeconds(8))
                .header("Content-Type", "application/json")
                .header("Accept", "application/json")
                .PUT(HttpRequest.BodyPublishers.ofString(jsonBody))
                .build();
        HttpResponse<String> response = HTTP_CLIENT.send(request, HttpResponse.BodyHandlers.ofString());
        validateStatus(response);
        return response.body();
    }

    public static String delete(String endpointPath) throws IOException, InterruptedException {
        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(buildUrl(endpointPath)))
                .timeout(Duration.ofSeconds(8))
                .header("Accept", "application/json")
                .DELETE()
                .build();
        HttpResponse<String> response = HTTP_CLIENT.send(request, HttpResponse.BodyHandlers.ofString());
        validateStatus(response);
        return response.body();
    }

    private static String buildUrl(String endpointPath) {
        String base = AppConfig.API_BASE_URL.endsWith("/")
                ? AppConfig.API_BASE_URL.substring(0, AppConfig.API_BASE_URL.length() - 1)
                : AppConfig.API_BASE_URL;
        String path = endpointPath.startsWith("/") ? endpointPath : "/" + endpointPath;
        return base + path;
    }

    private static void validateStatus(HttpResponse<String> response) throws IOException {
        int code = response.statusCode();
        if (code < 200 || code >= 300) {
            throw new IOException("HTTP " + code + " dari server: " + response.body());
        }
    }
}
