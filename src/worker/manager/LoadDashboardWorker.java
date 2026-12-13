package worker.manager;

import api.manager.IManagerDashboardApi;
import java.util.Objects;
import java.util.function.Consumer;
import model.manager.RingkasanOmzet;

/**
 * SwingWorker asinkron untuk memuat ringkasan omzet Dashboard Manager.
 * Bergantung pada abstraksi {@link IManagerDashboardApi} (DIP & ISP).
 */
public class LoadDashboardWorker extends BaseManagerWorker<RingkasanOmzet> {

    private final IManagerDashboardApi dashboardApi;

    public LoadDashboardWorker(IManagerDashboardApi dashboardApi, Consumer<RingkasanOmzet> onSuccess) {
        this(dashboardApi, onSuccess, null);
    }

    public LoadDashboardWorker(
            IManagerDashboardApi dashboardApi,
            Consumer<RingkasanOmzet> onSuccess,
            Consumer<String> onError) {
        super(onSuccess, onError, "Gagal memuat ringkasan dashboard");
        this.dashboardApi = Objects.requireNonNull(dashboardApi, "dashboardApi tidak boleh null");
    }

    @Override
    protected RingkasanOmzet doInBackground() throws Exception {
        return dashboardApi.fetchRingkasanOmzet();
    }
}
