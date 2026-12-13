package api.manager;

import com.google.gson.reflect.TypeToken;
import common.api.ApiClient;
import common.api.ApiResponse;
import java.lang.reflect.Type;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import model.kasir.MenuItem;
import model.manager.KaryawanAccount;
import model.manager.LaporanResult;
import model.manager.RingkasanOmzet;

/**
 * Implementasi REST client Modul Manager yang mengimplementasikan keempat interface
 * tersegregasi ({@link IManagerDashboardApi}, {@link IManagerReportApi},
 * {@link IManagerMenuApi}, {@link IManagerUserApi}).
 */
public class ManagerApiClient implements
        IManagerDashboardApi,
        IManagerReportApi,
        IManagerMenuApi,
        IManagerUserApi {

    @Override
    public RingkasanOmzet fetchRingkasanOmzet() throws Exception {
        String json = ApiClient.get("/manager/dashboard");
        Type type = new TypeToken<ApiResponse<RingkasanOmzet>>() { }.getType();
        ApiResponse<RingkasanOmzet> resp = ApiClient.getGson().fromJson(json, type);
        if (resp != null && resp.getData() != null) {
            return resp.getData();
        }
        return new RingkasanOmzet(0L, 0, "Kopi Kenangan Mantan", 0.0);
    }

    // ==================== CRUD MASTER MENU (TANPA STOK) ====================

    @Override
    public List<MenuItem> fetchMenus(String kategori, String keyword) throws Exception {
        String path = "/manager/manager-menu?kategori=" + encode(kategori) + "&q=" + encode(keyword);
        String json = ApiClient.get(path);
        Type type = new TypeToken<ApiResponse<List<MenuItem>>>() { }.getType();
        ApiResponse<List<MenuItem>> resp = ApiClient.getGson().fromJson(json, type);
        return (resp != null && resp.getData() != null) ? resp.getData() : new ArrayList<>();
    }

    @Override
    public MenuItem createMenu(MenuItem item) throws Exception {
        String json = ApiClient.post("/manager/manager-menu", item);
        Type type = new TypeToken<ApiResponse<MenuItem>>() { }.getType();
        ApiResponse<MenuItem> resp = ApiClient.getGson().fromJson(json, type);
        return resp != null ? resp.getData() : null;
    }

    @Override
    public MenuItem updateMenu(String id, MenuItem item) throws Exception {
        String json = ApiClient.put("/manager/manager-menu/" + id, item);
        Type type = new TypeToken<ApiResponse<MenuItem>>() { }.getType();
        ApiResponse<MenuItem> resp = ApiClient.getGson().fromJson(json, type);
        return resp != null ? resp.getData() : null;
    }

    @Override
    public void deleteMenu(String id) throws Exception {
        ApiClient.delete("/manager/manager-menu/" + id);
    }

    // ==================== CRUD PENGGUNA / KARYAWAN ====================

    @Override
    public List<KaryawanAccount> fetchUsers(String role, String keyword) throws Exception {
        String path = "/manager/user?role=" + encode(role) + "&q=" + encode(keyword);
        String json = ApiClient.get(path);
        Type type = new TypeToken<ApiResponse<List<KaryawanAccount>>>() { }.getType();
        ApiResponse<List<KaryawanAccount>> resp = ApiClient.getGson().fromJson(json, type);
        return (resp != null && resp.getData() != null) ? resp.getData() : new ArrayList<>();
    }

    @Override
    public KaryawanAccount createUser(KaryawanAccount account) throws Exception {
        String json = ApiClient.post("/manager/user", account);
        Type type = new TypeToken<ApiResponse<KaryawanAccount>>() { }.getType();
        ApiResponse<KaryawanAccount> resp = ApiClient.getGson().fromJson(json, type);
        return resp != null ? resp.getData() : null;
    }

    @Override
    public KaryawanAccount updateUser(String id, KaryawanAccount account) throws Exception {
        String json = ApiClient.put("/manager/user/" + id, account);
        Type type = new TypeToken<ApiResponse<KaryawanAccount>>() { }.getType();
        ApiResponse<KaryawanAccount> resp = ApiClient.getGson().fromJson(json, type);
        return resp != null ? resp.getData() : null;
    }

    @Override
    public void deleteUser(String id) throws Exception {
        ApiClient.delete("/manager/user/" + id);
    }

    // ==================== LAPORAN PENJUALAN ====================

    @Override
    public LaporanResult fetchLaporan(String jenis, String startDate, String endDate) throws Exception {
        String path = "/manager/laporan?jenis=" + encode(jenis)
                + "&start=" + encode(startDate)
                + "&end=" + encode(endDate);
        String json = ApiClient.get(path);
        Type type = new TypeToken<ApiResponse<LaporanResult>>() { }.getType();
        ApiResponse<LaporanResult> resp = ApiClient.getGson().fromJson(json, type);
        return resp != null ? resp.getData() : new LaporanResult();
    }

    private String encode(String raw) {
        return URLEncoder.encode(raw == null ? "" : raw.trim(), StandardCharsets.UTF_8);
    }
}
