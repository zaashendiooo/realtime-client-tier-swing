package worker.kasir;

import api.kasir.TransaksiApiClient;
import java.util.List;
import java.util.function.Consumer;
import javax.swing.SwingWorker;
import model.kasir.Transaksi;

/**
 * SwingWorker untuk mengambil daftar riwayat transaksi di background thread.
 */
public class LoadTransaksiWorker extends SwingWorker<List<Transaksi>, Void> {

    private final TransaksiApiClient transaksiApiClient;
    private final Consumer<List<Transaksi>> onSuccess;
    private final Consumer<String> onError;

    public LoadTransaksiWorker(
            TransaksiApiClient transaksiApiClient,
            Consumer<List<Transaksi>> onSuccess,
            Consumer<String> onError) {
        this.transaksiApiClient = transaksiApiClient;
        this.onSuccess = onSuccess;
        this.onError = onError;
    }

    @Override
    protected List<Transaksi> doInBackground() throws Exception {
        return transaksiApiClient.fetchAllTransaksi();
    }

    @Override
    protected void done() {
        try {
            List<Transaksi> list = get();
            if (onSuccess != null) {
                onSuccess.accept(list);
            }
        } catch (Exception ex) {
            ex.printStackTrace();
            Throwable cause = ex.getCause() != null ? ex.getCause() : ex;
            if (onError != null) {
                onError.accept("Gagal memuat riwayat transaksi: " + cause.getMessage());
            }
        }
    }
}
