package api.auth;

import com.google.gson.reflect.TypeToken;
import common.api.ApiClient;
import common.api.ApiResponse;
import common.config.AppConfig;
import java.lang.reflect.Type;
import java.util.HashMap;
import java.util.Map;
import model.auth.Role;
import model.auth.User;

/**
 * Klien autentikasi ke PHP REST API (/auth/login) dengan akun eksak dari Excel studi kasus.
 */
public class AuthApiClient {

    public User authenticate(String username, String password) throws Exception {
        if (!AppConfig.USE_MOCK_DATA) {
            Map<String, String> payload = new HashMap<>();
            payload.put("username", username);
            payload.put("password", password);
            String json = ApiClient.post("/auth/login", payload);
            Type responseType = new TypeToken<ApiResponse<User>>() { }.getType();
            ApiResponse<User> apiResp = ApiClient.getGson().fromJson(json, responseType);
            User remoteUser = apiResp != null ? apiResp.getData() : null;
            if (apiResp != null && apiResp.isSuccess() && remoteUser != null && remoteUser.getRole() != null) {
                return remoteUser;
            }
            String msg = (apiResp != null && apiResp.getMessage() != null && !apiResp.getMessage().isBlank())
                    ? apiResp.getMessage()
                    : "Respons login server tidak valid.";
            throw new IllegalStateException(msg);
        }

        Thread.sleep(160);

        String userKey = username != null ? username.trim().toLowerCase() : "";
        String pass = password != null ? password : "";

        if ("kasir".equals(userKey) && "kasir123".equals(pass)) {
            return new User("1", "Neza Shendio Nugraha", "kasir", Role.KASIR);
        }
        if ("barista".equals(userKey) && "barista123".equals(pass)) {
            return new User("2", "Yasy'fa Syaidul Al Mubin", "barista", Role.BARISTA);
        }
        if ("manager".equals(userKey) && "manager123".equals(pass)) {
            return new User("3", "Naufal Nur Adli Hidayat", "manager", Role.MANAGER);
        }

        throw new IllegalArgumentException("Username atau password salah. Gunakan kasir/barista/manager.");
    }
}
