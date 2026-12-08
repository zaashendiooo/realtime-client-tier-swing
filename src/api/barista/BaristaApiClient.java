package api.barista;

import api.kasir.MenuApiClient;
import api.kasir.TransaksiApiClient;
import com.google.gson.reflect.TypeToken;
import common.api.ApiClient;
import common.api.ApiResponse;
import common.config.AppConfig;
import java.lang.reflect.Type;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import model.barista.AntreanOrder;
import model.barista.AntreanResponse;
import model.kasir.MenuItem;
import model.kasir.Transaksi;

/**
 * REST API Client untuk Modul Barista (/barista/antrean dan /barista/stok).
 */
public class BaristaApiClient {

    public AntreanResponse fetchAntreanHariIni() throws Exception {
        if (!AppConfig.USE_MOCK_DATA) {
            String json = ApiClient.get("/barista/antrean");
            Type type = new TypeToken<ApiResponse<AntreanResponse>>() { }.getType();
            ApiResponse<AntreanResponse> resp = ApiClient.getGson().fromJson(json, type);
            if (resp != null && resp.getData() != null) {
                return resp.getData();
            }
            return new AntreanResponse();
        }

        List<Transaksi> allMock = new TransaksiApiClient().fetchAllTransaksi();
        List<AntreanOrder> active = new ArrayList<>();
        List<AntreanOrder> completed = new ArrayList<>();
        AntreanResponse.Summary summary = new AntreanResponse.Summary();

        for (Transaksi trx : allMock) {
            AntreanOrder order = AntreanOrder.fromTransaksi(trx);
            if (order == null) {
                continue;
            }
            String st = order.getEffectiveStatus();
            if ("Selesai".equalsIgnoreCase(st)) {
                summary.setSelesaiHariIni(summary.getSelesaiHariIni() + 1);
                completed.add(order);
            } else if (!"Dibatalkan".equalsIgnoreCase(st)) {
                if ("Menunggu".equalsIgnoreCase(st)) {
                    summary.setMenunggu(summary.getMenunggu() + 1);
                } else if ("Siap Diambil".equalsIgnoreCase(st)) {
                    summary.setSiapDiambil(summary.getSiapDiambil() + 1);
                } else {
                    summary.setDiproses(summary.getDiproses() + 1);
                }
                summary.setTotalAktif(summary.getTotalAktif() + 1);
                active.add(order);
            }
        }
        return new AntreanResponse(active, completed, summary);
    }

    public List<AntreanOrder> fetchAntreanAktif() throws Exception {
        return fetchAntreanHariIni().getActiveOrders();
    }

    public AntreanOrder updateOrderStatus(String idOrKode, String newStatus) throws Exception {
        if (idOrKode == null || idOrKode.isBlank()) {
            throw new IllegalArgumentException("Identifier pesanan wajib diisi.");
        }
        if (!AppConfig.USE_MOCK_DATA) {
            String encodedId = URLEncoder.encode(idOrKode.trim(), StandardCharsets.UTF_8).replace("+", "%20");
            Map<String, Object> payload = new HashMap<>();
            payload.put("status_pesanan", newStatus);
            String json = ApiClient.put("/barista/antrean/" + encodedId + "/status", payload);
            Type type = new TypeToken<ApiResponse<AntreanOrder>>() { }.getType();
            ApiResponse<AntreanOrder> resp = ApiClient.getGson().fromJson(json, type);
            if (resp != null && resp.isSuccess() && resp.getData() != null) {
                return resp.getData();
            }
            String msg = (resp != null && resp.getMessage() != null && !resp.getMessage().isBlank())
                    ? resp.getMessage()
                    : "Gagal memperbarui status pesanan.";
            throw new IllegalStateException(msg);
        }

        AntreanOrder mockUpdated = new AntreanOrder();
        mockUpdated.setNoNota(idOrKode);
        mockUpdated.setKodeTransaksi(idOrKode);
        mockUpdated.setEffectiveStatus(newStatus);
        return mockUpdated;
    }

    public List<MenuItem> fetchStokMenu(String kategori, String keyword) throws Exception {
        if (!AppConfig.USE_MOCK_DATA) {
            StringBuilder qs = new StringBuilder();
            if (kategori != null && !kategori.isBlank() && !"Semua".equalsIgnoreCase(kategori.trim())) {
                qs.append("kategori=").append(URLEncoder.encode(kategori.trim(), StandardCharsets.UTF_8));
            }
            if (keyword != null && !keyword.isBlank()) {
                if (qs.length() > 0) {
                    qs.append('&');
                }
                qs.append("q=").append(URLEncoder.encode(keyword.trim(), StandardCharsets.UTF_8));
            }
            String path = qs.length() > 0 ? "/barista/stok?" + qs : "/barista/stok";
            String json = ApiClient.get(path);
            Type type = new TypeToken<ApiResponse<List<MenuItem>>>() { }.getType();
            ApiResponse<List<MenuItem>> resp = ApiClient.getGson().fromJson(json, type);
            if (resp != null && resp.getData() != null) {
                return resp.getData();
            }
            return new ArrayList<>();
        }

        return new MenuApiClient().fetchAllMenu();
    }

    public MenuItem updateMenuStok(String menuId, Integer stok, Boolean tersedia) throws Exception {
        if (menuId == null || menuId.isBlank()) {
            throw new IllegalArgumentException("ID menu tidak valid.");
        }
        if (!AppConfig.USE_MOCK_DATA) {
            String encodedId = URLEncoder.encode(menuId.trim(), StandardCharsets.UTF_8);
            Map<String, Object> payload = new HashMap<>();
            if (stok != null) {
                payload.put("stok", Math.max(0, stok));
            }
            if (tersedia != null) {
                payload.put("tersedia", Boolean.TRUE.equals(tersedia) ? 1 : 0);
            }
            String json = ApiClient.put("/barista/stok/" + encodedId, payload);
            Type type = new TypeToken<ApiResponse<MenuItem>>() { }.getType();
            ApiResponse<MenuItem> resp = ApiClient.getGson().fromJson(json, type);
            if (resp != null && resp.isSuccess() && resp.getData() != null) {
                return resp.getData();
            }
            String msg = (resp != null && resp.getMessage() != null && !resp.getMessage().isBlank())
                    ? resp.getMessage()
                    : "Gagal memperbarui stok menu.";
            throw new IllegalStateException(msg);
        }

        MenuItem item = new MenuItem();
        item.setId(menuId);
        if (stok != null) {
            item.setStok(Math.max(0, stok));
        }
        if (tersedia != null) {
            item.setActive(tersedia);
        }
        return item;
    }
}
