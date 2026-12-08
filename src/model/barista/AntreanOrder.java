package model.barista;

import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import model.kasir.DetailTransaksi;
import model.kasir.Transaksi;

/**
 * Model antrean pesanan real-time untuk Modul Barista (order header + detail item).
 */
public class AntreanOrder {

    private static final DateTimeFormatter WAKTU_JAM_FORMATTER = DateTimeFormatter.ofPattern("HH:mm");

    private long id;
    private String kodeTransaksi;
    private String noNota;
    private String waktuMasuk;
    private String ringkasanItem;
    private String statusPembuatan; // "Menunggu" | "Diproses" | "Siap Diambil" | "Selesai"
    private String statusPesanan;
    private String namaKasir;
    private String usernameKasir;
    private String namaPelanggan = "Pelanggan Umum";
    private String metodePembayaran;
    private int totalItem;
    private long totalHarga;
    private String catatan;
    private String tanggalTransaksi;
    private String waktu;
    private String updatedAt;
    private List<DetailTransaksi> detailItems = new ArrayList<>();

    public AntreanOrder() {
    }

    public AntreanOrder(String noNota, String waktuMasuk, String ringkasanItem, String statusPembuatan, String namaKasir) {
        this.noNota = noNota;
        this.kodeTransaksi = noNota;
        this.waktuMasuk = waktuMasuk;
        this.ringkasanItem = ringkasanItem;
        this.statusPembuatan = statusPembuatan;
        this.statusPesanan = statusPembuatan;
        this.namaKasir = namaKasir;
    }

