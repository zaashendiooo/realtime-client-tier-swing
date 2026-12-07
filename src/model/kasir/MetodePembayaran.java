package model.kasir;

/**
 * Model tabel metode_pembayaran sesuai studi kasus ComPOS Kopi Kenangan.
 */
public class MetodePembayaran {

    private int id;
    private String namaMetode;
    private String keterangan;

    public MetodePembayaran() {
    }

    public MetodePembayaran(int id, String namaMetode, String keterangan) {
        this.id = id;
        this.namaMetode = namaMetode;
        this.keterangan = keterangan;
    }

    public int getId() {
        return id;
    }

    public void setId(int id) {
        this.id = id;
    }

    public String getNamaMetode() {
        return namaMetode;
    }

    public void setNamaMetode(String namaMetode) {
        this.namaMetode = namaMetode;
    }

    public String getKeterangan() {
        return keterangan;
    }

    public void setKeterangan(String keterangan) {
        this.keterangan = keterangan;
    }
}
