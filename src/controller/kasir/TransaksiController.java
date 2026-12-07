package controller.kasir;

import api.kasir.TransaksiApiClient;
import common.config.AppConfig;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import model.kasir.Transaksi;
import worker.kasir.LoadTransaksiWorker;

/**
 * Controller Riwayat Transaksi: memuat riwayat via SwingWorker, memfilter berdasarkan
 * nomor nota, metode pembayaran, rentang tanggal (dd/MM/yyyy), dan pagination.
 */
public class TransaksiController {

    public static final int PAGE_SIZE = 8;
    private static final DateTimeFormatter DATE_FORMATTER = DateTimeFormatter.ofPattern("dd/MM/yyyy");

    private final TransaksiApiClient transaksiApiClient;
    private final List<Transaksi> allTransaksi = new ArrayList<>();
    private final List<Transaksi> filteredTransaksi = new ArrayList<>();

    private String filterNoNota = "";
    private String filterMetode = "Semua";
    private LocalDate filterDariTanggal = null;
    private LocalDate filterSampaiTanggal = null;
    private int currentPage = 1;

    public TransaksiController() {
        this.transaksiApiClient = new TransaksiApiClient();
        if (AppConfig.USE_MOCK_DATA) {
            try {
                loadTransaksiSync();
            } catch (Exception ex) {
                ex.printStackTrace();
            }
        }
    }

    public void loadTransaksi(Runnable onLoaded, Consumer<String> onError) {
        LoadTransaksiWorker worker = new LoadTransaksiWorker(
                transaksiApiClient,
                list -> {
                    allTransaksi.clear();
                    if (list != null) {
                        allTransaksi.addAll(list);
                    }
                    recomputeFiltered();
                    if (onLoaded != null) {
                        onLoaded.run();
                    }
                },
                onError);
        worker.execute();
    }

    public void loadTransaksiSync() throws Exception {
        List<Transaksi> list = transaksiApiClient.fetchAllTransaksi();
        allTransaksi.clear();
        allTransaksi.addAll(list);
        recomputeFiltered();
    }

    /**
     * Menerapkan filter riwayat transaksi. Format tanggal wajib dd/MM/yyyy bila diisi.
     */
    public void applyFilter(
            String noNotaQuery,
            String metode,
            String dariTanggalStr,
            String sampaiTanggalStr) {
        LocalDate dari = parseDateOrNull(dariTanggalStr, "Dari tanggal");
        LocalDate sampai = parseDateOrNull(sampaiTanggalStr, "Sampai tanggal");
        if (dari != null && sampai != null && dari.isAfter(sampai)) {
            throw new IllegalArgumentException("'Dari tanggal' tidak boleh lebih besar dari 'Sampai tanggal'.");
        }

        String cleanedNota = noNotaQuery != null ? noNotaQuery.trim() : "";
        if (cleanedNota.startsWith("#")) {
            cleanedNota = cleanedNota.substring(1).trim();
        }
        this.filterNoNota = cleanedNota.toLowerCase();
        this.filterMetode = metode != null ? metode : "Semua";
        this.filterDariTanggal = dari;
        this.filterSampaiTanggal = sampai;
        this.currentPage = 1;
        recomputeFiltered();
    }

    public void resetFilter() {
        this.filterNoNota = "";
        this.filterMetode = "Semua";
        this.filterDariTanggal = null;
        this.filterSampaiTanggal = null;
        this.currentPage = 1;
        recomputeFiltered();
    }

    private LocalDate parseDateOrNull(String raw, String fieldLabel) {
        if (raw == null || raw.trim().isEmpty()) {
            return null;
        }
        try {
            return LocalDate.parse(raw.trim(), DATE_FORMATTER);
        } catch (DateTimeParseException ex) {
            throw new IllegalArgumentException(fieldLabel + " harus berformat dd/MM/yyyy (contoh: 05/12/2026).");
        }
    }

    private void recomputeFiltered() {
        filteredTransaksi.clear();
        for (Transaksi trx : allTransaksi) {
            boolean matchNota = filterNoNota.isEmpty()
                    || (trx.getNoNota() != null && trx.getNoNota().toLowerCase().contains(filterNoNota));
            boolean matchMetode = "Semua".equalsIgnoreCase(filterMetode)
                    || filterMetode.equalsIgnoreCase(trx.getMetodePembayaran());

            LocalDate trxDate = trx.getWaktu() != null ? trx.getWaktu().toLocalDate() : null;
            boolean matchDari = filterDariTanggal == null
                    || (trxDate != null && !trxDate.isBefore(filterDariTanggal));
            boolean matchSampai = filterSampaiTanggal == null
                    || (trxDate != null && !trxDate.isAfter(filterSampaiTanggal));

            if (matchNota && matchMetode && matchDari && matchSampai) {
                filteredTransaksi.add(trx);
            }
        }
        int totalPages = getTotalPages();
        if (currentPage > totalPages) {
            currentPage = totalPages;
        }
        if (currentPage < 1) {
            currentPage = 1;
        }
    }

    public List<Transaksi> getCurrentPageItems() {
        if (filteredTransaksi.isEmpty()) {
            return new ArrayList<>();
        }
        int fromIdx = (currentPage - 1) * PAGE_SIZE;
        int toIdx = Math.min(fromIdx + PAGE_SIZE, filteredTransaksi.size());
        return new ArrayList<>(filteredTransaksi.subList(fromIdx, toIdx));
    }

    public int getTotalFilteredCount() {
        return filteredTransaksi.size();
    }

    public int getCurrentPage() {
        return currentPage;
    }

    public int getTotalPages() {
        return Math.max(1, (int) Math.ceil((double) filteredTransaksi.size() / PAGE_SIZE));
    }

    public String getPageInfoText() {
        return currentPage + " / " + getTotalPages();
    }

    public boolean canPrevPage() {
        return currentPage > 1;
    }

    public boolean canNextPage() {
        return currentPage < getTotalPages();
    }

    public void prevPage() {
        if (canPrevPage()) {
            currentPage--;
        }
    }

    public void nextPage() {
        if (canNextPage()) {
            currentPage++;
        }
    }
}