    public static AntreanOrder fromTransaksi(Transaksi trx) {
        if (trx == null) {
            return null;
        }
        AntreanOrder order = new AntreanOrder();
        order.setNoNota(trx.getNoNota());
        order.setKodeTransaksi(trx.getNoNota());
        order.setNamaPelanggan(trx.getNamaPelanggan());
        order.setNamaKasir(trx.getNamaKasir());
        order.setUsernameKasir(trx.getUsernameKasir());
        order.setMetodePembayaran(trx.getMetodePembayaran());
        order.setTotalHarga(trx.getTotalBayar());
        order.setEffectiveStatus(trx.getStatus() != null && !trx.getStatus().isBlank() ? trx.getStatus() : "Menunggu");
        if (trx.getWaktu() != null) {
            order.setWaktu(trx.getWaktu().toString());
            order.setWaktuMasuk(trx.getWaktu().format(WAKTU_JAM_FORMATTER) + " WIB");
        }
        List<DetailTransaksi> items = trx.getDetailItems() != null
                ? new ArrayList<>(trx.getDetailItems())
                : new ArrayList<>();
        order.setDetailItems(items);
        int qtySum = 0;
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < items.size(); i++) {
            DetailTransaksi d = items.get(i);
            qtySum += d.getQty();
            if (i > 0) {
                sb.append(", ");
            }
            sb.append(d.getQty()).append("x ").append(d.getNamaMenu());
        }
        order.setTotalItem(qtySum);
        order.setRingkasanItem(sb.toString());
        return order;
    }

    public long getId() {
        return id;
    }

    public void setId(long id) {
        this.id = id;
    }

    public String getKodeTransaksi() {
        return kodeTransaksi;
    }

    public void setKodeTransaksi(String kodeTransaksi) {
        this.kodeTransaksi = kodeTransaksi;
    }

    public String getNoNota() {
        return noNota;
    }

    public void setNoNota(String noNota) {
        this.noNota = noNota;
    }

    public String getKodeOrNota() {
        if (kodeTransaksi != null && !kodeTransaksi.isBlank()) {
            return kodeTransaksi.trim();
        }
        if (noNota != null && !noNota.isBlank()) {
            return noNota.trim();
        }
        return id > 0 ? String.valueOf(id) : "";
    }

    public String getIdentifierForApi() {
        if (id > 0) {
            return String.valueOf(id);
        }
        return getKodeOrNota();
    }

    public String getWaktuMasuk() {
        return waktuMasuk;
    }

    public void setWaktuMasuk(String waktuMasuk) {
        this.waktuMasuk = waktuMasuk;
    }

    public String getWaktuDisplay() {
        if (waktuMasuk != null && !waktuMasuk.isBlank()) {
            return waktuMasuk.trim();
        }
        String src = (waktu != null && !waktu.isBlank()) ? waktu : tanggalTransaksi;
        if (src != null && src.length() >= 16) {
            String normalized = src.replace(' ', 'T');
            int tIdx = normalized.indexOf('T');
            if (tIdx >= 0 && normalized.length() >= tIdx + 6) {
                return normalized.substring(tIdx + 1, tIdx + 6) + " WIB";
            }
        }
        return "-";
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

    public String getStatusPesanan() {
        return statusPesanan;
    }

    public void setStatusPesanan(String statusPesanan) {
        this.statusPesanan = statusPesanan;
    }

    public String getEffectiveStatus() {
        if (statusPesanan != null && !statusPesanan.isBlank()) {
            return statusPesanan.trim();
        }
        if (statusPembuatan != null && !statusPembuatan.isBlank()) {
            return statusPembuatan.trim();
        }
        return "Menunggu";
    }

    public void setEffectiveStatus(String status) {
        this.statusPesanan = status;
        this.statusPembuatan = status;
    }

    public String getNamaKasir() {
        return namaKasir;
    }

    public void setNamaKasir(String namaKasir) {
        this.namaKasir = namaKasir;
    }

    public String getUsernameKasir() {
        return usernameKasir;
    }

    public void setUsernameKasir(String usernameKasir) {
        this.usernameKasir = usernameKasir;
    }

    public String getNamaPelanggan() {
        return (namaPelanggan != null && !namaPelanggan.trim().isEmpty())
                ? namaPelanggan.trim()
                : "Pelanggan Umum";
    }

    public void setNamaPelanggan(String namaPelanggan) {
        this.namaPelanggan = (namaPelanggan != null && !namaPelanggan.trim().isEmpty())
                ? namaPelanggan.trim()
                : "Pelanggan Umum";
    }

    public String getMetodePembayaran() {
        return metodePembayaran != null ? metodePembayaran : "-";
    }

    public void setMetodePembayaran(String metodePembayaran) {
        this.metodePembayaran = metodePembayaran;
    }

    public int getTotalItem() {
        if (totalItem > 0) {
            return totalItem;
        }
        int sum = 0;
        if (detailItems != null) {
            for (DetailTransaksi d : detailItems) {
                sum += d.getQty();
            }
        }
        return sum;
    }

    public void setTotalItem(int totalItem) {
        this.totalItem = totalItem;
    }

    public long getTotalHarga() {
        return totalHarga;
    }

    public void setTotalHarga(long totalHarga) {
        this.totalHarga = totalHarga;
    }

    public String getCatatan() {
        return catatan;
    }

    public void setCatatan(String catatan) {
        this.catatan = catatan;
    }

    public String getTanggalTransaksi() {
        return tanggalTransaksi;
    }

    public void setTanggalTransaksi(String tanggalTransaksi) {
        this.tanggalTransaksi = tanggalTransaksi;
    }

    public String getWaktu() {
        return waktu;
    }

    public void setWaktu(String waktu) {
        this.waktu = waktu;
    }

    public String getUpdatedAt() {
        return updatedAt;
    }

    public void setUpdatedAt(String updatedAt) {
        this.updatedAt = updatedAt;
    }

    public List<DetailTransaksi> getDetailItems() {
        return detailItems != null ? detailItems : new ArrayList<>();
    }

    public void setDetailItems(List<DetailTransaksi> detailItems) {
        this.detailItems = detailItems != null ? detailItems : new ArrayList<>();
    }
}
