package model.manager;

import com.google.gson.annotations.SerializedName;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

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
    @SerializedName(value = "dailySales", alternate = {"weeklySales", "sales7Days", "daily_sales", "penjualanHarian", "last7DaysSales"})
    private List<DailyStat> dailySales = new ArrayList<>();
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

    public List<DailyStat> getDailySales() {
        return dailySales != null ? dailySales : new ArrayList<>();
    }

    public void setDailySales(List<DailyStat> dailySales) {
        this.dailySales = dailySales != null ? new ArrayList<>(dailySales) : new ArrayList<>();
    }

    /**
     * Mengembalikan daftar statistik penjualan harian 7 hari terakhir.
     * Jika {@code dailySales} kosong namun {@code hourlySales} terisi (kompatibilitas backend),
     * setiap item dikonversi ke {@link DailyStat}.
     */
    public List<DailyStat> getEffectiveDailySales() {
        if (dailySales != null && !dailySales.isEmpty()) {
            return dailySales;
        }
        List<DailyStat> converted = new ArrayList<>();
        if (hourlySales != null) {
            for (HourlyStat hs : hourlySales) {
                if (hs != null) {
                    converted.add(DailyStat.fromHourlyStat(hs));
                }
            }
        }
        return converted;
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
        @SerializedName(value = "tanggal", alternate = {"date", "tanggalTransaksi", "tgl"})
        private String tanggal;
        @SerializedName(value = "labelHari", alternate = {"hari", "namaHari", "dayName", "day"})
        private String labelHari;
        @SerializedName(value = "labelTanggal", alternate = {"tanggalSingkat", "shortDate", "labelTgl"})
        private String labelTanggal;
        private int jumlahTransaksi;
        private long omzet;

        public int getJam() {
            return jam;
        }

        public String getLabelJam() {
            return labelJam;
        }

        public String getTanggal() {
            return tanggal;
        }

        public String getLabelHari() {
            return labelHari;
        }

        public String getLabelTanggal() {
            return labelTanggal;
        }

        public int getJumlahTransaksi() {
            return jumlahTransaksi;
        }

        public long getOmzet() {
            return omzet;
        }
    }

    /**
     * Model statistik penjualan harian untuk grafik batang 7 hari terakhir.
     */
    public static class DailyStat {
        private static final String[] SHORT_DAYS = {"Sen", "Sel", "Rab", "Kam", "Jum", "Sab", "Min"};
        private static final String[] FULL_DAYS = {"Senin", "Selasa", "Rabu", "Kamis", "Jumat", "Sabtu", "Minggu"};
        private static final String[] SHORT_MONTHS = {
            "Jan", "Feb", "Mar", "Apr", "Mei", "Jun", "Jul", "Agu", "Sep", "Okt", "Nov", "Des"
        };
        private static final String[] FULL_MONTHS = {
            "Januari", "Februari", "Maret", "April", "Mei", "Juni",
            "Juli", "Agustus", "September", "Oktober", "November", "Desember"
        };

        @SerializedName(value = "tanggal", alternate = {"date", "tanggalTransaksi", "tgl"})
        private String tanggal;
        @SerializedName(value = "labelHari", alternate = {"hari", "namaHari", "dayName", "day"})
        private String labelHari;
        @SerializedName(value = "labelTanggal", alternate = {"tanggalSingkat", "shortDate", "labelTgl"})
        private String labelTanggal;
        @SerializedName(value = "label", alternate = {"labelJam", "displayLabel", "labelPendek"})
        private String label;
        @SerializedName(value = "jumlahTransaksi", alternate = {"totalTransaksi", "transaksi", "count"})
        private int jumlahTransaksi;
        @SerializedName(value = "omzet", alternate = {"totalOmzet", "totalPenjualan", "total"})
        private long omzet;

        public static DailyStat fromHourlyStat(HourlyStat hs) {
            DailyStat stat = new DailyStat();
            stat.tanggal = hs.getTanggal();
            stat.labelHari = hs.getLabelHari();
            stat.labelTanggal = hs.getLabelTanggal();
            stat.label = hs.getLabelJam();
            stat.jumlahTransaksi = hs.getJumlahTransaksi();
            stat.omzet = hs.getOmzet();
            return stat;
        }

        public String getTanggal() {
            return tanggal;
        }

        public String getLabelHari() {
            return labelHari;
        }

        public String getLabelTanggal() {
            return labelTanggal;
        }

        public String getLabel() {
            return label;
        }

        public int getJumlahTransaksi() {
            return jumlahTransaksi;
        }

        public long getOmzet() {
            return omzet;
        }

        /**
         * Mengembalikan nama hari singkat 3 huruf (mis. "Sen").
         */
        public String getDayShortLabel() {
            if (isNonBlank(labelHari)) {
                String trimmed = labelHari.trim();
                return trimmed.length() > 3 ? trimmed.substring(0, 3) : trimmed;
            }
            if (isNonBlank(label)) {
                String trimmed = label.trim();
                int comma = trimmed.indexOf(',');
                String part = comma > 0 ? trimmed.substring(0, comma).trim() : trimmed;
                if (!part.isEmpty()) {
                    return part.length() > 3 && comma > 0 ? part.substring(0, 3) : part;
                }
            }
            LocalDate parsed = parseIsoDate();
            if (parsed != null) {
                return SHORT_DAYS[parsed.getDayOfWeek().getValue() - 1];
            }
            return "-";
        }

        /**
         * Mengembalikan tanggal singkat (mis. "07 Des").
         */
        public String getDateShortLabel() {
            if (isNonBlank(labelTanggal)) {
                return labelTanggal.trim();
            }
            if (isNonBlank(label)) {
                String trimmed = label.trim();
                int comma = trimmed.indexOf(',');
                if (comma >= 0 && comma + 1 < trimmed.length()) {
                    String afterComma = trimmed.substring(comma + 1).trim();
                    if (!afterComma.isEmpty()) {
                        return afterComma;
                    }
                }
            }
            LocalDate parsed = parseIsoDate();
            if (parsed != null) {
                return String.format(Locale.ROOT, "%02d %s",
                        parsed.getDayOfMonth(), SHORT_MONTHS[parsed.getMonthValue() - 1]);
            }
            return isNonBlank(tanggal) ? tanggal.trim() : "";
        }

        /**
         * Mengembalikan nama hari lengkap dalam Bahasa Indonesia (mis. "Senin").
         */
        public String getFullDayName() {
            LocalDate parsed = parseIsoDate();
            if (parsed != null) {
                return FULL_DAYS[parsed.getDayOfWeek().getValue() - 1];
            }
            String source = isNonBlank(labelHari) ? labelHari.trim() : getDayShortLabel();
            String lower = source.toLowerCase(Locale.ROOT);
            for (int i = 0; i < SHORT_DAYS.length; i++) {
                if (lower.startsWith(SHORT_DAYS[i].toLowerCase(Locale.ROOT))) {
                    return FULL_DAYS[i];
                }
            }
            return source;
        }

        /**
         * Mengembalikan tanggal lengkap Bahasa Indonesia (mis. "07 Desember 2026")
         * apabila {@code tanggal} berformat ISO {@code yyyy-MM-dd}.
         */
        public String getFullDateLabel() {
            LocalDate parsed = parseIsoDate();
            if (parsed != null) {
                return String.format(Locale.ROOT, "%02d %s %04d",
                        parsed.getDayOfMonth(), FULL_MONTHS[parsed.getMonthValue() - 1], parsed.getYear());
            }
            if (isNonBlank(labelTanggal)) {
                return labelTanggal.trim();
            }
            String shortDate = getDateShortLabel();
            return !shortDate.isEmpty() ? shortDate : "-";
        }

        /**
         * Mengembalikan header tanggal lengkap untuk tooltip (mis. "Senin, 07 Desember 2026").
         */
        public String getTooltipDateHeader() {
            LocalDate parsed = parseIsoDate();
            if (parsed != null) {
                return getFullDayName() + ", " + getFullDateLabel();
            }
            String day = getFullDayName();
            String date = getFullDateLabel();
            if (!day.equals("-") && !date.equals("-") && !day.equals(date)) {
                return day + ", " + date;
            }
            return !day.equals("-") ? day : date;
        }

        private LocalDate parseIsoDate() {
            if (!isNonBlank(tanggal)) {
                return null;
            }
            String candidate = tanggal.trim();
            if (candidate.length() >= 10) {
                candidate = candidate.substring(0, 10);
            }
            try {
                return LocalDate.parse(candidate);
            } catch (DateTimeParseException ex) {
                return null;
            }
        }

        private static boolean isNonBlank(String value) {
            return value != null && !value.trim().isEmpty();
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
