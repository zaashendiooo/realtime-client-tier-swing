package controller.kasir;

import api.kasir.IKasirMenuApi;
import api.kasir.IKasirTransaksiApi;
import api.kasir.MenuApiClient;
import api.kasir.TransaksiApiClient;
import common.config.AppConfig;
import common.session.UserSession;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;
import java.util.function.Consumer;
import model.kasir.CartItem;
import model.kasir.DetailTransaksi;
import model.kasir.MenuItem;
import model.kasir.PembayaranFactory;
import model.kasir.PembayaranStrategy;
import model.kasir.Transaksi;
import worker.kasir.LoadMenuWorker;
import worker.kasir.SaveTransaksiWorker;

public class KasirController {
    private final IKasirMenuApi menuApiClient;
    private final IKasirTransaksiApi transaksiApiClient;

    private final List<MenuItem> masterMenus = new ArrayList<>();
    private final List<CartItem> cartItems = new ArrayList<>();

    private String activeCategory = "Semua";
    private String searchKeyword = "";
    private Consumer<List<MenuItem>> lastMenuLoadCallback;

    public KasirController() {
        this(new MenuApiClient(), new TransaksiApiClient());
    }

    public KasirController(IKasirMenuApi menuApiClient, IKasirTransaksiApi transaksiApiClient) {
        this.menuApiClient = Objects.requireNonNull(menuApiClient, "menuApiClient tidak boleh null");
        this.transaksiApiClient = Objects.requireNonNull(transaksiApiClient, "transaksiApiClient tidak boleh null");
        if (AppConfig.USE_MOCK_DATA) {
            try {
                loadMenusSync();
            } catch (Exception ex) {
                ex.printStackTrace();
            }
        }
    }

    public void loadMenus(Consumer<List<MenuItem>> onSuccess) {
        loadMenus(onSuccess, null);
    }

    public void loadMenus(Consumer<List<MenuItem>> onSuccess, Consumer<String> onError) {
        if (onSuccess != null) {
            this.lastMenuLoadCallback = onSuccess;
        }
        LoadMenuWorker worker = new LoadMenuWorker(
                menuApiClient,
                menus -> {
                    masterMenus.clear();
                    if (menus != null) {
                        masterMenus.addAll(menus);
                    }
                    syncCartMenuReferences();
                    if (onSuccess != null) {
                        onSuccess.accept(getFilteredMenus());
                    }
                },
                onError);
        worker.execute();
    }

    public void loadMenusSync() throws Exception {
        List<MenuItem> menus = menuApiClient.fetchAllMenu();
        masterMenus.clear();
        if (menus != null) {
            masterMenus.addAll(menus);
        }
        syncCartMenuReferences();
    }

    private void syncCartMenuReferences() {
        for (CartItem ci : cartItems) {
            MenuItem cartMenu = ci.getMenuItem();
            if (cartMenu == null) {
                continue;
            }
            for (MenuItem latest : masterMenus) {
                if (latest.getId().equals(cartMenu.getId())) {
                    cartMenu.setStok(latest.getStok());
                    cartMenu.setActive(latest.isActive());
                    cartMenu.setHargaRegular(latest.getHargaRegular());
                    cartMenu.setHargaLarge(latest.getHargaLarge());
                    break;
                }
            }
        }
    }

    public String getActiveCategory() {
        return activeCategory;
    }

    public void setActiveCategory(String activeCategory) {
        this.activeCategory = activeCategory != null ? activeCategory : "Semua";
    }

    public String getSearchKeyword() {
        return searchKeyword;
    }

    public void setSearchKeyword(String searchKeyword) {
        this.searchKeyword = searchKeyword != null ? searchKeyword.trim() : "";
    }

    public List<MenuItem> getFilteredMenus() {
        List<MenuItem> result = new ArrayList<>();
        String q = searchKeyword.toLowerCase();
        for (MenuItem item : masterMenus) {
            boolean matchCategory = "Semua".equalsIgnoreCase(activeCategory)
                    || activeCategory.equalsIgnoreCase(item.getKategori());
            boolean matchQuery = q.isEmpty()
                    || (item.getNamaMenu() != null && item.getNamaMenu().toLowerCase().contains(q))
                    || (item.getKodeMenu() != null && item.getKodeMenu().toLowerCase().contains(q));
            if (matchCategory && matchQuery) {
                result.add(item);
            }
        }
        result.sort(Comparator.comparingInt(item -> getRemainingAvailableStock(item) > 0 ? 0 : 1));
        return Collections.unmodifiableList(result);
    }

