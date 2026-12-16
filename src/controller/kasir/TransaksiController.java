package controller.kasir;

import api.kasir.IKasirTransaksiApi;
import api.kasir.TransaksiApiClient;
import common.config.AppConfig;
import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;
import java.util.function.Consumer;
import model.kasir.Transaksi;
import model.kasir.TransaksiPageResponse;
import worker.kasir.LoadTransaksiWorker;

public class TransaksiController {
    private static final int DEFAULT_PAGE_SIZE = 15;
    private static final DateTimeFormatter DATE_FORMATTER = DateTimeFormatter.ofPattern("dd/MM/yyyy");
    private static final DecimalFormatSymbols ID_SYMBOLS;

    static {
        ID_SYMBOLS = new DecimalFormatSymbols();
        ID_SYMBOLS.setGroupingSeparator('.');
        ID_SYMBOLS.setDecimalSeparator(',');
    }

    private final IKasirTransaksiApi transaksiApiClient;
    private final List<Transaksi> currentPageItems = new ArrayList<>();

    private String filterNoNota = "";
    private String filterMetode = "Semua";
    private LocalDate filterDariTanggal = null;
    private LocalDate filterSampaiTanggal = null;

    private int currentPage = 1;
    private int totalPages = 1;
    private long totalFilteredCount = 0L;
    private LoadTransaksiWorker activeWorker;
    private long requestSequence = 0L;

    public TransaksiController() {
        this(new TransaksiApiClient());
    }

    public TransaksiController(IKasirTransaksiApi transaksiApiClient) {
        this.transaksiApiClient = Objects.requireNonNull(transaksiApiClient, "transaksiApiClient tidak boleh null");
        if (AppConfig.USE_MOCK_DATA) {
            try {
                loadTransaksiSync();
            } catch (Exception ex) {
                ex.printStackTrace();
            }
        }
    }

    public int getPageSize() {
        return DEFAULT_PAGE_SIZE;
    }

    public void loadTransaksi(Runnable onLoaded) {
        loadTransaksi(onLoaded, null);
    }

    public void loadTransaksi(Runnable onLoaded, Consumer<String> onError) {
        if (activeWorker != null && !activeWorker.isDone()) {
            activeWorker.cancel(true);
        }

        final long seq = ++requestSequence;
        LoadTransaksiWorker worker = new LoadTransaksiWorker(
                transaksiApiClient,
                currentPage,
                DEFAULT_PAGE_SIZE,
                filterNoNota,
                filterMetode,
                filterDariTanggal,
                filterSampaiTanggal,
                pageResponse -> {
                    if (seq != requestSequence) {
                        return;
                    }
                    applyPageResponse(pageResponse);
                    if (onLoaded != null) {
                        onLoaded.run();
                    }
                },
                err -> {
                    if (seq != requestSequence) {
                        return;
                    }
                    if (onError != null) {
                        onError.accept(err);
                    }
                });
        this.activeWorker = worker;
        worker.execute();
    }

    public void loadTransaksiSync() throws Exception {
        TransaksiPageResponse pageResponse = transaksiApiClient.fetchTransaksiPage(
                currentPage,
                DEFAULT_PAGE_SIZE,
                filterNoNota,
                filterMetode,
                filterDariTanggal,
                filterSampaiTanggal);
        applyPageResponse(pageResponse);
    }

    private void applyPageResponse(TransaksiPageResponse pageResponse) {
        currentPageItems.clear();
        if (pageResponse == null) {
            this.totalFilteredCount = 0L;
            this.totalPages = 1;
            this.currentPage = 1;
            return;
        }
        if (pageResponse.getItems() != null) {
            currentPageItems.addAll(pageResponse.getItems());
        }
        this.totalFilteredCount = Math.max(0L, pageResponse.getTotalItems());
        this.totalPages = Math.max(1, pageResponse.getTotalPages());
        this.currentPage = Math.max(1, Math.min(pageResponse.getCurrentPage(), this.totalPages));
    }

    public void applyFilter(
            String noNotaQuery,
            String metode,
            String dariTanggalStr,
            String sampaiTanggalStr) {
        LocalDate dari = parseDateOrNull(dariTanggalStr, "Dari tanggal");
        LocalDate sampai = parseDateOrNull(sampaiTanggalStr, "Sampai tanggal");
        applyFilter(noNotaQuery, metode, dari, sampai);
    }

    public void applyFilter(
            String keywordQuery,
            String metode,
            LocalDate dari,
            LocalDate sampai) {
        if (dari != null && sampai != null && dari.isAfter(sampai)) {
            throw new IllegalArgumentException("'Dari tanggal' tidak boleh lebih besar dari 'Sampai tanggal'.");
        }

        String cleanedQuery = keywordQuery != null ? keywordQuery.trim() : "";
        if (cleanedQuery.startsWith("#")) {
            cleanedQuery = cleanedQuery.substring(1).trim();
        }
        this.filterNoNota = cleanedQuery;
        this.filterMetode = metode != null ? metode : "Semua";
        this.filterDariTanggal = dari;
        this.filterSampaiTanggal = sampai;
        this.currentPage = 1;

        if (AppConfig.USE_MOCK_DATA) {
            try {
                loadTransaksiSync();
            } catch (Exception ex) {
                ex.printStackTrace();
            }
        }
    }

    public void resetFilter() {
        this.filterNoNota = "";
        this.filterMetode = "Semua";
        this.filterDariTanggal = null;
        this.filterSampaiTanggal = null;
        this.currentPage = 1;

        if (AppConfig.USE_MOCK_DATA) {
            try {
                loadTransaksiSync();
            } catch (Exception ex) {
                ex.printStackTrace();
            }
        }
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

    public List<Transaksi> getCurrentPageItems() {
        return Collections.unmodifiableList(new ArrayList<>(currentPageItems));
    }

    public long getTotalFilteredCount() {
        return totalFilteredCount;
    }

    public String getFormattedTotalCountText() {
        return formatRibuan(totalFilteredCount) + " transaksi";
    }

    public int getCurrentPage() {
        return currentPage;
    }

    public int getTotalPages() {
        return Math.max(1, totalPages);
    }

    public String getPageInfoText() {
        return formatRibuan(currentPage) + " / " + formatRibuan(getTotalPages());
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
            if (AppConfig.USE_MOCK_DATA) {
                try {
                    loadTransaksiSync();
                } catch (Exception ex) {
                    ex.printStackTrace();
                }
            }
        }
    }

    public void nextPage() {
        if (canNextPage()) {
            currentPage++;
            if (AppConfig.USE_MOCK_DATA) {
                try {
                    loadTransaksiSync();
                } catch (Exception ex) {
                    ex.printStackTrace();
                }
            }
        }
    }

    private static String formatRibuan(long value) {
        DecimalFormat formatter = new DecimalFormat("#,###", ID_SYMBOLS);
        return formatter.format(value);
    }
}
