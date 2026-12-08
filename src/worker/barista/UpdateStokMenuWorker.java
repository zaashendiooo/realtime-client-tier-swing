package worker.barista;

import api.barista.BaristaApiClient;
import common.api.ApiClient;
import java.util.function.Consumer;
import javax.swing.SwingWorker;
import model.kasir.MenuItem;

/**
 * SwingWorker asinkron untuk memperbarui jumlah stok dan status ketersediaan menu.
 */
public class UpdateStokMenuWorker extends SwingWorker<MenuItem, Void> {

    private final BaristaApiClient apiClient;
    private final String menuId;
    private final Integer stok;
    private final Boolean tersedia;
    private final Consumer<MenuItem> onSuccess;
    private final Consumer<String> onError;

    public UpdateStokMenuWorker(
            BaristaApiClient apiClient,
            String menuId,
            Integer stok,
            Boolean tersedia,
            Consumer<MenuItem> onSuccess,
            Consumer<String> onError) {
        this.apiClient = apiClient;
        this.menuId = menuId;
        this.stok = stok;
        this.tersedia = tersedia;
        this.onSuccess = onSuccess;
        this.onError = onError;
    }

    @Override
    protected MenuItem doInBackground() throws Exception {
        return apiClient.updateMenuStok(menuId, stok, tersedia);
    }

    @Override
    protected void done() {
        try {
            MenuItem updated = get();
            if (onSuccess != null) {
                onSuccess.accept(updated);
            }
        } catch (Exception ex) {
            if (onError != null) {
                onError.accept(ApiClient.formatWorkerError("Gagal memperbarui stok menu", ex));
            }
        }
    }
}