    public int getCartQtyForMenu(String menuId) {
        int total = 0;
        for (CartItem ci : cartItems) {
            if (ci.getMenuItem() != null && ci.getMenuItem().getId().equals(menuId)) {
                total += ci.getQty();
            }
        }
        return total;
    }

    public int getRemainingAvailableStock(MenuItem menu) {
        if (menu == null) {
            return 0;
        }
        int latestStock = menu.getStok();
        boolean latestActive = menu.isActive();
        for (MenuItem m : masterMenus) {
            if (m.getId().equals(menu.getId())) {
                latestStock = m.getStok();
                latestActive = m.isActive();
                break;
            }
        }
        if (!latestActive) {
            return 0;
        }
        return Math.max(0, latestStock - getCartQtyForMenu(menu.getId()));
    }

    public boolean applyRealtimeMenuStockUpdate(String menuId, Integer stok, Boolean active) {
        if (menuId == null || menuId.isBlank()) {
            return false;
        }
        boolean updated = false;
        for (MenuItem m : masterMenus) {
            if (menuId.equals(m.getId())) {
                if (stok != null) {
                    m.setStok(Math.max(0, stok));
                }
                if (active != null) {
                    m.setActive(active);
                }
                updated = true;
                break;
            }
        }
        if (updated) {
            syncCartMenuReferences();
        }
        return updated;
    }

    public List<CartItem> getCartItems() {
        return Collections.unmodifiableList(cartItems);
    }

    public boolean addOrMergeItem(CartItem newItem) {
        if (newItem == null || newItem.getMenuItem() == null) {
            return false;
        }
        int remaining = getRemainingAvailableStock(newItem.getMenuItem());
        if (remaining <= 0 || newItem.getQty() > remaining) {
            return false;
        }
        String key = newItem.getVariantKey();
        for (CartItem existing : cartItems) {
            if (existing.getVariantKey().equals(key)) {
                existing.setQty(existing.getQty() + newItem.getQty());
                return true;
            }
        }
        cartItems.add(newItem);
        return true;
    }

    public boolean incrementItemQty(int index) {
        if (index < 0 || index >= cartItems.size()) {
            return false;
        }
        CartItem item = cartItems.get(index);
        if (getRemainingAvailableStock(item.getMenuItem()) <= 0) {
            return false;
        }
        item.setQty(item.getQty() + 1);
        return true;
    }

    public void decrementOrRemoveItem(int index) {
        if (index < 0 || index >= cartItems.size()) {
            return;
        }
        CartItem item = cartItems.get(index);
        if (item.getQty() <= 1) {
            cartItems.remove(index);
        } else {
            item.setQty(item.getQty() - 1);
        }
    }

    public void removeItem(int index) {
        if (index >= 0 && index < cartItems.size()) {
            cartItems.remove(index);
        }
    }

    public void clearCart() {
        cartItems.clear();
    }

    public int getTotalCartQty() {
        int count = 0;
        for (CartItem item : cartItems) {
            count += item.getQty();
        }
        return count;
    }

    public long getSubtotal() {
        long sum = 0;
        for (CartItem item : cartItems) {
            sum += item.getSubtotal();
        }
        return sum;
    }

    public long getPajakPb1() {
        return Math.round(getSubtotal() * AppConfig.PAJAK_PB1_RATE);
    }

    public long getTotalBayar() {
        return getSubtotal() + getPajakPb1();
    }

    public String getNextPreviewInvoiceNumber() {
        return TransaksiApiClient.peekNextNoNota();
    }

    public void checkout(
            String metodePembayaran,
            long uangDiterima,
            Consumer<Transaksi> onSuccess,
            Consumer<String> onError) {
        checkout(metodePembayaran, uangDiterima, "Pelanggan Umum", onSuccess, onError);
    }

