package worker.kasir;

import api.kasir.TransaksiReader;
import java.time.LocalDate;
import java.util.Objects;
import java.util.function.Consumer;
import model.kasir.TransaksiPageResponse;

public class LoadTransaksiWorker extends BaseKasirWorker<TransaksiPageResponse> {
    private final TransaksiReader transaksiReader;
    private final int page;
    private final int limit;
    private final String noNota;
    private final String metode;
    private final LocalDate dari;
    private final LocalDate sampai;
    private final Consumer<TransaksiPageResponse> onSuccess;

    public LoadTransaksiWorker(
            TransaksiReader transaksiReader,
            int page,
            int limit,
            Consumer<TransaksiPageResponse> onSuccess,
            Consumer<String> onError) {
        this(transaksiReader, page, limit, null, "Semua", null, null, onSuccess, onError);
    }

    public LoadTransaksiWorker(
            TransaksiReader transaksiReader,
            int page,
            int limit,
            String noNota,
            String metode,
            LocalDate dari,
            LocalDate sampai,
            Consumer<TransaksiPageResponse> onSuccess,
            Consumer<String> onError) {
        super("Gagal memuat riwayat transaksi", onError);
        this.transaksiReader = Objects.requireNonNull(transaksiReader, "transaksiReader tidak boleh null");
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
        return transaksiReader.fetchTransaksiPage(page, limit, noNota, metode, dari, sampai);
    }

    @Override
    protected void onTaskSuccess(TransaksiPageResponse pageResponse) {
        if (onSuccess != null) {
            onSuccess.accept(pageResponse);
        }
    }
}
