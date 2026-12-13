package controller.manager;

import api.manager.IManagerDashboardApi;
import api.manager.IManagerMenuApi;
import api.manager.IManagerReportApi;
import api.manager.IManagerUserApi;
import api.manager.ManagerApiClient;
import java.util.List;
import java.util.Objects;
import java.util.function.Consumer;
import model.kasir.MenuItem;
import model.manager.KaryawanAccount;
import model.manager.LaporanResult;
import model.manager.RingkasanOmzet;
import worker.manager.DeleteMenuWorker;
import worker.manager.DeleteUserWorker;
import worker.manager.LoadDashboardWorker;
import worker.manager.LoadLaporanWorker;
import worker.manager.LoadMenusWorker;
import worker.manager.LoadUsersWorker;
import worker.manager.SaveMenuWorker;
import worker.manager.SaveUserWorker;

/**
 * Controller Modul Manager yang menerapkan Dependency Inversion Principle (DIP)
 * melalui Constructor Injection terhadap interface API tersegregasi (ISP),
 * serta mengeksekusi seluruh operasi API secara asinkron menggunakan {@code SwingWorker}.
 */
public class ManagerController {

    private final IManagerDashboardApi dashboardApi;
    private final IManagerReportApi reportApi;
    private final IManagerMenuApi menuApi;
    private final IManagerUserApi userApi;

    /**
     * Konstruktor default untuk kompatibilitas mundur (backward-compatible).
     */
    public ManagerController() {
        this(new ManagerApiClient());
    }

    /**
     * Konstruktor overloading untuk injeksi implementasi tunggal {@link ManagerApiClient}.
     */
    public ManagerController(ManagerApiClient apiClient) {
        this(
                Objects.requireNonNull(apiClient, "apiClient tidak boleh null"),
                apiClient,
                apiClient,
                apiClient);
    }

    /**
     * Konstruktor Dependency Injection untuk menginjeksi masing-masing abstraksi API tersegregasi.
     */
    public ManagerController(
            IManagerDashboardApi dashboardApi,
            IManagerReportApi reportApi,
            IManagerMenuApi menuApi,
            IManagerUserApi userApi) {
        this.dashboardApi = Objects.requireNonNull(dashboardApi, "dashboardApi tidak boleh null");
        this.reportApi = Objects.requireNonNull(reportApi, "reportApi tidak boleh null");
        this.menuApi = Objects.requireNonNull(menuApi, "menuApi tidak boleh null");
        this.userApi = Objects.requireNonNull(userApi, "userApi tidak boleh null");
    }

    public void loadRingkasan(Consumer<RingkasanOmzet> onLoaded, Consumer<String> onError) {
        new LoadDashboardWorker(dashboardApi, onLoaded, onError).execute();
    }

    public void loadMenus(String kategori, String keyword, Consumer<List<MenuItem>> onLoaded, Consumer<String> onError) {
        new LoadMenusWorker(menuApi, kategori, keyword, onLoaded, onError).execute();
    }

    public void saveMenu(MenuItem item, boolean isEdit, Consumer<MenuItem> onSaved, Consumer<String> onError) {
        new SaveMenuWorker(menuApi, item, isEdit, onSaved, onError).execute();
    }

    public void deleteMenu(String id, Runnable onDeleted, Consumer<String> onError) {
        new DeleteMenuWorker(menuApi, id, onDeleted, onError).execute();
    }

    public void loadUsers(String role, String keyword, Consumer<List<KaryawanAccount>> onLoaded, Consumer<String> onError) {
        new LoadUsersWorker(userApi, role, keyword, onLoaded, onError).execute();
    }

    public void saveUser(KaryawanAccount acc, boolean isEdit, Consumer<KaryawanAccount> onSaved, Consumer<String> onError) {
        new SaveUserWorker(userApi, acc, isEdit, onSaved, onError).execute();
    }

    public void deleteUser(String id, Runnable onDeleted, Consumer<String> onError) {
        new DeleteUserWorker(userApi, id, onDeleted, onError).execute();
    }

    public void loadLaporan(String jenis, String start, String end, Consumer<LaporanResult> onLoaded, Consumer<String> onError) {
        new LoadLaporanWorker(reportApi, jenis, start, end, onLoaded, onError).execute();
    }
}
