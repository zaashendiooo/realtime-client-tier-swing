package model.manager;

/**
 * Skeleton model ringkasan omzet & metrik dashboard untuk rekan tim Modul Manager.
 */
public class RingkasanOmzet {

    private long totalOmzetHariIni;
    private int totalTransaksi;
    private String menuTerlaris;
    private double pertumbuhanPersen;

    public RingkasanOmzet() {
    }

    public RingkasanOmzet(long totalOmzetHariIni, int totalTransaksi, String menuTerlaris, double pertumbuhanPersen) {
        this.totalOmzetHariIni = totalOmzetHariIni;
        this.totalTransaksi = totalTransaksi;
        this.menuTerlaris = menuTerlaris;
        this.pertumbuhanPersen = pertumbuhanPersen;
    }

    public long getTotalOmzetHariIni() {
        return totalOmzetHariIni;
    }

    public void setTotalOmzetHariIni(long totalOmzetHariIni) {
        this.totalOmzetHariIni = totalOmzetHariIni;
    }

    public int getTotalTransaksi() {
        return totalTransaksi;
    }

    public void setTotalTransaksi(int totalTransaksi) {
        this.totalTransaksi = totalTransaksi;
    }

    public String getMenuTerlaris() {
        return menuTerlaris;
    }

    public void setMenuTerlaris(String menuTerlaris) {
        this.menuTerlaris = menuTerlaris;
    }

    public double getPertumbuhanPersen() {
        return pertumbuhanPersen;
    }

    public void setPertumbuhanPersen(double pertumbuhanPersen) {
        this.pertumbuhanPersen = pertumbuhanPersen;
    }
}
