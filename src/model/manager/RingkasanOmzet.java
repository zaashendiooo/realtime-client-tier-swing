package model.manager;

import java.util.ArrayList;
import java.util.List;

public class RingkasanOmzet {

    private long totalOmzetHariIni;
    private int totalTransaksi;
    private String menuTerlaris;
    private int menuTerlarisQty;
    private double pertumbuhanPersen;
    private long rataRataOrder;
    private List<HourlyStat> hourlySales = new ArrayList<>();
    private List<RecentTx> recentTransactions = new ArrayList<>();

    public RingkasanOmzet() {
    }

    public RingkasanOmzet(long totalOmzetHariIni, int totalTransaksi, String menuTerlaris, double pertumbuhanPersen) {
        this.totalOmzetHariIni = totalOmzetHariIni;
        this.totalTransaksi = totalTransaksi;
        this.menuTerlaris = menuTerlaris;
        this.pertumbuhanPersen = pertumbuhanPersen;
    }

    public long getTotalOmzetHariIni() { return totalOmzetHariIni; }
    public void setTotalOmzetHariIni(long totalOmzetHariIni) { this.totalOmzetHariIni = totalOmzetHariIni; }

    public int getTotalTransaksi() { return totalTransaksi; }
    public void setTotalTransaksi(int totalTransaksi) { this.totalTransaksi = totalTransaksi; }

    public String getMenuTerlaris() { return menuTerlaris; }
    public void setMenuTerlaris(String menuTerlaris) { this.menuTerlaris = menuTerlaris; }

    public int getMenuTerlarisQty() { return menuTerlarisQty; }
    public void setMenuTerlarisQty(int menuTerlarisQty) { this.menuTerlarisQty = menuTerlarisQty; }

    public double getPertumbuhanPersen() { return pertumbuhanPersen; }
    public void setPertumbuhanPersen(double pertumbuhanPersen) { this.pertumbuhanPersen = pertumbuhanPersen; }

    public long getRataRataOrder() { return rataRataOrder; }
    public void setRataRataOrder(long rataRataOrder) { this.rataRataOrder = rataRataOrder; }

    public List<HourlyStat> getHourlySales() { return hourlySales; }
    public void setHourlySales(List<HourlyStat> hourlySales) { this.hourlySales = hourlySales; }

    public List<RecentTx> getRecentTransactions() { return recentTransactions; }
    public void setRecentTransactions(List<RecentTx> recentTransactions) { this.recentTransactions = recentTransactions; }

    public static class HourlyStat {
        private int jam;
        private String labelJam;
        private int jumlahTransaksi;
        private long omzet;

        public int getJam() { return jam; }
        public String getLabelJam() { return labelJam; }
        public int getJumlahTransaksi() { return jumlahTransaksi; }
        public long getOmzet() { return omzet; }
    }

    public static class RecentTx {
        private String kodeTransaksi;
        private String namaPelanggan;
        private int totalItem;
        private long totalHarga;
        private String statusPesanan;
        private String tanggalTransaksi;
        private String metodePembayaran;
        private String namaKasir;

        public String getKodeTransaksi() { return kodeTransaksi; }
        public String getNamaPelanggan() { return namaPelanggan; }
        public int getTotalItem() { return totalItem; }
        public long getTotalHarga() { return totalHarga; }
        public String getStatusPesanan() { return statusPesanan; }
        public String getTanggalTransaksi() { return tanggalTransaksi; }
        public String getMetodePembayaran() { return metodePembayaran; }
        public String getNamaKasir() { return namaKasir; }
    }
}