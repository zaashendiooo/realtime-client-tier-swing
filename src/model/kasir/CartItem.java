package model.kasir;

import java.util.Objects;

/**
 * Model item dalam keranjang belanja kasir beserta kustomisasi varian Kopi Kenangan
 * (menggunakan harga_regular dan harga_large eksak per menu dari studi kasus Excel).
 */
public class CartItem {

    private MenuItem menuItem;
    private String ukuran;   // "Regular" | "Large" | "Standard"
    private String suhu;     // "Ice" | "Hot" | "-"
    private String catatan;
    private int qty;

    public CartItem(MenuItem menuItem, String ukuran, String suhu, String catatan, int qty) {
        this.menuItem = menuItem;
        if (menuItem != null && !menuItem.isMinuman()) {
            this.ukuran = "Standard";
            this.suhu = "-";
        } else {
            this.ukuran = ukuran != null && !ukuran.isBlank() ? ukuran : "Regular";
            this.suhu = suhu != null && !suhu.isBlank() ? suhu : "Ice";
        }
        this.catatan = catatan != null ? catatan.trim() : "";
        this.qty = Math.max(1, qty);
    }

    public MenuItem getMenuItem() {
        return menuItem;
    }

    public void setMenuItem(MenuItem menuItem) {
        this.menuItem = menuItem;
    }

    public String getUkuran() {
        return ukuran;
    }

    public void setUkuran(String ukuran) {
        this.ukuran = ukuran;
    }

    public String getSuhu() {
        return suhu;
    }

    public void setSuhu(String suhu) {
        this.suhu = suhu;
    }

    public String getCatatan() {
        return catatan;
    }

    public void setCatatan(String catatan) {
        this.catatan = catatan != null ? catatan.trim() : "";
    }

    public int getQty() {
        return qty;
    }

    public void setQty(int qty) {
        this.qty = Math.max(1, qty);
    }

    /**
     * Harga satuan mengikuti tabel menus: harga_large bila ukuran Large dan tersedia, selain itu harga_regular.
     */
    public long getHargaSatuan() {
        if (menuItem == null) {
            return 0L;
        }
        if ("Large".equalsIgnoreCase(ukuran) && menuItem.hasLargeOption()) {
            return menuItem.getHargaLarge();
        }
        return menuItem.getHargaRegular();
    }

    public long getSubtotal() {
        return getHargaSatuan() * qty;
    }

    /**
     * Kunci unik untuk menggabungkan item di keranjang jika opsi kustomisasi identik.
     */
    public String getVariantKey() {
        String id = menuItem != null ? menuItem.getId() : "";
        return String.join("|",
                id,
                Objects.toString(ukuran, ""),
                Objects.toString(suhu, ""),
                Objects.toString(catatan, "").toLowerCase());
    }

    /**
     * Ringkasan kustomisasi satu baris untuk tampilan keranjang dan struk.
     */
    public String getRingkasanKustomisasi() {
        if (menuItem != null && menuItem.isMinuman()) {
            if (suhu != null && !suhu.isBlank() && !"-".equals(suhu.trim())) {
                return ukuran + " • " + suhu;
            }
            return ukuran;
        }
        return "Standard";
    }
}
