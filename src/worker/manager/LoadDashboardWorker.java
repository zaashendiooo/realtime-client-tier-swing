package worker.manager;

import api.manager.ManagerApiClient;
import java.util.function.Consumer;
import javax.swing.SwingWorker;
import model.manager.RingkasanOmzet;

/**
 * Skeleton SwingWorker untuk rekan tim Modul Manager.
 */
public class LoadDashboardWorker extends SwingWorker<RingkasanOmzet, Void> {

    private final ManagerApiClient apiClient;
    private final Consumer<RingkasanOmzet> onSuccess;

    public LoadDashboardWorker(ManagerApiClient apiClient, Consumer<RingkasanOmzet> onSuccess) {
        this.apiClient = apiClient;
        this.onSuccess = onSuccess;
    }

    @Override
    protected RingkasanOmzet doInBackground() throws Exception {
        return apiClient.fetchRingkasanOmzet();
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
