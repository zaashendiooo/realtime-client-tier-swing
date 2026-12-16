package model.kasir;

public class Kategori extends BaseKasirEntity {
    private int id;
    private String namaKategori;
    private boolean minuman;

    public Kategori() {
        super();
    }

    public Kategori(int id, String namaKategori) {
        this(id, namaKategori, true);
    }

    public Kategori(int id, String namaKategori, boolean minuman) {
        super();
        setId(id);
        setNamaKategori(namaKategori);
        setMinuman(minuman);
    }

    public int getId() {
        return id;
    }

    public void setId(int id) {
        this.id = Math.max(0, id);
    }

    public String getNamaKategori() {
        return namaKategori;
    }

    public void setNamaKategori(String namaKategori) {
        this.namaKategori = namaKategori != null ? namaKategori.trim() : "";
    }

    public boolean isMinuman() {
        return minuman;
    }

    public void setMinuman(boolean minuman) {
        this.minuman = minuman;
    }

    @Override
    public String getEntityIdentifier() {
        return String.valueOf(id);
    }

    @Override
    public String getRingkasanInfo() {
        return id + " - " + (namaKategori != null ? namaKategori : "-");
    }

    @Override
    public boolean isValid() {
        return id >= 0 && namaKategori != null && !namaKategori.isBlank();
    }
}
