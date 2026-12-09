package api.kasir;

import com.google.gson.reflect.TypeToken;
import common.api.ApiClient;
import common.api.ApiResponse;
import common.config.AppConfig;
import java.lang.reflect.Type;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import model.kasir.DetailTransaksi;
import model.kasir.MetodePembayaran;
import model.kasir.Transaksi;
import model.kasir.TransaksiPageResponse;

/**
 * Klien REST API untuk penyimpanan & riwayat transaksi (/transaksi)
 * dengan repositori in-memory mock berisi 3 transaksi awal eksak sesuai Excel studi kasus.
 */
public class TransaksiApiClient {

    private static final DateTimeFormatter NOTA_DATE_FORMAT = DateTimeFormatter.ofPattern("yyyyMMdd");
    private static final List<MetodePembayaran> MOCK_METODE = Arrays.asList(
            new MetodePembayaran(1, "Tunai", "Pembayaran uang tunai dengan hitung kembalian"),
            new MetodePembayaran(2, "QRIS", "Pencatatan transaksi non-tunai nominal pas (tanpa generate QR)"));

    private static final List<Transaksi> MOCK_TRANSAKSI = new ArrayList<>();
    private static int notaSequence = 3;

    static {
        // Urutan terbaru di atas (003 -> 002 -> 001) sesuai data tabel transactions & transaction_details Excel
        MOCK_TRANSAKSI.add(new Transaksi(
                "TRX-20261205-003",
                LocalDateTime.of(2026, 12, 5, 10, 5, 45),
                "Neza Shendio Nugraha",
                "Tunai",
                30000,
                0,
                30000,
                50000,
                20000,
                "Diproses",
                Collections.singletonList(
                        new DetailTransaksi("KK-CF-004", "Dua Shot Iced Shaken", "Large", "Ice", "", 30000, 1, 30000))));

        MOCK_TRANSAKSI.add(new Transaksi(
                "TRX-20261205-002",
                LocalDateTime.of(2026, 12, 5, 9, 42, 10),
                "Neza Shendio Nugraha",
                "QRIS",
                56000,
                0,
                56000,
                56000,
                0,
                "Siap Diambil",
                Arrays.asList(
                        new DetailTransaksi("KK-CF-003", "Caramel Macchiato", "Large", "Ice", "", 38000, 1, 38000),
                        new DetailTransaksi("KK-NC-001", "Thai Tea", "Regular", "Hot", "", 18000, 1, 18000))));

        MOCK_TRANSAKSI.add(new Transaksi(
                "TRX-20261205-001",
                LocalDateTime.of(2026, 12, 5, 9, 15, 20),
                "Neza Shendio Nugraha",
                "Tunai",
                45000,
                0,
                45000,
                50000,
                5000,
                "Selesai",
                Arrays.asList(
                        new DetailTransaksi("KK-CF-001", "Kopi Kenangan Mantan", "Regular", "Ice", "", 18000, 2, 36000),
                        new DetailTransaksi("KK-FD-001", "Roti Cokelat Klasik", "Standard", "-", "", 9000, 1, 9000))));
    }

    public List<MetodePembayaran> fetchMetodePembayaran() {
        return new ArrayList<>(MOCK_METODE);
    }

