package model.kasir;

public class MenuItem extends BaseKasirEntity {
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
        super();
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
            int stok) {
        this(id, kodeMenu, idKategori, kategori, minuman, namaMenu, hargaRegular, hargaLarge, stok, true, "");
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
        super();
        setId(id);
        setKodeMenu(kodeMenu);
        setIdKategori(idKategori);
        setKategori(kategori);
        setMinuman(minuman);
        setNamaMenu(namaMenu);
        setHargaRegular(hargaRegular);
        setHargaLarge(hargaLarge);
        setStok(stok);
        setActive(active);
        setDeskripsi(deskripsi);
    }

    public String getId() {
        return id;
    }

    public void setId(String id) {
        this.id = id != null ? id.trim() : null;
    }

    public String getKodeMenu() {
        return kodeMenu;
    }

    public void setKodeMenu(String kodeMenu) {
        this.kodeMenu = kodeMenu != null ? kodeMenu.trim() : "";
    }

    public int getIdKategori() {
        return idKategori;
    }

    public void setIdKategori(int idKategori) {
        this.idKategori = Math.max(1, idKategori);
    }

    public String getKategori() {
        return kategori;
    }

    public void setKategori(String kategori) {
        this.kategori = (kategori != null && !kategori.trim().isEmpty()) ? kategori.trim() : "Coffee";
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
        this.namaMenu = namaMenu != null ? namaMenu.trim() : "";
    }

    public long getHargaRegular() {
        return hargaRegular;
    }

    public void setHargaRegular(long hargaRegular) {
        this.hargaRegular = Math.max(0L, hargaRegular);
    }

    public long getHargaLarge() {
        return hargaLarge;
    }

    public void setHargaLarge(long hargaLarge) {
        this.hargaLarge = Math.max(0L, hargaLarge);
    }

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
        this.stok = Math.max(0, stok);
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
        this.deskripsi = deskripsi != null ? deskripsi.trim() : "";
    }

    public boolean isFreezy() {
        return "Freezy".equalsIgnoreCase(kategori) || idKategori == 3;
    }

    @Override
    public String getEntityIdentifier() {
        if (kodeMenu != null && !kodeMenu.isEmpty()) {
            return kodeMenu;
        }
        return id != null ? id : "";
    }

    @Override
    public String getRingkasanInfo() {
        String safeKode = kodeMenu != null ? kodeMenu : "-";
        String safeNama = namaMenu != null ? namaMenu : "-";
        return safeKode + " - " + safeNama + " (Rp " + hargaRegular + ")";
    }

    @Override
    public boolean isValid() {
        return namaMenu != null && !namaMenu.isBlank() && hargaRegular >= 0L && stok >= 0;
    }
}
