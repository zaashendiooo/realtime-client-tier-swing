package model.barista;

/**
 * Skeleton model antrean pesanan real-time untuk dikembangkan rekan tim Modul Barista.
 */
public class AntreanOrder {

    private String noNota;
    private String waktuMasuk;
    private String ringkasanItem;
    private String statusPembuatan; // "Menunggu" | "Diproses" | "Siap Diambil"
    private String namaKasir;

    public AntreanOrder() {
    }

    public AntreanOrder(String noNota, String waktuMasuk, String ringkasanItem, String statusPembuatan, String namaKasir) {
        this.noNota = noNota;
        this.waktuMasuk = waktuMasuk;
        this.ringkasanItem = ringkasanItem;
        this.statusPembuatan = statusPembuatan;
        this.namaKasir = namaKasir;
    }

    public String getNoNota() {
        return noNota;
    }

    public void setNoNota(String noNota) {
        this.noNota = noNota;
    }

    public String getWaktuMasuk() {
        return waktuMasuk;
    }

    public void setWaktuMasuk(String waktuMasuk) {
        this.waktuMasuk = waktuMasuk;
    }

    public String getRingkasanItem() {
        return ringkasanItem;
    }

    public void setRingkasanItem(String ringkasanItem) {
        this.ringkasanItem = ringkasanItem;
    }

    public String getStatusPembuatan() {
        return statusPembuatan;
    }

    public void setStatusPembuatan(String statusPembuatan) {
        this.statusPembuatan = statusPembuatan;
    }

    public String getNamaKasir() {
        return namaKasir;
    }

    public void setNamaKasir(String namaKasir) {
        this.namaKasir = namaKasir;
    }
}
