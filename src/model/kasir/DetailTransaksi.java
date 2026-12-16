package model.kasir;

public class DetailTransaksi extends BaseKasirEntity {
    private String kodeMenu;
    private String namaMenu;
    private String ukuran;
    private String suhu;
    private String catatan;
    private long hargaSatuan;
    private int qty;
    private long subtotal;

    public DetailTransaksi() {
        super();
    }

    public DetailTransaksi(String kodeMenu, String namaMenu, long hargaSatuan, int qty) {
        this(kodeMenu, namaMenu, "Standard", "-", "", hargaSatuan, Math.max(1, qty),
                Math.max(0L, hargaSatuan) * Math.max(1, qty));
    }

    public DetailTransaksi(
            String kodeMenu,
            String namaMenu,
            String ukuran,
            String suhu,
            String catatan,
            long hargaSatuan,
            int qty,
            long subtotal) {
        super();
        setKodeMenu(kodeMenu);
        setNamaMenu(namaMenu);
        setUkuran(ukuran);
        setSuhu(suhu);
        setCatatan(catatan);
        setHargaSatuan(hargaSatuan);
        setQty(qty);
        setSubtotal(subtotal);
    }

    public String getKodeMenu() {
        return kodeMenu;
    }

    public void setKodeMenu(String kodeMenu) {
        this.kodeMenu = kodeMenu != null ? kodeMenu.trim() : "";
    }

    public String getNamaMenu() {
        return namaMenu;
    }

    public void setNamaMenu(String namaMenu) {
        this.namaMenu = namaMenu != null ? namaMenu.trim() : "";
    }

    public String getUkuran() {
        return ukuran;
    }

    public void setUkuran(String ukuran) {
        this.ukuran = (ukuran != null && !ukuran.trim().isEmpty()) ? ukuran.trim() : "Standard";
    }

    public String getSuhu() {
        return suhu;
    }

    public void setSuhu(String suhu) {
        this.suhu = (suhu != null && !suhu.trim().isEmpty()) ? suhu.trim() : "-";
    }

    public String getRingkasanVarian() {
        if (suhu == null || suhu.isBlank() || "-".equals(suhu.trim())) {
            return ukuran != null && !ukuran.isBlank() ? ukuran : "Standard";
        }
        return ukuran + " • " + suhu;
    }

    public String getCatatan() {
        return catatan;
    }

    public void setCatatan(String catatan) {
        this.catatan = catatan != null ? catatan.trim() : "";
    }

    public long getHargaSatuan() {
        return hargaSatuan;
    }

    public void setHargaSatuan(long hargaSatuan) {
        this.hargaSatuan = Math.max(0L, hargaSatuan);
    }

    public int getQty() {
        return qty;
    }

    public void setQty(int qty) {
        this.qty = Math.max(1, qty);
    }

    public long getSubtotal() {
        return subtotal;
    }

    public void setSubtotal(long subtotal) {
        this.subtotal = Math.max(0L, subtotal);
    }

    @Override
    public String getEntityIdentifier() {
        return (kodeMenu != null ? kodeMenu : "") + "|" + getRingkasanVarian();
    }

    @Override
    public String getRingkasanInfo() {
        return (namaMenu != null ? namaMenu : "-") + " (" + getRingkasanVarian() + ") x" + qty;
    }

    @Override
    public boolean isValid() {
        return namaMenu != null && !namaMenu.isBlank() && qty >= 1 && hargaSatuan >= 0L && subtotal >= 0L;
    }
}
