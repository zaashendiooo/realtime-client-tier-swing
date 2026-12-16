package model.kasir;

import java.util.Objects;

public class CartItem extends BaseKasirEntity {
    private MenuItem menuItem;
    private String ukuran;
    private String suhu;
    private String catatan;
    private int qty;

    public CartItem() {
        this(null, "Regular", "Ice", "", 1);
    }

    public CartItem(MenuItem menuItem, int qty) {
        this(menuItem, "Regular", "Ice", "", qty);
    }

    public CartItem(MenuItem menuItem, String ukuran, String suhu, String catatan, int qty) {
        super();
        setMenuItem(menuItem);
        setUkuran(ukuran);
        setSuhu(suhu);
        setCatatan(catatan);
        setQty(qty);
    }

    public MenuItem getMenuItem() {
        return menuItem;
    }

    public void setMenuItem(MenuItem menuItem) {
        this.menuItem = menuItem;
        if (menuItem != null && !menuItem.isMinuman()) {
            this.ukuran = "Standard";
            this.suhu = "-";
        }
    }

    public String getUkuran() {
        return ukuran;
    }

    public void setUkuran(String ukuran) {
        if (menuItem != null && !menuItem.isMinuman()) {
            this.ukuran = "Standard";
            return;
        }
        this.ukuran = (ukuran != null && !ukuran.trim().isEmpty()) ? ukuran.trim() : "Regular";
    }

    public String getSuhu() {
        return suhu;
    }

    public void setSuhu(String suhu) {
        if (menuItem != null && !menuItem.isMinuman()) {
            this.suhu = "-";
            return;
        }
        this.suhu = (suhu != null && !suhu.trim().isEmpty()) ? suhu.trim() : "Ice";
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

    public String getVariantKey() {
        String id = menuItem != null && menuItem.getId() != null ? menuItem.getId() : "";
        return String.join("|",
                id,
                Objects.toString(ukuran, ""),
                Objects.toString(suhu, ""),
                Objects.toString(catatan, "").toLowerCase());
    }

    public String getRingkasanKustomisasi() {
        if (menuItem != null && menuItem.isMinuman()) {
            if (suhu != null && !suhu.isBlank() && !"-".equals(suhu.trim())) {
                return ukuran + " • " + suhu;
            }
            return ukuran;
        }
        return "Standard";
    }

    @Override
    public String getEntityIdentifier() {
        return getVariantKey();
    }

    @Override
    public String getRingkasanInfo() {
        String nama = menuItem != null && menuItem.getNamaMenu() != null ? menuItem.getNamaMenu() : "-";
        return nama + " (" + getRingkasanKustomisasi() + ") x" + qty;
    }

    @Override
    public boolean isValid() {
        return menuItem != null && menuItem.isValid() && qty >= 1;
    }
}
