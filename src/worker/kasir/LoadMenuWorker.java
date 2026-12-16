package worker.kasir;

import api.kasir.IKasirMenuApi;
import java.util.List;
import java.util.Objects;
import java.util.function.Consumer;
import model.kasir.MenuItem;

public class LoadMenuWorker extends BaseKasirWorker<List<MenuItem>> {
    private final IKasirMenuApi menuApiClient;
    private final Consumer<List<MenuItem>> onSuccess;

    public LoadMenuWorker(IKasirMenuApi menuApiClient, Consumer<List<MenuItem>> onSuccess) {
        this(menuApiClient, onSuccess, null);
    }

    public LoadMenuWorker(
            IKasirMenuApi menuApiClient,
            Consumer<List<MenuItem>> onSuccess,
            Consumer<String> onError) {
        super("Gagal memuat menu", onError);
        this.menuApiClient = Objects.requireNonNull(menuApiClient, "menuApiClient tidak boleh null");
        this.onSuccess = onSuccess;
    }

    @Override
    protected List<MenuItem> executeBackgroundTask() throws Exception {
        return menuApiClient.fetchAllMenu();
    }

    @Override
    protected void onTaskSuccess(List<MenuItem> menus) {
        if (onSuccess != null) {
            onSuccess.accept(menus);
        }
    }
}
