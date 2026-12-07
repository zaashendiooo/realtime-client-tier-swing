package controller.manager;

import api.manager.ManagerApiClient;
import common.api.ApiClient;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.function.Consumer;
import javax.swing.SwingWorker;
import model.kasir.MenuItem;
import model.manager.KaryawanAccount;
import model.manager.LaporanResult;
import model.manager.RingkasanOmzet;

public class ManagerController {

    private final ManagerApiClient apiClient = new ManagerApiClient();

    public void loadRingkasan(Consumer<RingkasanOmzet> onLoaded, Consumer<String> onError) {
        runAsync(() -> apiClient.fetchRingkasanOmzet(), onLoaded, onError, "Gagal memuat ringkasan dashboard");
    }

    public void loadMenus(String kategori, String keyword, Consumer<List<MenuItem>> onLoaded, Consumer<String> onError) {
        runAsync(() -> apiClient.fetchMenus(kategori, keyword), onLoaded, onError, "Gagal memuat master menu");
    }

    public void saveMenu(MenuItem item, boolean isEdit, Consumer<MenuItem> onSaved, Consumer<String> onError) {
        runAsync(
                () -> isEdit ? apiClient.updateMenu(item.getId(), item) : apiClient.createMenu(item),
                onSaved,
                onError,
                "Gagal menyimpan data menu");
    }

    public void deleteMenu(String id, Runnable onDeleted, Consumer<String> onError) {
        runAsync(() -> {
            apiClient.deleteMenu(id);
            return Boolean.TRUE;
        }, ok -> onDeleted.run(), onError, "Gagal menghapus menu");
    }

    public void loadUsers(String role, String keyword, Consumer<List<KaryawanAccount>> onLoaded, Consumer<String> onError) {
        runAsync(() -> apiClient.fetchUsers(role, keyword), onLoaded, onError, "Gagal memuat data pengguna");
    }

    public void saveUser(KaryawanAccount acc, boolean isEdit, Consumer<KaryawanAccount> onSaved, Consumer<String> onError) {
        runAsync(
                () -> isEdit ? apiClient.updateUser(acc.getId(), acc) : apiClient.createUser(acc),
                onSaved,
                onError,
                "Gagal menyimpan data pengguna");
    }

    public void deleteUser(String id, Runnable onDeleted, Consumer<String> onError) {
        runAsync(() -> {
            apiClient.deleteUser(id);
            return Boolean.TRUE;
        }, ok -> onDeleted.run(), onError, "Gagal menghapus pengguna");
    }

    public void loadLaporan(String jenis, String start, String end, Consumer<LaporanResult> onLoaded, Consumer<String> onError) {
        runAsync(() -> apiClient.fetchLaporan(jenis, start, end), onLoaded, onError, "Gagal memuat laporan");
    }

    private <T> void runAsync(
            Callable<T> task,
            Consumer<T> onSuccess,
            Consumer<String> onError,
            String errPrefix) {
        new SwingWorker<T, Void>() {
            @Override
            protected T doInBackground() throws Exception {
                return task.call();
            }

            @Override
            protected void done() {
                try {
                    T result = get();
                    if (onSuccess != null) {
                        onSuccess.accept(result);
                    }
                } catch (Exception ex) {
                    if (onError != null) {
                        onError.accept(ApiClient.formatWorkerError(errPrefix, ex));
                    }
                }
            }
        }.execute();
    }
}