package model.kasir;

/**
 * Model produk/menu Kopi Kenangan sesuai tabel {@code menus} dan {@code kategori} pada Excel studi kasus.
 */
public class MenuItem {

    private String id;
    private String kodeMenu;
    private int idKategori;
    private String kategori;
    private boolean minuman;
    private String namaMenu;
    private long hargaRegular;
    private long hargaLarge;
    private int stok;
    private boolean active;
    private String deskripsi;

    public MenuItem() {
        this.active = true;
    }

    public MenuItem(
            String id,
            String kodeMenu,
            int idKategori,
            String kategori,
            boolean minuman,
            String namaMenu,
            long hargaRegular,
            long hargaLarge,
            int stok,
            boolean active,
            String deskripsi) {
        this.id = id;
        this.kodeMenu = kodeMenu;
        this.idKategori = idKategori;
        this.kategori = kategori;
        this.minuman = minuman;
        this.namaMenu = namaMenu;
        this.hargaRegular = hargaRegular;
        this.hargaLarge = hargaLarge;
        this.stok = stok;
        this.active = active;
        this.deskripsi = deskripsi;
    }

    public String getId() {
        return id;
    }

    public void setId(String id) {
        this.id = id;
    }

    public String getKodeMenu() {
        return kodeMenu;
    }

    public void setKodeMenu(String kodeMenu) {
        this.kodeMenu = kodeMenu;
    }

    public int getIdKategori() {
        return idKategori;
    }

    public void setIdKategori(int idKategori) {
        this.idKategori = idKategori;
    }

    public String getKategori() {
        return kategori;
    }

    public void setKategori(String kategori) {
        this.kategori = kategori;
    }

    public boolean isMinuman() {
        return minuman;
    }

    public void setMinuman(boolean minuman) {
        this.minuman = minuman;
    }

    public String getNamaMenu() {
        return namaMenu;
    }

    public void setNamaMenu(String namaMenu) {
        this.namaMenu = namaMenu;
    }

    public long getHargaRegular() {
        return hargaRegular;
    }

    public void setHargaRegular(long hargaRegular) {
        this.hargaRegular = hargaRegular;
    }

    public long getHargaLarge() {
        return hargaLarge;
    }

    public void setHargaLarge(long hargaLarge) {
        this.hargaLarge = hargaLarge;
    }

    /**
     * Alias harga dasar (Regular) untuk kompatibilitas tampilan kartu menu.
     */
    public long getHargaDasar() {
        return hargaRegular;
    }

    public boolean hasLargeOption() {
        return minuman && hargaLarge > 0;
    }

    public int getStok() {
        return stok;
    }

    public void setStok(int stok) {
        this.stok = stok;
    }

    public boolean isActive() {
        return active;
    }

    public void setActive(boolean active) {
        this.active = active;
    }

    public String getDeskripsi() {
        return deskripsi;
    }

    public void setDeskripsi(String deskripsi) {
        this.deskripsi = deskripsi;
    }

    public boolean isFreezy() {
        return "Freezy".equalsIgnoreCase(kategori) || idKategori == 3;
    }
}
