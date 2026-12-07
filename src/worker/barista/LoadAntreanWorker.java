package worker.barista;

import api.barista.BaristaApiClient;
import java.util.List;
import java.util.function.Consumer;
import javax.swing.SwingWorker;
import model.barista.AntreanOrder;

/**
 * Skeleton SwingWorker untuk rekan tim Modul Barista.
 */
public class LoadAntreanWorker extends SwingWorker<List<AntreanOrder>, Void> {

    private final BaristaApiClient apiClient;
    private final Consumer<List<AntreanOrder>> onSuccess;

    public LoadAntreanWorker(BaristaApiClient apiClient, Consumer<List<AntreanOrder>> onSuccess) {
        this.apiClient = apiClient;
        this.onSuccess = onSuccess;
    }

    @Override
    protected List<AntreanOrder> doInBackground() throws Exception {
        return apiClient.fetchAntreanAktif();
    }

    @Override
    protected void done() {
        try {
            if (onSuccess != null) {
                onSuccess.accept(get());
            }
        } catch (Exception ignored) {
        }
    }
}
