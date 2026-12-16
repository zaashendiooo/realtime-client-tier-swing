package worker.kasir;

import api.kasir.IKasirMenuApi;
import api.kasir.IKasirTransaksiApi;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;
import java.util.function.Consumer;
import model.kasir.CartItem;
import model.kasir.Transaksi;

public class SaveTransaksiWorker extends BaseKasirWorker<Transaksi> {
    private final IKasirTransaksiApi transaksiApiClient;
    private final IKasirMenuApi menuApiClient;
    private final Transaksi transaksi;
    private final List<CartItem> cartSnapshot;
    private final Consumer<Transaksi> onSuccess;

    public SaveTransaksiWorker(
            IKasirTransaksiApi transaksiApiClient,
            IKasirMenuApi menuApiClient,
            Transaksi transaksi,
            List<CartItem> cartSnapshot,
            Consumer<Transaksi> onSuccess) {
        this(transaksiApiClient, menuApiClient, transaksi, cartSnapshot, onSuccess, null);
    }

    public SaveTransaksiWorker(
            IKasirTransaksiApi transaksiApiClient,
            IKasirMenuApi menuApiClient,
            Transaksi transaksi,
            List<CartItem> cartSnapshot,
            Consumer<Transaksi> onSuccess,
            Consumer<String> onError) {
        super("Gagal menyimpan transaksi", onError);
        this.transaksiApiClient = Objects.requireNonNull(transaksiApiClient, "transaksiApiClient tidak boleh null");
        this.menuApiClient = Objects.requireNonNull(menuApiClient, "menuApiClient tidak boleh null");
        this.transaksi = Objects.requireNonNull(transaksi, "transaksi tidak boleh null");
        this.cartSnapshot = cartSnapshot != null
                ? Collections.unmodifiableList(new ArrayList<>(cartSnapshot))
                : Collections.emptyList();
        this.onSuccess = onSuccess;
    }

    @Override
    protected Transaksi executeBackgroundTask() throws Exception {
        menuApiClient.deductStock(cartSnapshot);
        return transaksiApiClient.saveTransaksi(transaksi);
    }

    @Override
    protected void onTaskSuccess(Transaksi saved) {
        if (onSuccess != null) {
            onSuccess.accept(saved);
        }
    }
}