    public TransaksiPageResponse fetchTransaksiPage(
            int page,
            int limit,
            String noNota,
            String metode,
            LocalDate dari,
            LocalDate sampai) throws Exception {
        int safePage = Math.max(1, page);
        int safeLimit = Math.max(1, limit);

        if (!AppConfig.USE_MOCK_DATA) {
            StringBuilder qs = new StringBuilder();
            qs.append("page=").append(safePage);
            qs.append("&limit=").append(safeLimit);

            if (noNota != null && !noNota.trim().isEmpty()) {
                String encodedKeyword = URLEncoder.encode(noNota.trim(), StandardCharsets.UTF_8);
                qs.append("&no_nota=").append(encodedKeyword);
                qs.append("&q=").append(encodedKeyword);
            }
            if (metode != null && !metode.trim().isEmpty() && !"Semua".equalsIgnoreCase(metode.trim())) {
                qs.append("&metode=").append(URLEncoder.encode(metode.trim(), StandardCharsets.UTF_8));
            }
            if (dari != null) {
                qs.append("&dari=").append(URLEncoder.encode(dari.toString(), StandardCharsets.UTF_8));
            }
            if (sampai != null) {
                qs.append("&sampai=").append(URLEncoder.encode(sampai.toString(), StandardCharsets.UTF_8));
            }

            String json = ApiClient.get("/transaksi?" + qs);
            Type responseType = new TypeToken<ApiResponse<TransaksiPageResponse>>() { }.getType();
            ApiResponse<TransaksiPageResponse> apiResp = ApiClient.getGson().fromJson(json, responseType);
            if (apiResp != null && apiResp.getData() != null) {
                return apiResp.getData();
            }
            throw new IllegalStateException("Respons riwayat transaksi dari server tidak valid.");
        }

        String notaQuery = noNota != null ? noNota.trim().toLowerCase() : "";
        String metodeQuery = metode != null ? metode.trim() : "Semua";

        synchronized (MOCK_TRANSAKSI) {
            List<Transaksi> filtered = new ArrayList<>();
            for (Transaksi trx : MOCK_TRANSAKSI) {
                boolean matchNotaOrCustomer = notaQuery.isEmpty()
                        || (trx.getNoNota() != null && trx.getNoNota().toLowerCase().contains(notaQuery))
                        || (trx.getNamaPelanggan() != null && trx.getNamaPelanggan().toLowerCase().contains(notaQuery));
                boolean matchMetode = "Semua".equalsIgnoreCase(metodeQuery)
                        || metodeQuery.isEmpty()
                        || metodeQuery.equalsIgnoreCase(trx.getMetodePembayaran());

                LocalDate trxDate = trx.getWaktu() != null ? trx.getWaktu().toLocalDate() : null;
                boolean matchDari = dari == null || (trxDate != null && !trxDate.isBefore(dari));
                boolean matchSampai = sampai == null || (trxDate != null && !trxDate.isAfter(sampai));

                if (matchNotaOrCustomer && matchMetode && matchDari && matchSampai) {
                    filtered.add(trx);
                }
            }

            long totalItems = filtered.size();
            int totalPages = Math.max(1, (int) Math.ceil((double) totalItems / safeLimit));
            int clampedPage = Math.min(safePage, totalPages);
            int fromIdx = (clampedPage - 1) * safeLimit;
            int toIdx = Math.min(fromIdx + safeLimit, filtered.size());
            List<Transaksi> slice = fromIdx < filtered.size()
                    ? new ArrayList<>(filtered.subList(fromIdx, toIdx))
                    : new ArrayList<>();

            return new TransaksiPageResponse(slice, totalItems, clampedPage, totalPages, safeLimit);
        }
    }

    public List<Transaksi> fetchAllTransaksi() throws Exception {
        if (!AppConfig.USE_MOCK_DATA) {
            TransaksiPageResponse page = fetchTransaksiPage(1, 100, null, null, null, null);
            return page.getItems();
        }

        synchronized (MOCK_TRANSAKSI) {
            return new ArrayList<>(MOCK_TRANSAKSI);
        }
    }

    public Transaksi saveTransaksi(Transaksi transaksi) throws Exception {
        if (!AppConfig.USE_MOCK_DATA) {
            String json = ApiClient.post("/transaksi", transaksi);
            Type responseType = new TypeToken<ApiResponse<Transaksi>>() { }.getType();
            ApiResponse<Transaksi> apiResp = ApiClient.getGson().fromJson(json, responseType);
            Transaksi saved = apiResp != null ? apiResp.getData() : null;
            if (apiResp != null && apiResp.isSuccess() && saved != null) {
                return saved;
            }
            String msg = (apiResp != null && apiResp.getMessage() != null && !apiResp.getMessage().isBlank())
                    ? apiResp.getMessage()
                    : "Gagal menyimpan transaksi ke server.";
            throw new IllegalStateException(msg);
        }

        Thread.sleep(100);
        synchronized (MOCK_TRANSAKSI) {
            if (transaksi.getNoNota() == null || transaksi.getNoNota().isBlank()) {
                transaksi.setNoNota(generateNextNoNota());
            }
            MOCK_TRANSAKSI.add(0, transaksi);
            return transaksi;
        }
    }

    public static synchronized String peekNextNoNota() {
        String datePart = LocalDate.now().format(NOTA_DATE_FORMAT);
        return String.format("TRX-%s-%03d", datePart, notaSequence + 1);
    }

    public static synchronized String generateNextNoNota() {
        notaSequence++;
        String datePart = LocalDate.now().format(NOTA_DATE_FORMAT);
        return String.format("TRX-%s-%03d", datePart, notaSequence);
    }
}
