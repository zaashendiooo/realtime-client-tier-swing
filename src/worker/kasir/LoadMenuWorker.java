package worker.kasir;

import api.kasir.MenuApiClient;
import java.util.List;
import java.util.function.Consumer;
import javax.swing.SwingWorker;
import model.kasir.MenuItem;

/**
 * SwingWorker untuk memuat daftar menu Kopi Kenangan tanpa membekukan UI (EDT).
 */
public class LoadMenuWorker extends SwingWorker<List<MenuItem>, Void> {

    private final MenuApiClient menuApiClient;
    private final Consumer<List<MenuItem>> onSuccess;
    private final Consumer<String> onError;

    public LoadMenuWorker(
            MenuApiClient menuApiClient,
            Consumer<List<MenuItem>> onSuccess,
            Consumer<String> onError) {
        this.menuApiClient = menuApiClient;
        this.onSuccess = onSuccess;
        this.onError = onError;
    }

    @Override
    protected List<MenuItem> doInBackground() throws Exception {
        return menuApiClient.fetchAllMenu();
    }

    @Override
    protected void done() {
        try {
            List<MenuItem> menus = get();
            if (onSuccess != null) {
                onSuccess.accept(menus);
            }
        } catch (Exception ex) {
            ex.printStackTrace();
            Throwable cause = ex.getCause() != null ? ex.getCause() : ex;
            if (onError != null) {
                onError.accept("Gagal memuat menu: " + cause.getMessage());
            }
        }
    }
}
