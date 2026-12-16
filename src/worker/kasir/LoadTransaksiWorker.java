package worker.kasir;

import api.kasir.IKasirTransaksiApi;
import java.time.LocalDate;
import java.util.Objects;
import java.util.function.Consumer;
import model.kasir.TransaksiPageResponse;

public class LoadTransaksiWorker extends BaseKasirWorker<TransaksiPageResponse> {
    private final IKasirTransaksiApi transaksiApiClient;
    private final int page;
    private final int limit;
    private final String noNota;
    private final String metode;
    private final LocalDate dari;
    private final LocalDate sampai;
    private final Consumer<TransaksiPageResponse> onSuccess;

    public LoadTransaksiWorker(
            IKasirTransaksiApi transaksiApiClient,
            int page,
            int limit,
            Consumer<TransaksiPageResponse> onSuccess,
            Consumer<String> onError) {
        this(transaksiApiClient, page, limit, null, "Semua", null, null, onSuccess, onError);
    }

    public LoadTransaksiWorker(
            IKasirTransaksiApi transaksiApiClient,
            int page,
            int limit,
            String noNota,
            String metode,
            LocalDate dari,
            LocalDate sampai,
            Consumer<TransaksiPageResponse> onSuccess,
            Consumer<String> onError) {
        super("Gagal memuat riwayat transaksi", onError);
        this.transaksiApiClient = Objects.requireNonNull(transaksiApiClient, "transaksiApiClient tidak boleh null");
        this.page = page;
        this.limit = limit;
        this.noNota = noNota;
        this.metode = metode;
        this.dari = dari;
        this.sampai = sampai;
        this.onSuccess = onSuccess;
    }

    @Override
    protected TransaksiPageResponse executeBackgroundTask() throws Exception {
        return transaksiApiClient.fetchTransaksiPage(page, limit, noNota, metode, dari, sampai);
    }

    @Override
    protected void onTaskSuccess(TransaksiPageResponse pageResponse) {
        if (onSuccess != null) {
            onSuccess.accept(pageResponse);
        }
    }
}
