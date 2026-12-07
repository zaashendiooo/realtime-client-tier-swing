package worker.kasir;

import api.kasir.TransaksiApiClient;
import common.api.ApiClient;
import java.time.LocalDate;
import java.util.function.Consumer;
import javax.swing.SwingWorker;
import model.kasir.TransaksiPageResponse;

/**
 * SwingWorker untuk mengambil halaman riwayat transaksi (server-side pagination) di background thread.
 */
public class LoadTransaksiWorker extends SwingWorker<TransaksiPageResponse, Void> {

    private final TransaksiApiClient transaksiApiClient;
    private final int page;
    private final int limit;
    private final String noNota;
    private final String metode;
    private final LocalDate dari;
    private final LocalDate sampai;
    private final Consumer<TransaksiPageResponse> onSuccess;
    private final Consumer<String> onError;

    public LoadTransaksiWorker(
            TransaksiApiClient transaksiApiClient,
            int page,
            int limit,
            String noNota,
            String metode,
            LocalDate dari,
            LocalDate sampai,
            Consumer<TransaksiPageResponse> onSuccess,
            Consumer<String> onError) {
        this.transaksiApiClient = transaksiApiClient;
        this.page = page;
        this.limit = limit;
        this.noNota = noNota;
        this.metode = metode;
        this.dari = dari;
        this.sampai = sampai;
        this.onSuccess = onSuccess;
        this.onError = onError;
    }

    @Override
    protected TransaksiPageResponse doInBackground() throws Exception {
        return transaksiApiClient.fetchTransaksiPage(page, limit, noNota, metode, dari, sampai);
    }

    @Override
    protected void done() {
        if (isCancelled()) {
            return;
        }
        try {
            TransaksiPageResponse pageResponse = get();
            if (onSuccess != null) {
                onSuccess.accept(pageResponse);
            }
        } catch (Exception ex) {
            ex.printStackTrace();
            if (onError != null) {
                onError.accept(ApiClient.formatWorkerError("Gagal memuat riwayat transaksi", ex));
            }
        }
    }
}
