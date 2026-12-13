package model.manager;

import java.util.ArrayList;
import java.util.List;

/**
 * Model ringkasan omzet dan statistik dashboard pada Modul Manager.
 * Mewarisi {@link BaseManagerEntity} dengan validasi nominal non-negatif.
 */
public class RingkasanOmzet extends BaseManagerEntity {

    private long totalOmzetHariIni;
    private int totalTransaksi;
    private String menuTerlaris;
    private int menuTerlarisQty;
    private double pertumbuhanPersen;
    private long rataRataOrder;
    private List<HourlyStat> hourlySales = new ArrayList<>();
    private List<RecentTx> recentTransactions = new ArrayList<>();

    public RingkasanOmzet() {
        super("DASHBOARD_SUMMARY");
    }

    public RingkasanOmzet(long totalOmzetHariIni, int totalTransaksi, String menuTerlaris, double pertumbuhanPersen) {
        super("DASHBOARD_SUMMARY");
        setTotalOmzetHariIni(totalOmzetHariIni);
        setTotalTransaksi(totalTransaksi);
        setMenuTerlaris(menuTerlaris);
        setPertumbuhanPersen(pertumbuhanPersen);
    }

    public long getTotalOmzetHariIni() {
        return totalOmzetHariIni;
    }

    public void setTotalOmzetHariIni(long totalOmzetHariIni) {
        if (totalOmzetHariIni < 0) {
            throw new IllegalArgumentException("Total omzet hari ini tidak boleh negatif.");
        }
        this.totalOmzetHariIni = totalOmzetHariIni;
    }

    public int getTotalTransaksi() {
        return totalTransaksi;
    }

    public void setTotalTransaksi(int totalTransaksi) {
        if (totalTransaksi < 0) {
            throw new IllegalArgumentException("Total transaksi tidak boleh negatif.");
        }
        this.totalTransaksi = totalTransaksi;
    }

    public String getMenuTerlaris() {
        return menuTerlaris;
    }

    public void setMenuTerlaris(String menuTerlaris) {
        this.menuTerlaris = (menuTerlaris == null || menuTerlaris.trim().isEmpty()) ? "-" : menuTerlaris.trim();
    }

    public int getMenuTerlarisQty() {
        return menuTerlarisQty;
    }

    public void setMenuTerlarisQty(int menuTerlarisQty) {
        if (menuTerlarisQty < 0) {
            throw new IllegalArgumentException("Jumlah menu terlaris tidak boleh negatif.");
        }
        this.menuTerlarisQty = menuTerlarisQty;
    }

    public double getPertumbuhanPersen() {
        return pertumbuhanPersen;
    }

    public void setPertumbuhanPersen(double pertumbuhanPersen) {
        this.pertumbuhanPersen = pertumbuhanPersen;
    }

    public long getRataRataOrder() {
        return rataRataOrder;
    }

    public void setRataRataOrder(long rataRataOrder) {
        if (rataRataOrder < 0) {
            throw new IllegalArgumentException("Rata-rata order tidak boleh negatif.");
        }
        this.rataRataOrder = rataRataOrder;
    }

    public List<HourlyStat> getHourlySales() {
        return hourlySales != null ? hourlySales : new ArrayList<>();
    }

    public void setHourlySales(List<HourlyStat> hourlySales) {
        this.hourlySales = hourlySales != null ? new ArrayList<>(hourlySales) : new ArrayList<>();
    }

    public List<RecentTx> getRecentTransactions() {
        return recentTransactions != null ? recentTransactions : new ArrayList<>();
    }

    public void setRecentTransactions(List<RecentTx> recentTransactions) {
        this.recentTransactions = recentTransactions != null ? new ArrayList<>(recentTransactions) : new ArrayList<>();
    }

    @Override
    public String getRingkasanInfo() {
        String topMenu = menuTerlaris != null ? menuTerlaris : "-";
        return "Omzet: Rp " + totalOmzetHariIni + " | Transaksi: " + totalTransaksi + " | Terlaris: " + topMenu;
    }

    @Override
    public boolean isValid() {
        return totalOmzetHariIni >= 0
                && totalTransaksi >= 0
                && menuTerlarisQty >= 0
                && rataRataOrder >= 0;
    }

    public static class HourlyStat {
        private int jam;
        private String labelJam;
        private int jumlahTransaksi;
        private long omzet;

        public int getJam() {
            return jam;
        }

        public String getLabelJam() {
            return labelJam;
        }

        public int getJumlahTransaksi() {
            return jumlahTransaksi;
        }

        public long getOmzet() {
            return omzet;
        }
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

        public String getKodeTransaksi() {
            return kodeTransaksi;
        }

        public String getNamaPelanggan() {
            return namaPelanggan;
        }

        public int getTotalItem() {
            return totalItem;
        }

        public long getTotalHarga() {
            return totalHarga;
        }

        public String getStatusPesanan() {
            return statusPesanan;
        }

        public String getTanggalTransaksi() {
            return tanggalTransaksi;
        }

        public String getMetodePembayaran() {
            return metodePembayaran;
        }

        public String getNamaKasir() {
            return namaKasir;
        }
    }
}
