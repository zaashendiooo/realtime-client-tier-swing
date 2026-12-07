package api.kasir;

import com.google.gson.reflect.TypeToken;
import common.api.ApiClient;
import common.config.AppConfig;
import java.lang.reflect.Type;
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

    public List<Transaksi> fetchAllTransaksi() throws Exception {
        if (!AppConfig.USE_MOCK_DATA) {
            String json = ApiClient.get("/transaksi");
            Type listType = new TypeToken<List<Transaksi>>() { }.getType();
            List<Transaksi> remote = ApiClient.getGson().fromJson(json, listType);
            if (remote != null) {
                return remote;
            }
        }

        synchronized (MOCK_TRANSAKSI) {
            return new ArrayList<>(MOCK_TRANSAKSI);
        }
    }

    public Transaksi saveTransaksi(Transaksi transaksi) throws Exception {
        if (!AppConfig.USE_MOCK_DATA) {
            String json = ApiClient.post("/transaksi", transaksi);
            Transaksi saved = ApiClient.getGson().fromJson(json, Transaksi.class);
            if (saved != null) {
                return saved;
            }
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
