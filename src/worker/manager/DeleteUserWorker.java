package worker.manager;

import api.manager.IManagerUserApi;
import java.util.Objects;
import java.util.function.Consumer;

/**
 * SwingWorker asinkron untuk menghapus akun pengguna Manager.
 * Bergantung pada abstraksi {@link IManagerUserApi} (DIP & ISP).
 */
public class DeleteUserWorker extends BaseManagerWorker<Void> {

    private final IManagerUserApi userApi;
    private final String userId;

    public DeleteUserWorker(
            IManagerUserApi userApi,
            String userId,
            Runnable onDeleted,
            Consumer<String> onError) {
        super(unused -> {
            if (onDeleted != null) {
                onDeleted.run();
            }
        }, onError, "Gagal menghapus pengguna");
        this.userApi = Objects.requireNonNull(userApi, "userApi tidak boleh null");
        this.userId = userId;
    }

    @Override
    protected Void doInBackground() throws Exception {
        userApi.deleteUser(userId);
        return null;
    }
}
