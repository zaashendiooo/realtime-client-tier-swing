package controller.manager;

import api.manager.ManagerApiClient;
import java.util.function.Consumer;
import model.manager.RingkasanOmzet;
import worker.manager.LoadDashboardWorker;

/**
 * Skeleton controller Modul Manager untuk diisi oleh rekan tim B.
 */
public class ManagerController {

    private final ManagerApiClient apiClient = new ManagerApiClient();

    public void loadRingkasan(Consumer<RingkasanOmzet> onLoaded) {
        new LoadDashboardWorker(apiClient, onLoaded).execute();
    }
}
