package worker.manager;

import api.manager.IManagerMenuApi;
import java.util.List;
import java.util.Objects;
import java.util.function.Consumer;
import model.kasir.MenuItem;

/**
 * SwingWorker asinkron untuk memuat daftar Master Menu Manager.
 * Bergantung pada abstraksi {@link IManagerMenuApi} (DIP & ISP).
 */
public class LoadMenusWorker extends BaseManagerWorker<List<MenuItem>> {

    private final IManagerMenuApi menuApi;
    private final String kategori;
    private final String keyword;

    public LoadMenusWorker(
            IManagerMenuApi menuApi,
            String kategori,
            String keyword,
            Consumer<List<MenuItem>> onSuccess,
            Consumer<String> onError) {
        super(onSuccess, onError, "Gagal memuat master menu");
        this.menuApi = Objects.requireNonNull(menuApi, "menuApi tidak boleh null");
        this.kategori = kategori;
        this.keyword = keyword;
    }

    @Override
    protected List<MenuItem> doInBackground() throws Exception {
        return menuApi.fetchMenus(kategori, keyword);
    }
}
