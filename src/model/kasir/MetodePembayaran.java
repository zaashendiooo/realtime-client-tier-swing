package model.kasir;

public class MetodePembayaran extends BaseKasirEntity {
    private int id;
    private String namaMetode;
    private String keterangan;

    public MetodePembayaran() {
        super();
    }

    public MetodePembayaran(int id, String namaMetode) {
        this(id, namaMetode, "");
    }

    public MetodePembayaran(int id, String namaMetode, String keterangan) {
        super();
        setId(id);
        setNamaMetode(namaMetode);
        setKeterangan(keterangan);
    }

    public int getId() {
        return id;
    }

    public void setId(int id) {
        this.id = Math.max(0, id);
    }

    public String getNamaMetode() {
        return namaMetode;
    }

    public void setNamaMetode(String namaMetode) {
        this.namaMetode = namaMetode != null ? namaMetode.trim() : "";
    }

    public String getKeterangan() {
        return keterangan;
    }

    public void setKeterangan(String keterangan) {
        this.keterangan = keterangan != null ? keterangan.trim() : "";
    }

    @Override
    public String getEntityIdentifier() {
        return String.valueOf(id);
    }

    @Override
    public String getRingkasanInfo() {
        return (namaMetode != null ? namaMetode : "-") + " (" + (keterangan != null ? keterangan : "") + ")";
    }

    @Override
    public boolean isValid() {
        return id >= 0 && namaMetode != null && !namaMetode.isBlank();
    }
}
