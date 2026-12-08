package worker.barista;

import api.barista.BaristaApiClient;
import common.api.ApiClient;
import java.util.function.Consumer;
import javax.swing.SwingWorker;
import model.barista.AntreanResponse;

/**
 * SwingWorker asinkron untuk memuat antrean Barista hari ini tanpa memblokir EDT.
 */
public class LoadAntreanWorker extends SwingWorker<AntreanResponse, Void> {

    private final BaristaApiClient apiClient;
    private final Consumer<AntreanResponse> onSuccess;
    private final Consumer<String> onError;

    public LoadAntreanWorker(
            BaristaApiClient apiClient,
            Consumer<AntreanResponse> onSuccess,
            Consumer<String> onError) {
        this.apiClient = apiClient;
        this.onSuccess = onSuccess;
        this.onError = onError;
    }

    @Override
    protected AntreanResponse doInBackground() throws Exception {
        return apiClient.fetchAntreanHariIni();
    }

    @Override
    protected void done() {
        try {
            AntreanResponse result = get();
            if (onSuccess != null) {
                onSuccess.accept(result);
            }
        } catch (Exception ex) {
            if (onError != null) {
                onError.accept(ApiClient.formatWorkerError("Gagal memuat antrean barista", ex));
            }
        }
    }
}
