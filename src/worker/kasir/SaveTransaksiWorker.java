package worker.kasir;

import api.kasir.MenuApiClient;
import api.kasir.TransaksiApiClient;
import common.api.WebSocketClientHandler;
import java.util.List;
import java.util.function.Consumer;
import javax.swing.SwingWorker;
import model.kasir.CartItem;
import model.kasir.Transaksi;

/**
 * SwingWorker untuk memproses checkout transaksi:
 * 1) Mengurangi stok lokal / server,
 * 2) Menyimpan transaksi ke API/repository,
 * 3) Memicu event real-time ke WebSocket server agar Barista & Manager tersinkron.
 */
public class SaveTransaksiWorker extends SwingWorker<Transaksi, Void> {

    private final TransaksiApiClient transaksiApiClient;
    private final MenuApiClient menuApiClient;
    private final Transaksi transaksi;
    private final List<CartItem> cartSnapshot;
    private final Consumer<Transaksi> onSuccess;
    private final Consumer<String> onError;

    public SaveTransaksiWorker(
            TransaksiApiClient transaksiApiClient,
            MenuApiClient menuApiClient,
            Transaksi transaksi,
            List<CartItem> cartSnapshot,
            Consumer<Transaksi> onSuccess,
            Consumer<String> onError) {
        this.transaksiApiClient = transaksiApiClient;
        this.menuApiClient = menuApiClient;
        this.transaksi = transaksi;
        this.cartSnapshot = cartSnapshot;
        this.onSuccess = onSuccess;
        this.onError = onError;
    }

    @Override
    protected Transaksi doInBackground() throws Exception {
        menuApiClient.deductStock(cartSnapshot);
        Transaksi saved = transaksiApiClient.saveTransaksi(transaksi);
        WebSocketClientHandler.getInstance().sendJsonEvent("ORDER_CREATED", saved);
        return saved;
    }

    @Override
    protected void done() {
        try {
            Transaksi saved = get();
            if (onSuccess != null) {
                onSuccess.accept(saved);
            }
        } catch (Exception ex) {
            ex.printStackTrace();
            Throwable cause = ex.getCause() != null ? ex.getCause() : ex;
            if (onError != null) {
                onError.accept("Gagal menyimpan transaksi: " + cause.getMessage());
            }
        }
    }
}
