package worker.barista;

import api.barista.BaristaApiClient;
import common.api.ApiClient;
import java.util.function.Consumer;
import javax.swing.SwingWorker;
import model.barista.AntreanOrder;

/**
 * SwingWorker asinkron untuk memperbarui status pesanan Barista.
 */
public class UpdateStatusOrderWorker extends SwingWorker<AntreanOrder, Void> {

    private final BaristaApiClient apiClient;
    private final String idOrKode;
    private final String newStatus;
    private final Consumer<AntreanOrder> onSuccess;
    private final Consumer<String> onError;

    public UpdateStatusOrderWorker(
            BaristaApiClient apiClient,
            String idOrKode,
            String newStatus,
            Consumer<AntreanOrder> onSuccess,
            Consumer<String> onError) {
        this.apiClient = apiClient;
        this.idOrKode = idOrKode;
        this.newStatus = newStatus;
        this.onSuccess = onSuccess;
        this.onError = onError;
    }

    @Override
    protected AntreanOrder doInBackground() throws Exception {
        return apiClient.updateOrderStatus(idOrKode, newStatus);
    }

    @Override
    protected void done() {
        try {
            AntreanOrder updated = get();
            if (onSuccess != null) {
                onSuccess.accept(updated);
            }
        } catch (Exception ex) {
            if (onError != null) {
                onError.accept(ApiClient.formatWorkerError("Gagal memperbarui status pesanan", ex));
            }
        }
    }
}
