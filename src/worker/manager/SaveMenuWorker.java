package worker.manager;

import api.manager.IManagerMenuApi;
import java.util.Objects;
import java.util.function.Consumer;
import model.kasir.MenuItem;

/**
 * SwingWorker asinkron untuk menyimpan (tambah/ubah) Master Menu Manager.
 * Bergantung pada abstraksi {@link IManagerMenuApi} (DIP & ISP).
 */
public class SaveMenuWorker extends BaseManagerWorker<MenuItem> {

    private final IManagerMenuApi menuApi;
    private final MenuItem item;
    private final boolean isEdit;

    public SaveMenuWorker(
            IManagerMenuApi menuApi,
            MenuItem item,
            boolean isEdit,
            Consumer<MenuItem> onSuccess,
            Consumer<String> onError) {
        super(onSuccess, onError, "Gagal menyimpan data menu");
        this.menuApi = Objects.requireNonNull(menuApi, "menuApi tidak boleh null");
        this.item = Objects.requireNonNull(item, "item menu tidak boleh null");
        this.isEdit = isEdit;
    }

    @Override
    protected MenuItem doInBackground() throws Exception {
        return isEdit ? menuApi.updateMenu(item.getId(), item) : menuApi.createMenu(item);
    }
}
