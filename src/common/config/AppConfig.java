package common.config;

/**
 * Konfigurasi terpusat aplikasi ComPOS (Composed Point of Sale) — Kopi Kenangan.
 * Menyimpan endpoint 3-Tier (PHP REST API & WebSocket Server) serta flag mode
 * fallback mock data dan preview sidebar seluruh peran.
 */
public final class AppConfig {

    private AppConfig() {
    }

    public static final String APP_NAME = "ComPOS";
    public static final String APP_SUBTITLE = "Kopi Kenangan";
    public static final String OUTLET_INFO = "Kopi Kenangan - Ruko DI Panjaitan Indramayu";
    public static final String OUTLET_ADDRESS = "Jl. DI Panjaitan No. 67, Indramayu";
    public static final String OUTLET_PHONE = "";

    /** Base URL Application-Tier (PHP REST API Service & DAO) */
    public static final String API_BASE_URL = "http://localhost:8000/api";

    /** URL Realtime Server (WebSocket) */
    public static final String WS_SERVER_URL = "ws://localhost:3000";

    /** Sesuai dataset Excel studi kasus, Total Bayar = jumlah subtotal item tanpa tambahan PB1 terpisah */
    public static final double PAJAK_PB1_RATE = 0.0;

    /**
     * Mode fallback data lokal/mock selama backend PHP & WebSocket belum dijalankan.
     */
    public static boolean USE_MOCK_DATA = false;

    /**
     * Jika true, MainFrame menampilkan seluruh 8 menu sidebar (Kasir, Barista, Manager)
     * untuk kebutuhan preview Frame Utama satu kelompok.
     * Jika false, MainFrame memfilter menu sidebar secara ketat sesuai Role user yang login.
     */
    public static boolean SHOW_ALL_SIDEBAR_PREVIEW = false;
}
