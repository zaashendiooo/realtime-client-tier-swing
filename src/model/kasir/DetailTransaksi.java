package model.kasir;

/**
 * Model rincian item pada sebuah transaksi (tabel {@code transaction_details}).
 */
public class DetailTransaksi {

    private String kodeMenu;
    private String namaMenu;
    private String ukuran;
    private String suhu;
    private String catatan;
    private long hargaSatuan;
    private int qty;
    private long subtotal;

    public DetailTransaksi() {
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
        this.kodeMenu = kodeMenu;
        this.namaMenu = namaMenu;
        this.ukuran = ukuran != null ? ukuran : "Standard";
        this.suhu = suhu != null ? suhu : "-";
        this.catatan = catatan != null ? catatan : "";
        this.hargaSatuan = hargaSatuan;
        this.qty = qty;
        this.subtotal = subtotal;
    }

    public String getKodeMenu() {
        return kodeMenu;
    }

    public void setKodeMenu(String kodeMenu) {
        this.kodeMenu = kodeMenu;
    }

    public String getNamaMenu() {
        return namaMenu;
    }

    public void setNamaMenu(String namaMenu) {
        this.namaMenu = namaMenu;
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
        this.catatan = catatan;
    }

    public long getHargaSatuan() {
        return hargaSatuan;
    }

    public void setHargaSatuan(long hargaSatuan) {
        this.hargaSatuan = hargaSatuan;
    }

    public int getQty() {
        return qty;
    }

    public void setQty(int qty) {
        this.qty = qty;
    }

    public long getSubtotal() {
        return subtotal;
    }

    public void setSubtotal(long subtotal) {
        this.subtotal = subtotal;
    }
}
