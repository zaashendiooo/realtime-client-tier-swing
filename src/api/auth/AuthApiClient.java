package api.auth;

import common.api.ApiClient;
import common.config.AppConfig;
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
            User remoteUser = ApiClient.getGson().fromJson(json, User.class);
            if (remoteUser != null && remoteUser.getRole() != null) {
                return remoteUser;
            }
            throw new IllegalStateException("Respons login server tidak valid.");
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
