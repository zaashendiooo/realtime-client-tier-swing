package model.kasir;

/**
 * Model tabel kategori produk ComPOS — Kopi Kenangan.
 */
public class Kategori {

    private int id;
    private String namaKategori;
    private boolean minuman;

    public Kategori() {
    }

    public Kategori(int id, String namaKategori, boolean minuman) {
        this.id = id;
        this.namaKategori = namaKategori;
        this.minuman = minuman;
    }

    public int getId() {
        return id;
    }

    public void setId(int id) {
        this.id = id;
    }

    public String getNamaKategori() {
        return namaKategori;
    }

    public void setNamaKategori(String namaKategori) {
        this.namaKategori = namaKategori;
    }

    public boolean isMinuman() {
        return minuman;
    }

    public void setMinuman(boolean minuman) {
        this.minuman = minuman;
    }
}
