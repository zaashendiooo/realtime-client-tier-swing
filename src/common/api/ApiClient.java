package common.api;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonDeserializer;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.google.gson.JsonPrimitive;
import com.google.gson.JsonSerializer;
import common.config.AppConfig;
import common.session.UserSession;
import java.io.IOException;
import java.net.ConnectException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.net.http.HttpTimeoutException;
import java.time.Duration;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

/**
 * Base HTTP Client untuk berkomunikasi dengan Application-Tier (PHP REST API).
 * Menggunakan java.net.http.HttpClient dan Gson dengan TypeAdapter khusus LocalDateTime
 * serta fallback otomatis IPv4/IPv6 loopback (127.0.0.1 <-> [::1]) untuk localhost di Windows.
 */
public class ApiClient {

    private static final DateTimeFormatter ISO_FORMATTER = DateTimeFormatter.ISO_LOCAL_DATE_TIME;

    private static final HttpClient HTTP_CLIENT = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(2))
            .build();

    private static volatile String preferredLocalhostTarget = null;

    private static final Gson GSON = new GsonBuilder()
            .registerTypeAdapter(
                    LocalDateTime.class,
                    (JsonSerializer<LocalDateTime>) (src, typeOfSrc, context) ->
                            src == null ? null : new JsonPrimitive(src.format(ISO_FORMATTER)))
            .registerTypeAdapter(
                    LocalDateTime.class,
                    (JsonDeserializer<LocalDateTime>) (json, typeOfT, context) -> {
                        if (json == null || json.getAsString().trim().isEmpty()) {
                            return null;
                        }
                        String raw = json.getAsString().trim().replace(' ', 'T');
                        return LocalDateTime.parse(raw, ISO_FORMATTER);
                    })
            .setPrettyPrinting()
            .create();

    public static Gson getGson() {
        return GSON;
    }

    public static String get(String endpointPath) throws IOException, InterruptedException {
        return sendWithLoopbackFallback("GET", endpointPath, null, Duration.ofSeconds(15));
    }

    public static String post(String endpointPath, Object payload) throws IOException, InterruptedException {
        return sendWithLoopbackFallback("POST", endpointPath, GSON.toJson(payload), Duration.ofSeconds(15));
    }

    public static String put(String endpointPath, Object payload) throws IOException, InterruptedException {
        return sendWithLoopbackFallback("PUT", endpointPath, GSON.toJson(payload), Duration.ofSeconds(15));
    }

    public static String delete(String endpointPath) throws IOException, InterruptedException {
        return sendWithLoopbackFallback("DELETE", endpointPath, null, Duration.ofSeconds(15));
    }

    /**
     * Mengecek keterjangkauan server PHP secara cepat (timeout 2 detik per kandidat loopback).
     */
    public static boolean isServerReachable() {
        try {
            sendWithLoopbackFallback("GET", "/kategori", null, Duration.ofSeconds(2));
            return true;
        } catch (Exception ex) {
            return false;
        }
    }

    /**
     * Memeriksa apakah exception berasal dari kegagalan koneksi jaringan ke server PHP.
     */
    public static boolean isConnectionError(Throwable t) {
        Throwable cursor = t;
        while (cursor != null) {
            if (cursor instanceof ConnectException || cursor instanceof HttpTimeoutException) {
                return true;
            }
            String msg = cursor.getMessage();
            if (msg != null && msg.startsWith("Tidak dapat terhubung ke server PHP")) {
                return true;
            }
            cursor = cursor.getCause();
        }
        return false;
    }

    /**
     * Mengubah error worker menjadi pesan aman tanpa pernah menampilkan "null".
     */
    public static String formatWorkerError(String prefix, Throwable ex) {
        Throwable cause = (ex != null && ex.getCause() != null) ? ex.getCause() : ex;
        String msg = cause != null ? cause.getMessage() : null;
        if (msg == null || msg.isBlank()) {
            return buildOfflineMessage();
        }
        if (msg.startsWith("Tidak dapat terhubung ke server PHP")
                || msg.startsWith("Waktu tunggu koneksi")) {
            return msg;
        }
        return prefix + ": " + msg;
    }

    private static String sendWithLoopbackFallback(
            String method,
            String endpointPath,
            String jsonBody,
            Duration timeout) throws IOException, InterruptedException {
        String primaryUrl = buildUrl(endpointPath);
        URI primaryUri = URI.create(primaryUrl);

        if ("localhost".equalsIgnoreCase(primaryUri.getHost())) {
            String cached = preferredLocalhostTarget;
            String[] candidates = cached != null
                    ? new String[]{cached, "127.0.0.1", "[::1]", "localhost"}
                    : new String[]{"localhost", "[::1]", "127.0.0.1"};

            IOException lastConnectError = null;
            for (int i = 0; i < candidates.length; i++) {
                String hostCandidate = candidates[i];
                if (i > 0 && hostCandidate.equals(candidates[0])) {
                    continue;
                }
                URI targetUri = replaceHost(primaryUri, hostCandidate);
                try {
                    String result = executeHttp(method, targetUri, jsonBody, timeout);
                    preferredLocalhostTarget = hostCandidate;
                    return result;
                } catch (ConnectException | HttpTimeoutException ex) {
                    lastConnectError = ex;
                }
            }
            preferredLocalhostTarget = null;
            ConnectException wrapped = new ConnectException(buildOfflineMessage());
            if (lastConnectError != null) {
                wrapped.initCause(lastConnectError);
            }
            throw wrapped;
        }

        try {
            return executeHttp(method, primaryUri, jsonBody, timeout);
        } catch (ConnectException ex) {
            ConnectException wrapped = new ConnectException(buildOfflineMessage());
            wrapped.initCause(ex);
            throw wrapped;
        } catch (HttpTimeoutException ex) {
            throw new IOException(
                    "Waktu tunggu koneksi ke server PHP habis (" + AppConfig.API_BASE_URL
                            + "). Pastikan server PHP dan MySQL aktif.",
                    ex);
        }
    }

    private static String executeHttp(
            String method,
            URI uri,
            String jsonBody,
            Duration timeout) throws IOException, InterruptedException {
        HttpRequest.Builder builder = HttpRequest.newBuilder()
                .uri(uri)
                .timeout(timeout)
                .header("Accept", "application/json");

        if (UserSession.isLoggedIn()) {
            model.auth.User activeUser = UserSession.getCurrentUser();
            if (activeUser != null) {
                if (activeUser.getRole() != null) {
                    builder.header("X-User-Role", activeUser.getRole().name());
                }
                if (activeUser.getId() != null && !activeUser.getId().isBlank()) {
                    builder.header("X-User-Id", activeUser.getId());
                }
            }
        }

        switch (method) {
            case "POST":
                builder.header("Content-Type", "application/json")
                        .POST(HttpRequest.BodyPublishers.ofString(jsonBody != null ? jsonBody : "{}"));
                break;
            case "PUT":
                builder.header("Content-Type", "application/json")
                        .PUT(HttpRequest.BodyPublishers.ofString(jsonBody != null ? jsonBody : "{}"));
                break;
            case "DELETE":
                builder.DELETE();
                break;
            case "GET":
            default:
                builder.GET();
                break;
        }

        try {
            HttpResponse<String> response = HTTP_CLIENT.send(builder.build(), HttpResponse.BodyHandlers.ofString());
            validateStatus(response);
            return response.body();
        } catch (IOException ex) {
            if (ex instanceof ConnectException || ex instanceof HttpTimeoutException) {
                throw ex;
            }
            if (ex.getMessage() == null || ex.getMessage().isBlank()) {
                throw new IOException(buildOfflineMessage(), ex);
            }
            throw ex;
        }
    }

    private static URI replaceHost(URI uri, String newHost) {
        String authority = uri.getPort() > 0 ? newHost + ":" + uri.getPort() : newHost;
        String queryPart = uri.getRawQuery() != null ? "?" + uri.getRawQuery() : "";
        return URI.create(uri.getScheme() + "://" + authority + uri.getRawPath() + queryPart);
    }

    private static String buildOfflineMessage() {
        return "Tidak dapat terhubung ke server PHP (" + AppConfig.API_BASE_URL
                + "). Pastikan server PHP berjalan di port 8000.";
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
            String body = response.body();
            if (body != null && !body.isBlank()) {
                try {
                    JsonElement parsed = JsonParser.parseString(body);
                    if (parsed.isJsonObject()) {
                        JsonObject obj = parsed.getAsJsonObject();
                        if (obj.has("message") && !obj.get("message").isJsonNull()) {
                            String extracted = obj.get("message").getAsString();
                            if (extracted != null && !extracted.isBlank()) {
                                throw new IOException(extracted.trim());
                            }
                        }
                    }
                } catch (IOException ex) {
                    throw ex;
                } catch (Exception ignored) {
                    // Fallback ke pesan HTTP standar bila body bukan JSON valid
                }
            }
            throw new IOException("HTTP " + code + " dari server"
                    + (body != null && !body.isBlank() ? ": " + body : ""));
        }
    }
}
