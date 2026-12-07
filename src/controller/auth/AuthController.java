package controller.auth;

import api.auth.AuthApiClient;
import common.session.UserSession;
import java.util.function.Consumer;
import model.auth.User;
import worker.auth.LoginWorker;

/**
 * Controller autentikasi untuk mengelola login melalui SwingWorker dan memperbarui UserSession.
 */
public class AuthController {

    private final AuthApiClient authApiClient;

    public AuthController() {
        this.authApiClient = new AuthApiClient();
    }

    public void login(
            String username,
            String password,
            Consumer<User> onSuccess,
            Consumer<String> onError) {
        if (username == null || username.isBlank()) {
            if (onError != null) {
                onError.accept("Username wajib diisi.");
            }
            return;
        }
        if (password == null || password.isEmpty()) {
            if (onError != null) {
                onError.accept("Password wajib diisi.");
            }
            return;
        }

        LoginWorker worker = new LoginWorker(
                authApiClient,
                username.trim(),
                password,
                user -> {
                    UserSession.login(user);
                    if (onSuccess != null) {
                        onSuccess.accept(user);
                    }
                },
                onError);
        worker.execute();
    }
}
