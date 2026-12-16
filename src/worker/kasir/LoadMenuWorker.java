package worker.kasir;

import api.kasir.MenuReader;
import java.util.List;
import java.util.Objects;
import java.util.function.Consumer;
import model.kasir.MenuItem;

public class LoadMenuWorker extends BaseKasirWorker<List<MenuItem>> {
    private final MenuReader menuReader;
    private final Consumer<List<MenuItem>> onSuccess;

    public LoadMenuWorker(MenuReader menuReader, Consumer<List<MenuItem>> onSuccess) {
        this(menuReader, onSuccess, null);
    }

    public LoadMenuWorker(
            MenuReader menuReader,
            Consumer<List<MenuItem>> onSuccess,
            Consumer<String> onError) {
        super("Gagal memuat menu", onError);
        this.menuReader = Objects.requireNonNull(menuReader, "menuReader tidak boleh null");
        this.onSuccess = onSuccess;
    }

    @Override
    protected List<MenuItem> executeBackgroundTask() throws Exception {
        return menuReader.fetchAllMenu();
    }

    @Override
    protected void onTaskSuccess(List<MenuItem> menus) {
        if (onSuccess != null) {
            onSuccess.accept(menus);
        }
    }
}