    public void checkout(
            String metodePembayaran,
            long uangDiterima,
            String namaPelanggan,
            Consumer<Transaksi> onSuccess,
            Consumer<String> onError) {
        if (cartItems.isEmpty()) {
            if (onError != null) {
                onError.accept("Keranjang belanja masih kosong.");
            }
            return;
        }

        long subtotal = getSubtotal();
        long pajak = getPajakPb1();
        long total = subtotal + pajak;

        PembayaranStrategy strategy = PembayaranFactory.create(metodePembayaran);
        try {
            strategy.validasi(total, uangDiterima);
        } catch (IllegalArgumentException ex) {
            if (onError != null) {
                onError.accept(ex.getMessage());
            }
            return;
        }

        long paidAmount = strategy.hitungUangDiterima(total, uangDiterima);
        long changeAmount = strategy.hitungKembalian(total, uangDiterima);

        Transaksi transaksi = buildTransaksi(
                strategy.getNamaMetode(),
                namaPelanggan,
                subtotal,
                pajak,
                total,
                paidAmount,
                changeAmount);
        List<CartItem> snapshot = new ArrayList<>(cartItems);

        SaveTransaksiWorker worker = new SaveTransaksiWorker(
                transaksiApiClient,
                menuApiClient,
                transaksi,
                snapshot,
                saved -> {
                    applyLocalStockDeduction(snapshot);
                    cartItems.clear();
                    if (onSuccess != null) {
                        onSuccess.accept(saved);
                    }
                    if (!AppConfig.USE_MOCK_DATA) {
                        loadMenus(
                                lastMenuLoadCallback,
                                err -> System.err.println("Gagal menyinkronkan stok menu: " + err));
                    }
                },
                onError);
        worker.execute();
    }

    public Transaksi checkoutSyncForTest(String metodePembayaran, long uangDiterima) throws Exception {
        return checkoutSyncForTest(metodePembayaran, uangDiterima, "Pelanggan Umum");
    }

    public Transaksi checkoutSyncForTest(String metodePembayaran, long uangDiterima, String namaPelanggan) throws Exception {
        if (cartItems.isEmpty()) {
            throw new IllegalStateException("Keranjang kosong");
        }
        long subtotal = getSubtotal();
        long pajak = getPajakPb1();
        long total = subtotal + pajak;

        PembayaranStrategy strategy = PembayaranFactory.create(metodePembayaran);
        strategy.validasi(total, uangDiterima);

        long paid = strategy.hitungUangDiterima(total, uangDiterima);
        long change = strategy.hitungKembalian(total, uangDiterima);

        Transaksi trx = buildTransaksi(strategy.getNamaMetode(), namaPelanggan, subtotal, pajak, total, paid, change);
        List<CartItem> snapshot = new ArrayList<>(cartItems);
        menuApiClient.deductStock(snapshot);
        Transaksi saved = transaksiApiClient.saveTransaksi(trx);
        applyLocalStockDeduction(snapshot);
        cartItems.clear();
        return saved;
    }

    private Transaksi buildTransaksi(
            String metodePembayaran,
            String namaPelanggan,
            long subtotal,
            long pajak,
            long total,
            long paidAmount,
            long changeAmount) {
        List<DetailTransaksi> details = new ArrayList<>(cartItems.size());
        for (CartItem ci : cartItems) {
            MenuItem m = ci.getMenuItem();
            details.add(new DetailTransaksi(
                    m.getKodeMenu(),
                    m.getNamaMenu(),
                    ci.getUkuran(),
                    ci.getSuhu(),
                    ci.getCatatan(),
                    ci.getHargaSatuan(),
                    ci.getQty(),
                    ci.getSubtotal()));
        }
        String kasirName = UserSession.getCurrentUser().getNama();
        Transaksi trx = new Transaksi(
                TransaksiApiClient.generateNextNoNota(),
                LocalDateTime.now(),
                kasirName,
                metodePembayaran,
                subtotal,
                pajak,
                total,
                paidAmount,
                changeAmount,
                "Menunggu",
                details);
        trx.setUsernameKasir(UserSession.getCurrentUser().getUsername());
        trx.setNamaPelanggan(normalizeNamaPelanggan(namaPelanggan));
        return trx;
    }

    private static String normalizeNamaPelanggan(String raw) {
        if (raw == null) {
            return "Pelanggan Umum";
        }
        String cleaned = raw.trim();
        if (cleaned.isEmpty()) {
            return "Pelanggan Umum";
        }
        return cleaned.length() > 100 ? cleaned.substring(0, 100) : cleaned;
    }

    private void applyLocalStockDeduction(List<CartItem> snapshot) {
        for (CartItem ci : snapshot) {
            String targetId = ci.getMenuItem().getId();
            for (MenuItem m : masterMenus) {
                if (m.getId().equals(targetId)) {
                    m.setStok(Math.max(0, m.getStok() - ci.getQty()));
                    break;
                }
            }
        }
    }
}
