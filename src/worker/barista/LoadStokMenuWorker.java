package worker.barista;

import api.barista.BaristaApiClient;
import common.api.ApiClient;
import java.util.List;
import java.util.function.Consumer;
import javax.swing.SwingWorker;
import model.kasir.MenuItem;

/**
 * SwingWorker asinkron untuk memuat daftar stok & ketersediaan menu Barista.
 */
public class LoadStokMenuWorker extends SwingWorker<List<MenuItem>, Void> {

    private final BaristaApiClient apiClient;
    private final String kategori;
    private final String keyword;
    private final Consumer<List<MenuItem>> onSuccess;
    private final Consumer<String> onError;

    public LoadStokMenuWorker(
            BaristaApiClient apiClient,
            String kategori,
            String keyword,
            Consumer<List<MenuItem>> onSuccess,
            Consumer<String> onError) {
        this.apiClient = apiClient;
        this.kategori = kategori;
        this.keyword = keyword;
        this.onSuccess = onSuccess;
        this.onError = onError;
    }

    @Override
    protected List<MenuItem> doInBackground() throws Exception {
        return apiClient.fetchStokMenu(kategori, keyword);
    }

    @Override
    protected void done() {
        try {
            List<MenuItem> menus = get();
            if (onSuccess != null) {
                onSuccess.accept(menus);
            }
        } catch (Exception ex) {
            if (onError != null) {
                onError.accept(ApiClient.formatWorkerError("Gagal memuat daftar stok menu", ex));
            }
        }
    }
}
