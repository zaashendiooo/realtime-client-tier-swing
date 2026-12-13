package worker.manager;

import api.manager.IManagerReportApi;
import java.util.Objects;
import java.util.function.Consumer;
import model.manager.LaporanResult;

/**
 * SwingWorker asinkron untuk memuat laporan penjualan Manager.
 * Bergantung pada abstraksi {@link IManagerReportApi} (DIP & ISP).
 */
public class LoadLaporanWorker extends BaseManagerWorker<LaporanResult> {

    private final IManagerReportApi reportApi;
    private final String jenis;
    private final String startDate;
    private final String endDate;

    public LoadLaporanWorker(
            IManagerReportApi reportApi,
            String jenis,
            String startDate,
            String endDate,
            Consumer<LaporanResult> onSuccess,
            Consumer<String> onError) {
        super(onSuccess, onError, "Gagal memuat laporan");
        this.reportApi = Objects.requireNonNull(reportApi, "reportApi tidak boleh null");
        this.jenis = jenis;
        this.startDate = startDate;
        this.endDate = endDate;
    }

    @Override
    protected LaporanResult doInBackground() throws Exception {
        return reportApi.fetchLaporan(jenis, startDate, endDate);
    }
}
