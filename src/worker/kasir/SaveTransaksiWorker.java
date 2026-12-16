package worker.kasir;

import api.kasir.StockDeductor;
import api.kasir.TransaksiWriter;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;
import java.util.function.Consumer;
import model.kasir.CartItem;
import model.kasir.Transaksi;

public class SaveTransaksiWorker extends BaseKasirWorker<Transaksi> {
    private final TransaksiWriter transaksiWriter;
    private final StockDeductor stockDeductor;
    private final Transaksi transaksi;
    private final List<CartItem> cartSnapshot;
    private final Consumer<Transaksi> onSuccess;

    public SaveTransaksiWorker(
            TransaksiWriter transaksiWriter,
            StockDeductor stockDeductor,
            Transaksi transaksi,
            List<CartItem> cartSnapshot,
            Consumer<Transaksi> onSuccess) {
        this(transaksiWriter, stockDeductor, transaksi, cartSnapshot, onSuccess, null);
    }

    public SaveTransaksiWorker(
            TransaksiWriter transaksiWriter,
            StockDeductor stockDeductor,
            Transaksi transaksi,
            List<CartItem> cartSnapshot,
            Consumer<Transaksi> onSuccess,
            Consumer<String> onError) {
        super("Gagal menyimpan transaksi", onError);
        this.transaksiWriter = Objects.requireNonNull(transaksiWriter, "transaksiWriter tidak boleh null");
        this.stockDeductor = Objects.requireNonNull(stockDeductor, "stockDeductor tidak boleh null");
        this.transaksi = Objects.requireNonNull(transaksi, "transaksi tidak boleh null");
        this.cartSnapshot = cartSnapshot != null
                ? Collections.unmodifiableList(new ArrayList<>(cartSnapshot))
                : Collections.emptyList();
        this.onSuccess = onSuccess;
    }

    @Override
    protected Transaksi executeBackgroundTask() throws Exception {
        stockDeductor.deductStock(cartSnapshot);
        return transaksiWriter.saveTransaksi(transaksi);
    }

    @Override
    protected void onTaskSuccess(Transaksi saved) {
        if (onSuccess != null) {
            onSuccess.accept(saved);
        }
    }
}
