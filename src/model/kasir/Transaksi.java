package model.kasir;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

/**
 * Model header transaksi penjualan (tabel {@code transactions}) beserta rincian item dan pembayaran.
 */
public class Transaksi {

    private static final DateTimeFormatter WAKTU_FORMATTER = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm:ss");

    private String noNota;
    private LocalDateTime waktu;
    private String namaKasir;
    private String usernameKasir;
    private String namaPelanggan = "Pelanggan Umum";
    private String metodePembayaran; // "Tunai" | "QRIS"
    private long subtotal;
    private long pajakPb1;
    private long totalBayar;
    private long uangDiterima;
    private long kembalian;
    private String status; // "Diproses" | "Siap Diambil" | "Selesai"
    private List<DetailTransaksi> detailItems = new ArrayList<>();

    public Transaksi() {
    }

    public Transaksi(
            String noNota,
            LocalDateTime waktu,
            String namaKasir,
            String metodePembayaran,
            long subtotal,
            long pajakPb1,
            long totalBayar,
            long uangDiterima,
            long kembalian,
            String status,
            List<DetailTransaksi> detailItems) {
        this.noNota = noNota;
        this.waktu = waktu;
        this.namaKasir = namaKasir;
        this.metodePembayaran = metodePembayaran;
        this.subtotal = subtotal;
        this.pajakPb1 = pajakPb1;
        this.totalBayar = totalBayar;
        this.uangDiterima = uangDiterima;
        this.kembalian = kembalian;
        this.status = status;
        if (detailItems != null) {
            this.detailItems = new ArrayList<>(detailItems);
        }
    }

    public String getNoNota() {
        return noNota;
    }

    public void setNoNota(String noNota) {
        this.noNota = noNota;
    }

    public LocalDateTime getWaktu() {
        return waktu;
    }

    public void setWaktu(LocalDateTime waktu) {
        this.waktu = waktu;
    }

    public String getWaktuFormatted() {
        return waktu != null ? waktu.format(WAKTU_FORMATTER) : "-";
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
        return metodePembayaran;
    }

    public void setMetodePembayaran(String metodePembayaran) {
        this.metodePembayaran = metodePembayaran;
    }

    public long getSubtotal() {
        return subtotal;
    }

    public void setSubtotal(long subtotal) {
        this.subtotal = subtotal;
    }

    public long getPajakPb1() {
        return pajakPb1;
    }

    public void setPajakPb1(long pajakPb1) {
        this.pajakPb1 = pajakPb1;
    }

    public long getTotalBayar() {
        return totalBayar;
    }

    public void setTotalBayar(long totalBayar) {
        this.totalBayar = totalBayar;
    }

    public long getUangDiterima() {
        return uangDiterima;
    }

    public void setUangDiterima(long uangDiterima) {
        this.uangDiterima = uangDiterima;
    }

    public long getKembalian() {
        return kembalian;
    }

    public void setKembalian(long kembalian) {
        this.kembalian = kembalian;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public List<DetailTransaksi> getDetailItems() {
        return detailItems;
    }

    public void setDetailItems(List<DetailTransaksi> detailItems) {
        this.detailItems = detailItems != null ? detailItems : new ArrayList<>();
    }
}
