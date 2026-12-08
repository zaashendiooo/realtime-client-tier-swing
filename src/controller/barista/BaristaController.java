package controller.barista;

import api.barista.BaristaApiClient;
import java.util.List;
import java.util.function.Consumer;
import model.barista.AntreanOrder;
import model.barista.AntreanResponse;
import model.kasir.MenuItem;
import worker.barista.LoadAntreanWorker;
import worker.barista.LoadStokMenuWorker;
import worker.barista.UpdateStatusOrderWorker;
import worker.barista.UpdateStokMenuWorker;

/**
 * Controller Modul Barista: orkestrasi antrean pesanan harian dan pengelolaan stok/ketersediaan menu.
 */
public class BaristaController {

    private final BaristaApiClient apiClient = new BaristaApiClient();

    public void loadAntrean(Consumer<AntreanResponse> onSuccess, Consumer<String> onError) {
        new LoadAntreanWorker(apiClient, onSuccess, onError).execute();
    }

    public void updateOrderStatus(
            String idOrKode,
            String newStatus,
            Consumer<AntreanOrder> onSuccess,
            Consumer<String> onError) {
        new UpdateStatusOrderWorker(apiClient, idOrKode, newStatus, onSuccess, onError).execute();
    }

    public void loadStokMenus(
            String kategori,
            String keyword,
            Consumer<List<MenuItem>> onSuccess,
            Consumer<String> onError) {
        new LoadStokMenuWorker(apiClient, kategori, keyword, onSuccess, onError).execute();
    }

    public void updateMenuStok(
            String menuId,
            Integer stok,
            Boolean tersedia,
            Consumer<MenuItem> onSuccess,
            Consumer<String> onError) {
        new UpdateStokMenuWorker(apiClient, menuId, stok, tersedia, onSuccess, onError).execute();
    }
}
