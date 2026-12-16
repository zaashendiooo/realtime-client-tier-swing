package model.kasir;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class Transaksi extends BaseKasirEntity {
    private static final DateTimeFormatter WAKTU_FORMATTER = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm:ss");

    private String noNota;
    private LocalDateTime waktu;
    private String namaKasir;
    private String usernameKasir;
    private String namaPelanggan = "Pelanggan Umum";
    private String metodePembayaran;
    private long subtotal;
    private long pajakPb1;
    private long totalBayar;
    private long uangDiterima;
    private long kembalian;
    private String status;
    private List<DetailTransaksi> detailItems = new ArrayList<>();

    public Transaksi() {
        super();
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
        this(noNota, waktu, namaKasir, "Pelanggan Umum", metodePembayaran, subtotal, pajakPb1, totalBayar, uangDiterima,
                kembalian, status, detailItems);
    }

    public Transaksi(
            String noNota,
            LocalDateTime waktu,
            String namaKasir,
            String namaPelanggan,
            String metodePembayaran,
            long subtotal,
            long pajakPb1,
            long totalBayar,
            long uangDiterima,
            long kembalian,
            String status,
            List<DetailTransaksi> detailItems) {
        super();
        setNoNota(noNota);
        setWaktu(waktu);
        setNamaKasir(namaKasir);
        setNamaPelanggan(namaPelanggan);
        setMetodePembayaran(metodePembayaran);
        setSubtotal(subtotal);
        setPajakPb1(pajakPb1);
        setTotalBayar(totalBayar);
        setUangDiterima(uangDiterima);
        setKembalian(kembalian);
        setStatus(status);
        setDetailItems(detailItems);
    }

    public String getNoNota() {
        return noNota;
    }

    public void setNoNota(String noNota) {
        this.noNota = noNota != null ? noNota.trim() : "";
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
        this.namaKasir = namaKasir != null ? namaKasir.trim() : "";
    }

    public String getUsernameKasir() {
        return usernameKasir;
    }

    public void setUsernameKasir(String usernameKasir) {
        this.usernameKasir = usernameKasir != null ? usernameKasir.trim() : "";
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
        this.metodePembayaran = (metodePembayaran != null && !metodePembayaran.trim().isEmpty())
                ? metodePembayaran.trim()
                : "Tunai";
    }

    public long getSubtotal() {
        return subtotal;
    }

    public void setSubtotal(long subtotal) {
        this.subtotal = Math.max(0L, subtotal);
    }

    public long getPajakPb1() {
        return pajakPb1;
    }

    public void setPajakPb1(long pajakPb1) {
        this.pajakPb1 = Math.max(0L, pajakPb1);
    }

    public long getTotalBayar() {
        return totalBayar;
    }

    public void setTotalBayar(long totalBayar) {
        this.totalBayar = Math.max(0L, totalBayar);
    }

    public long getUangDiterima() {
        return uangDiterima;
    }

    public void setUangDiterima(long uangDiterima) {
        this.uangDiterima = Math.max(0L, uangDiterima);
    }

    public long getKembalian() {
        return kembalian;
    }

    public void setKembalian(long kembalian) {
        this.kembalian = Math.max(0L, kembalian);
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = (status != null && !status.trim().isEmpty()) ? status.trim() : "Menunggu";
    }

    public List<DetailTransaksi> getDetailItems() {
        return detailItems != null ? Collections.unmodifiableList(detailItems) : Collections.emptyList();
    }

    public void setDetailItems(List<DetailTransaksi> detailItems) {
        this.detailItems = detailItems != null ? new ArrayList<>(detailItems) : new ArrayList<>();
    }

    @Override
    public String getEntityIdentifier() {
        return noNota != null ? noNota : "";
    }

    @Override
    public String getRingkasanInfo() {
        String safeNota = (noNota != null && !noNota.isBlank()) ? noNota : "-";
        String safeMetode = (metodePembayaran != null && !metodePembayaran.isBlank()) ? metodePembayaran : "-";
        return safeNota + " [" + getNamaPelanggan() + "] - " + safeMetode + " (Rp " + totalBayar + ")";
    }

    @Override
    public boolean isValid() {
        return noNota != null && !noNota.isBlank()
                && totalBayar >= 0L
                && detailItems != null && !detailItems.isEmpty();
    }
}
