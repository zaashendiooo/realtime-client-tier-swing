package worker.auth;

import api.auth.AuthApiClient;
import java.util.function.Consumer;
import javax.swing.SwingWorker;
import model.auth.User;

/**
 * SwingWorker non-blocking untuk proses autentikasi ke server/mock.
 */
public class LoginWorker extends SwingWorker<User, Void> {

    private final AuthApiClient apiClient;
    private final String username;
    private final String password;
    private final Consumer<User> onSuccess;
    private final Consumer<String> onError;

    public LoginWorker(
            AuthApiClient apiClient,
            String username,
            String password,
            Consumer<User> onSuccess,
            Consumer<String> onError) {
        this.apiClient = apiClient;
        this.username = username;
        this.password = password;
        this.onSuccess = onSuccess;
        this.onError = onError;
    }

    @Override
    protected User doInBackground() throws Exception {
        return apiClient.authenticate(username, password);
    }

    @Override
    protected void done() {
        try {
            User user = get();
            if (onSuccess != null) {
                onSuccess.accept(user);
            }
        } catch (Exception ex) {
            Throwable cause = ex.getCause() != null ? ex.getCause() : ex;
            if (onError != null) {
                onError.accept(cause.getMessage());
            }
        }
    }
}
