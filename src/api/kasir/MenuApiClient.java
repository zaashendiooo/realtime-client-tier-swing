package api.kasir;

import com.google.gson.reflect.TypeToken;
import common.api.ApiClient;
import common.api.ApiResponse;
import common.config.AppConfig;
import java.lang.reflect.Type;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import model.kasir.CartItem;
import model.kasir.Kategori;
import model.kasir.MenuItem;

/**
 * Klien REST API untuk katalog menu Kopi Kenangan (/menu) dengan repositori
 * mock thread-safe berisi 4 kategori dan 12 menu eksak sesuai Excel studi kasus.
 */
public class MenuApiClient {

    private static final List<Kategori> MOCK_KATEGORI = Arrays.asList(
            new Kategori(1, "Coffee", true),
            new Kategori(2, "Non-Coffee", true),
            new Kategori(3, "Freezy", true),
            new Kategori(4, "Food", false));

    private static final List<MenuItem> MOCK_MENUS = new ArrayList<>();

    static {
        // 1..5 Coffee (id_kategori = 1, is_minuman = true)
        MOCK_MENUS.add(new MenuItem("1", "KK-CF-001", 1, "Coffee", true,
                "Kopi Kenangan Mantan", 18000, 24000, 50, true,
                "Espresso house blend berpadu susu segar dan gula aren khas Kopi Kenangan."));
        MOCK_MENUS.add(new MenuItem("2", "KK-CF-002", 1, "Coffee", true,
                "Americano", 15000, 18000, 45, true,
                "Espresso arabika pilihan diseduh air mineral seimbang tanpa gula."));
        MOCK_MENUS.add(new MenuItem("3", "KK-CF-003", 1, "Coffee", true,
                "Caramel Macchiato", 28000, 38000, 30, true,
                "Susu steamed lembut, espresso, dan sirup karamel manis gurih."));
        MOCK_MENUS.add(new MenuItem("4", "KK-CF-004", 1, "Coffee", true,
                "Dua Shot Iced Shaken", 24000, 30000, 35, true,
                "Double shot espresso dikocok dingin bersama susu creamy."));
        MOCK_MENUS.add(new MenuItem("5", "KK-CF-005", 1, "Coffee", true,
                "Kopi Susu Black Aren", 20000, 26000, 40, true,
                "Espresso signature dengan ekstrak gula aren hitam dan krimer lembut."));

        // 6..8 Non-Coffee (id_kategori = 2, is_minuman = true)
        MOCK_MENUS.add(new MenuItem("6", "KK-NC-001", 2, "Non-Coffee", true,
                "Thai Tea", 18000, 22000, 40, true,
                "Teh Thailand seduh klasik berpadu susu evaporasi manis."));
        MOCK_MENUS.add(new MenuItem("7", "KK-NC-002", 2, "Non-Coffee", true,
                "Milo Dinosaurus", 20000, 27000, 35, true,
                "Susu cokelat malt Milo dingin dengan taburan bubuk Milo melimpah."));
        MOCK_MENUS.add(new MenuItem("8", "KK-NC-003", 2, "Non-Coffee", true,
                "Dutch Chocolate", 26000, 36000, 25, true,
                "Cokelat Belanda pekat bertekstur lembut untuk pecinta non-kopi."));

        // 9..10 Freezy (id_kategori = 3, is_minuman = true)
        MOCK_MENUS.add(new MenuItem("9", "KK-FZ-001", 3, "Freezy", true,
                "Freezy Kopi Kenangan Mantan", 28000, 34000, 20, true,
                "Versi ice blended segar dari Kopi Kenangan Mantan dengan whipped cream."));
        MOCK_MENUS.add(new MenuItem("10", "KK-FZ-002", 3, "Freezy", true,
                "Freezy Mocha Chip", 30000, 36000, 20, true,
                "Es blender cokelat-kopi renyah dengan taburan choco chip."));

        // 11..12 Food (id_kategori = 4, is_minuman = false, harga_large = 0)
        MOCK_MENUS.add(new MenuItem("11", "KK-FD-001", 4, "Food", false,
                "Roti Cokelat Klasik", 9000, 0, 30, true,
                "Roti lembut panggang dengan isian cokelat lumer."));
        MOCK_MENUS.add(new MenuItem("12", "KK-FD-002", 4, "Food", false,
                "Kenangan Toast Wagyu Sapi", 21000, 0, 15, true,
                "Roti panggang renyah isi daging wagyu sapi gurih dan saus spesial."));
    }

    public List<Kategori> fetchAllKategori() {
        if (!AppConfig.USE_MOCK_DATA) {
            try {
                String json = ApiClient.get("/kategori");
                Type responseType = new TypeToken<ApiResponse<List<Kategori>>>() { }.getType();
                ApiResponse<List<Kategori>> apiResp = ApiClient.getGson().fromJson(json, responseType);
                if (apiResp != null && apiResp.getData() != null) {
                    return apiResp.getData();
                }
            } catch (Exception ignored) {
                // Fallback ke daftar kategori default bila belum terhubung
            }
        }
        return new ArrayList<>(MOCK_KATEGORI);
    }

    public List<MenuItem> fetchAllMenu() throws Exception {
        if (!AppConfig.USE_MOCK_DATA) {
            String json = ApiClient.get("/menu");
            Type responseType = new TypeToken<ApiResponse<List<MenuItem>>>() { }.getType();
            ApiResponse<List<MenuItem>> apiResp = ApiClient.getGson().fromJson(json, responseType);
            if (apiResp != null && apiResp.getData() != null) {
                return apiResp.getData();
            }
            return new ArrayList<>();
        }

        synchronized (MOCK_MENUS) {
            List<MenuItem> copy = new ArrayList<>(MOCK_MENUS.size());
            for (MenuItem m : MOCK_MENUS) {
                if (!m.isActive()) {
                    continue;
                }
                copy.add(new MenuItem(
                        m.getId(),
                        m.getKodeMenu(),
                        m.getIdKategori(),
                        m.getKategori(),
                        m.isMinuman(),
                        m.getNamaMenu(),
                        m.getHargaRegular(),
                        m.getHargaLarge(),
                        m.getStok(),
                        m.isActive(),
                        m.getDeskripsi()));
            }
            return copy;
        }
    }

    /**
     * Mengurangi stok pada repositori lokal setelah transaksi berhasil diproses.
     */
    public void deductStock(List<CartItem> items) {
        if (!AppConfig.USE_MOCK_DATA) {
            return;
        }
        if (items == null || items.isEmpty()) {
            return;
        }
        synchronized (MOCK_MENUS) {
            for (CartItem cartItem : items) {
                if (cartItem.getMenuItem() == null) {
                    continue;
                }
                String targetId = cartItem.getMenuItem().getId();
                for (MenuItem stored : MOCK_MENUS) {
                    if (stored.getId().equals(targetId)) {
                        int updated = Math.max(0, stored.getStok() - cartItem.getQty());
                        stored.setStok(updated);
                        break;
                    }
                }
            }
        }
    }
}
