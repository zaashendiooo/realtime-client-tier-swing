package worker.manager;

import api.manager.IManagerMenuApi;
import java.util.Objects;
import java.util.function.Consumer;

/**
 * SwingWorker asinkron untuk menghapus Master Menu Manager.
 * Bergantung pada abstraksi {@link IManagerMenuApi} (DIP & ISP).
 */
public class DeleteMenuWorker extends BaseManagerWorker<Void> {

    private final IManagerMenuApi menuApi;
    private final String menuId;

    public DeleteMenuWorker(
            IManagerMenuApi menuApi,
            String menuId,
            Runnable onDeleted,
            Consumer<String> onError) {
        super(unused -> {
            if (onDeleted != null) {
                onDeleted.run();
            }
        }, onError, "Gagal menghapus menu");
        this.menuApi = Objects.requireNonNull(menuApi, "menuApi tidak boleh null");
        this.menuId = menuId;
    }

    @Override
    protected Void doInBackground() throws Exception {
        menuApi.deleteMenu(menuId);
        return null;
    }
}
