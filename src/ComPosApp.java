import api.auth.AuthApiClient;
import api.kasir.MenuApiClient;
import api.kasir.TransaksiApiClient;
import common.api.ApiClient;
import common.api.RealtimeEvent;
import common.api.WebSocketClientHandler;
import common.config.AppConfig;
import common.layout.ResponsiveBreakpoints;
import common.session.UserSession;
import common.theme.MenuImageLoader;
import common.theme.ThemeConfig;
import controller.kasir.KasirController;
import controller.kasir.TransaksiController;
import java.awt.Component;
import java.awt.GraphicsEnvironment;
import java.awt.Point;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.Consumer;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.SwingUtilities;
import model.auth.Role;
import model.auth.User;
import model.kasir.CartItem;
import model.kasir.DetailTransaksi;
import model.kasir.MenuItem;
import model.kasir.Transaksi;
import model.kasir.TransaksiPageResponse;
import view.MainFrame;
import view.auth.LoginFrame;
import view.kasir.KeranjangPanel;
import view.kasir.KustomisasiMenuDialog;
import view.kasir.MenuCardPanel;
import view.kasir.RiwayatTransaksiPanel;
import view.kasir.StrukDialog;
import view.kasir.TerminalKasirPanel;

/**
 * Entry point utama Client-Tier Desktop ComPOS (Composed Point of Sale) — Kopi Kenangan.
 *
 * <p>Secara default membuka {@link LoginFrame}. Argumen opsional:
 * - {@code --login}      : Membuka LoginFrame terlebih dahulu (perilaku default).
 * - {@code --direct}     : Membuka MainFrame langsung untuk pintasan pengujian.
 * - {@code --smoke-test} : Menjalankan verifikasi end-to-end (live PHP+MySQL atau mock) & anti-clipping UI.
 * - {@code --ws-test}    : Menjalankan verifikasi E2E Realtime WebSocket 3-Tier.
 */
public final class ComPosApp {

    private ComPosApp() {
    }

    public static void main(String[] args) throws Exception {
        ThemeConfig.setupLookAndFeel();

        boolean startDirect = false;
        boolean smokeTest = false;
        boolean wsTest = false;
        if (args != null) {
            for (String arg : args) {
                if ("--direct".equalsIgnoreCase(arg)) {
                    startDirect = true;
                } else if ("--smoke-test".equalsIgnoreCase(arg)) {
                    smokeTest = true;
                } else if ("--ws-test".equalsIgnoreCase(arg)) {
                    wsTest = true;
                }
            }
        }

        if (wsTest) {
            runLiveWebSocketE2ETest();
            return;
        }
        if (smokeTest) {
            runSmokeTest();
            return;
        }

        final boolean openDirect = startDirect;
        SwingUtilities.invokeLater(() -> {
            if (openDirect) {
                UserSession.getCurrentUser();
                new MainFrame().setVisible(true);
            } else {
                new LoginFrame().setVisible(true);
            }
        });
    }

    private static void runSmokeTest() throws Exception {
        try {
            if (!"Neza Shendio Nugraha".equals(UserSession.getCurrentUser().getNama())
                    || !"NS".equals(UserSession.getCurrentUser().getInitials())
                    || UserSession.getCurrentUser().getRole() != Role.KASIR) {
                throw new AssertionError("Default user session mismatch");
            }

            // Verifikasi stabilitas pengurutan menu Habis ke paling bawah katalog Kasir
            KasirController sortCheck = new KasirController();
            sortCheck.loadMenusSync();
            List<MenuItem> initial = sortCheck.getFilteredMenus();
            if (initial.size() >= 3) {
                MenuItem secondItem = initial.get(1);
                String depletedId = secondItem.getId();
                sortCheck.applyRealtimeMenuStockUpdate(depletedId, 0, Boolean.TRUE);
                List<MenuItem> sorted = sortCheck.getFilteredMenus();
                if (!depletedId.equals(sorted.get(sorted.size() - 1).getId())) {
                    throw new AssertionError("Expected depleted menu " + depletedId + " sorted to bottom");
                }
                if (sortCheck.getRemainingAvailableStock(sorted.get(0)) <= 0) {
                    throw new AssertionError("Expected available menu to stay at top");
                }
            }

            if (!AppConfig.USE_MOCK_DATA) {
                runLive3TierSmokeTest();
            } else {
                runMockSmokeTest();
            }
        } finally {
            WebSocketClientHandler.getInstance().shutdown();
        }
    }

    private static void runLiveWebSocketE2ETest() throws Exception {
        if (!ApiClient.isServerReachable()) {
            throw new AssertionError("PHP server is not reachable at " + AppConfig.API_BASE_URL);
        }

        WebSocketClientHandler wsHandler = WebSocketClientHandler.getInstance();
        CountDownLatch connectedLatch = new CountDownLatch(1);
        CountDownLatch createdLatch = new CountDownLatch(1);
        CountDownLatch deletedLatch = new CountDownLatch(1);
        AtomicReference<RealtimeEvent> createdEventRef = new AtomicReference<>();
        AtomicReference<RealtimeEvent> deletedEventRef = new AtomicReference<>();
        AtomicReference<String> expectedNotaRef = new AtomicReference<>();

        Consumer<Boolean> statusListener = isConnected -> {
            if (Boolean.TRUE.equals(isConnected)) {
                connectedLatch.countDown();
            }
        };
        Consumer<RealtimeEvent> eventListener = ev -> {
            if (ev == null) {
                return;
            }
            String targetNota = expectedNotaRef.get();
            if ("TRANSAKSI_BARU".equals(ev.getEvent())) {
                Transaksi payload = ev.getDataAs(Transaksi.class);
                if (payload != null && targetNota != null && targetNota.equals(payload.getNoNota())) {
                    createdEventRef.set(ev);
                    createdLatch.countDown();
                }
            } else if ("TRANSAKSI_DIHAPUS".equals(ev.getEvent())) {
                Transaksi payload = ev.getDataAs(Transaksi.class);
                if (payload != null && targetNota != null && targetNota.equals(payload.getNoNota())) {
                    deletedEventRef.set(ev);
                    deletedLatch.countDown();
                }
            }
        };

        wsHandler.addStatusListener(statusListener);
        wsHandler.addEventListener(eventListener);

        try {
            wsHandler.connectAsync();
            if (!wsHandler.isConnected() && !connectedLatch.await(3, TimeUnit.SECONDS)) {
                throw new AssertionError("WebSocket client failed to connect to " + AppConfig.WS_SERVER_URL);
            }

            MenuApiClient menuApi = new MenuApiClient();
            List<MenuItem> menus = menuApi.fetchAllMenu();
            MenuItem americano = menus.stream()
                    .filter(m -> "KK-CF-002".equals(m.getKodeMenu()))
                    .findFirst()
                    .orElseThrow(() -> new AssertionError("Menu KK-CF-002 missing"));

            String nota = "TRX-WSE2E-" + (System.currentTimeMillis() % 1000000L);
            expectedNotaRef.set(nota);

            DetailTransaksi detail = new DetailTransaksi(
                    americano.getKodeMenu(),
                    americano.getNamaMenu(),
                    "Regular",
                    "Ice",
                    "WS E2E Test",
                    americano.getHargaRegular(),
                    1,
                    americano.getHargaRegular());
            Transaksi trx = new Transaksi(
                    nota,
                    LocalDateTime.now(),
                    "Neza Shendio Nugraha",
                    "Tunai",
                    americano.getHargaRegular(),
                    0L,
                    americano.getHargaRegular(),
                    20000L,
                    20000L - americano.getHargaRegular(),
                    "Menunggu",
                    Collections.singletonList(detail));
            trx.setUsernameKasir("kasir");

            TransaksiApiClient trxApi = new TransaksiApiClient();
            Transaksi saved = null;
            try {
                saved = trxApi.saveTransaksi(trx);
                if (!createdLatch.await(3, TimeUnit.SECONDS)) {
                    throw new AssertionError("Did not receive TRANSAKSI_BARU over WebSocket for " + nota);
                }
            } finally {
                if (saved != null) {
                    ApiClient.delete("/transaksi/" + saved.getNoNota());
                }
            }

            if (!deletedLatch.await(3, TimeUnit.SECONDS)) {
                throw new AssertionError("Did not receive TRANSAKSI_DIHAPUS over WebSocket for " + nota);
            }

            RealtimeEvent createdEv = createdEventRef.get();
            RealtimeEvent deletedEv = deletedEventRef.get();
            if (createdEv == null || createdEv.getTimestamp().isBlank()) {
                throw new AssertionError("TRANSAKSI_BARU event missing timestamp");
            }
            if (deletedEv == null || deletedEv.getTimestamp().isBlank()) {
                throw new AssertionError("TRANSAKSI_DIHAPUS event missing timestamp");
            }

            System.out.println("WS_E2E_TEST_OK: wsUrl=" + AppConfig.WS_SERVER_URL
                    + ", nota=" + nota
                    + ", createdTs=" + createdEv.getTimestamp()
                    + ", deletedTs=" + deletedEv.getTimestamp());
        } finally {
            wsHandler.removeStatusListener(statusListener);
            wsHandler.removeEventListener(eventListener);
            wsHandler.shutdown();
        }
    }

    private static void runLive3TierSmokeTest() throws Exception {
        if (!ApiClient.isServerReachable()) {
            throw new AssertionError("PHP server is not reachable at " + AppConfig.API_BASE_URL);
        }

        User loggedIn = new AuthApiClient().authenticate("kasir", "kasir123");
        if (!"Neza Shendio Nugraha".equals(loggedIn.getNama()) || loggedIn.getRole() != Role.KASIR) {
            throw new AssertionError("Live auth mismatch: " + loggedIn.getNama());
        }

        MenuApiClient menuApi = new MenuApiClient();
        List<MenuItem> menus = menuApi.fetchAllMenu();
        if (menus.size() != 12) {
            throw new AssertionError("Expected 12 live MySQL menus, got " + menus.size());
        }
        for (MenuItem m : menus) {
            if (MenuImageLoader.getMenuImage(m.getKodeMenu()) == null) {
                throw new AssertionError("Missing or unreadable menu photo asset for " + m.getKodeMenu());
            }
        }

        TransaksiPageResponse page = new TransaksiApiClient().fetchTransaksiPage(1, 15, null, null, null, null);
        if (page.getItems().isEmpty() || page.getTotalItems() < 3) {
            throw new AssertionError("Expected >= 3 live transactions, got " + page.getTotalItems());
        }

        // Uji end-to-end input Nama Customer ("Budi Santoso") -> MySQL -> Riwayat -> Struk
        MenuItem sampleAmericano = menus.stream()
                .filter(m -> "KK-CF-002".equals(m.getKodeMenu()))
                .findFirst()
                .orElse(menus.get(0));
        String customerNota = "TRX-CUST-" + (System.currentTimeMillis() % 1000000L);
        Transaksi custTrx = new Transaksi(
                customerNota,
                LocalDateTime.now(),
                "Neza Shendio Nugraha",
                "Tunai",
                sampleAmericano.getHargaRegular(),
                0L,
                sampleAmericano.getHargaRegular(),
                20000L,
                20000L - sampleAmericano.getHargaRegular(),
                "Menunggu",
                Collections.singletonList(new DetailTransaksi(
                        sampleAmericano.getKodeMenu(),
                        sampleAmericano.getNamaMenu(),
                        "Regular",
                        "Ice",
                        "Uji Nama Customer",
                        sampleAmericano.getHargaRegular(),
                        1,
                        sampleAmericano.getHargaRegular())));
        custTrx.setUsernameKasir("kasir");
        custTrx.setNamaPelanggan("Budi Santoso");

        TransaksiApiClient trxApi = new TransaksiApiClient();
        Transaksi savedCustomerTrx = null;
        try {
            savedCustomerTrx = trxApi.saveTransaksi(custTrx);
            if (!"Budi Santoso".equals(savedCustomerTrx.getNamaPelanggan())) {
                throw new AssertionError("Saved namaPelanggan mismatch: " + savedCustomerTrx.getNamaPelanggan());
            }
            final String savedNota = savedCustomerTrx.getNoNota();
            TransaksiPageResponse filteredCustPage = trxApi.fetchTransaksiPage(
                    1, 15, savedNota, "Tunai", LocalDate.now(), LocalDate.now());
            if (filteredCustPage.getItems().isEmpty()
                    || !"Budi Santoso".equals(filteredCustPage.getItems().get(0).getNamaPelanggan())) {
                throw new AssertionError("Fetched customer name mismatch from MySQL");
            }
            TransaksiPageResponse byCustomerNamePage = trxApi.fetchTransaksiPage(
                    1, 15, "Budi Santoso", null, LocalDate.now(), LocalDate.now());
            if (byCustomerNamePage.getItems().stream().noneMatch(t -> savedNota.equals(t.getNoNota()))) {
                throw new AssertionError("Dual search by customer name 'Budi Santoso' failed");
            }
            if (!GraphicsEnvironment.isHeadless()) {
                final Transaksi trxForReceipt = savedCustomerTrx;
                SwingUtilities.invokeAndWait(() -> {
                    StrukDialog custStruk = new StrukDialog(null, trxForReceipt);
                    String receiptText = custStruk.getTxtReceipt().getText();
                    custStruk.dispose();
                    if (!receiptText.contains("Customer   : Budi Santoso")) {
                        throw new AssertionError("Receipt missing Customer Budi Santoso");
                    }
                });
            }
        } finally {
            if (savedCustomerTrx != null) {
                ApiClient.delete("/transaksi/" + savedCustomerTrx.getNoNota());
            }
        }

        final StringBuilder uiSummary = new StringBuilder();
        if (!GraphicsEnvironment.isHeadless()) {
            final AtomicReference<MainFrame> frameRef = new AtomicReference<>();
            SwingUtilities.invokeAndWait(() -> {
                MainFrame mf = new MainFrame();
                mf.setVisible(true);
                if (mf.getWidth() < 1260) {
                    mf.setSize(1280, 720);
                }
                mf.validate();
                frameRef.set(mf);
            });

            // Tunggu LoadMenuWorker selesai memuat 12 menu dari server PHP (maks 5 detik)
            // dan beri waktu hingga 1.5 detik bagi WebSocket handshake bila server port 3000 aktif
            long deadline = System.currentTimeMillis() + 5000L;
            long wsGraceDeadline = System.currentTimeMillis() + 1800L;
            while (System.currentTimeMillis() < deadline) {
                final boolean[] ready = {false};
                SwingUtilities.invokeAndWait(() -> {
                    MainFrame mf = frameRef.get();
                    boolean menusReady = mf.getTerminalKasirPanel().getRenderedCardCount() == 12
                            && mf.getSyncStatusText().contains("3-Tier Live");
                    boolean wsReady = mf.getSyncStatusText().contains("• WS)");
                    if (menusReady && (wsReady || System.currentTimeMillis() >= wsGraceDeadline)) {
                        ready[0] = true;
                    }
                });
                if (ready[0]) {
                    break;
                }
                Thread.sleep(100);
            }

            try {
                verifyUiEndToEnd(frameRef.get(), menus.get(0), page.getItems().get(0), uiSummary);

                SwingUtilities.invokeAndWait(() -> {
                    MainFrame mf = frameRef.get();
                    if (!mf.getSyncStatusText().contains("3-Tier Live")) {
                        throw new AssertionError("Expected 3-Tier Live indicator, got: " + mf.getSyncStatusText());
                    }
                });
            } finally {
                SwingUtilities.invokeAndWait(() -> {
                    MainFrame mf = frameRef.get();
                    if (mf != null) {
                        mf.dispose();
                    }
                });
            }
        } else {
            uiSummary.append(", ui=HEADLESS_SKIPPED");
        }

        System.out.println("SMOKE_TEST_OK (3-TIER LIVE): menus=" + menus.size()
                + ", totalTransactions=" + page.getTotalItems()
                + ", page1Items=" + page.getItems().size()
                + ", auth=" + loggedIn.getNama()
                + ", wsConnected=" + WebSocketClientHandler.getInstance().isConnected()
                + uiSummary);
    }

    private static void runMockSmokeTest() throws Exception {
        MenuApiClient menuApi = new MenuApiClient();
        List<MenuItem> menus = menuApi.fetchAllMenu();
        if (menus.size() != 12) {
            throw new AssertionError("Expected 12 Excel menus, got " + menus.size());
        }

        TransaksiController initialTrxCtrl = new TransaksiController();
        if (initialTrxCtrl.getTotalFilteredCount() != 3) {
            throw new AssertionError("Expected 3 initial Excel transactions, got " + initialTrxCtrl.getTotalFilteredCount());
        }

        KasirController kasir = new KasirController();
        if (kasir.getFilteredMenus().size() != 12) {
            throw new AssertionError("KasirController did not preload 12 menus");
        }

        MenuItem caramel = kasir.getFilteredMenus().stream()
                .filter(m -> "KK-CF-003".equals(m.getKodeMenu()))
                .findFirst()
                .orElseThrow(() -> new AssertionError("Menu KK-CF-003 missing"));
        MenuItem roti = kasir.getFilteredMenus().stream()
                .filter(m -> "KK-FD-001".equals(m.getKodeMenu()))
                .findFirst()
                .orElseThrow(() -> new AssertionError("Menu KK-FD-001 missing"));
        int caramelStock = caramel.getStok();
        int rotiStock = roti.getStok();

        CartItem ci1 = new CartItem(caramel, "Large", "Ice", "", 1);
        CartItem ci2 = new CartItem(roti, "Standard", "-", "", 1);
        if (!kasir.addOrMergeItem(ci1) || !kasir.addOrMergeItem(ci2)) {
            throw new AssertionError("Failed adding items to cart");
        }
        if (kasir.getTotalBayar() != 47000L) {
            throw new AssertionError("Expected Total Bayar 47000, got " + kasir.getTotalBayar());
        }

        Transaksi trxTunai = kasir.checkoutSyncForTest("Tunai", 50000L);
        if (trxTunai.getKembalian() != 3000L || !"Menunggu".equals(trxTunai.getStatus())) {
            throw new AssertionError("Tunai checkout mismatch");
        }
        if (caramel.getStok() != caramelStock - 1 || roti.getStok() != rotiStock - 1) {
            throw new AssertionError("Stock did not deduct properly after Tunai checkout");
        }

        MenuItem americano = kasir.getFilteredMenus().stream()
                .filter(m -> "KK-CF-002".equals(m.getKodeMenu()))
                .findFirst()
                .orElseThrow(() -> new AssertionError("Menu KK-CF-002 missing"));
        kasir.addOrMergeItem(new CartItem(americano, "Large", "Ice", "", 1));
        Transaksi trxQris = kasir.checkoutSyncForTest("QRIS", 18000L);
        if (trxQris.getKembalian() != 0L || trxQris.getUangDiterima() != 18000L) {
            throw new AssertionError("QRIS checkout mismatch");
        }

        TransaksiController trxCtrl = new TransaksiController();
        if (trxCtrl.getTotalFilteredCount() != 5) {
            throw new AssertionError("Expected 5 transactions after 2 checkouts, got " + trxCtrl.getTotalFilteredCount());
        }
        trxCtrl.applyFilter(trxTunai.getNoNota(), "Tunai", "", "");
        if (trxCtrl.getTotalFilteredCount() != 1) {
            throw new AssertionError("Filter by No Nota failed");
        }

        final StringBuilder uiSummary = new StringBuilder();
        if (!GraphicsEnvironment.isHeadless()) {
            final AtomicReference<MainFrame> frameRef = new AtomicReference<>();
            SwingUtilities.invokeAndWait(() -> {
                MainFrame mf = new MainFrame();
                mf.setVisible(true);
                if (mf.getWidth() < 1260) {
                    mf.setSize(1280, 720);
                }
                mf.validate();
                frameRef.set(mf);
            });
            try {
                verifyUiEndToEnd(frameRef.get(), menus.get(0), trxTunai, uiSummary);
            } finally {
                SwingUtilities.invokeAndWait(() -> {
                    MainFrame mf = frameRef.get();
                    if (mf != null) {
                        mf.dispose();
                    }
                });
            }
        } else {
            uiSummary.append(", ui=HEADLESS_SKIPPED");
        }

        System.out.println("SMOKE_TEST_OK (MOCK): menus=" + menus.size()
                + ", tunai=" + trxTunai.getNoNota() + " (" + ThemeConfig.formatRupiah(trxTunai.getTotalBayar()) + ")"
                + ", qris=" + trxQris.getNoNota() + " (" + ThemeConfig.formatRupiah(trxQris.getTotalBayar()) + ")"
                + uiSummary);
    }

    private static void verifyUiEndToEnd(
            MainFrame mf,
            MenuItem sampleMenu,
            Transaksi sampleTrx,
            StringBuilder uiSummary) throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            mf.validate();
            verifyMainFrameGeometry(mf, uiSummary);

            // Verifikasi dialog KustomisasiMenuDialog tanpa badge stok terpotong & tanpa angka stok
            KustomisasiMenuDialog kustomDlg = new KustomisasiMenuDialog(mf, sampleMenu, 49, null);
            kustomDlg.validate();
            if (!"Tersedia".equals(kustomDlg.getStockBadgeText())) {
                kustomDlg.dispose();
                throw new AssertionError("Expected KustomisasiMenuDialog badge 'Tersedia', got: "
                        + kustomDlg.getStockBadgeText());
            }
            int stockRight = kustomDlg.getStockBadge().getX() + kustomDlg.getStockBadge().getWidth();
            if (stockRight > kustomDlg.getHeaderPanel().getWidth()) {
                kustomDlg.dispose();
                throw new AssertionError("Stock badge clipped in KustomisasiMenuDialog: "
                        + stockRight + " > " + kustomDlg.getHeaderPanel().getWidth());
            }
            kustomDlg.dispose();

            // Verifikasi KeranjangPanel memiliki field Nama Customer tinggi 36px
            if (mf.getTerminalKasirPanel().getKeranjangPanel().getTxtNamaPelanggan().getHeight() != 36) {
                throw new AssertionError("Expected Keranjang txtNamaPelanggan height 36, got "
                        + mf.getTerminalKasirPanel().getKeranjangPanel().getTxtNamaPelanggan().getHeight());
            }

            // Verifikasi tabel Riwayat Transaksi memiliki 8 kolom dengan Customer di indeks 2
            RiwayatTransaksiPanel rtpCols = mf.getRiwayatTransaksiPanel();
            if (rtpCols.getTblTransaksi().getColumnCount() != 8
                    || !"Customer".equals(rtpCols.getTblTransaksi().getColumnName(2))
                    || !"Status".equals(rtpCols.getTblTransaksi().getColumnName(5))
                    || !"Total".equals(rtpCols.getTblTransaksi().getColumnName(6))
                    || !"Aksi".equals(rtpCols.getTblTransaksi().getColumnName(7))) {
                throw new AssertionError("RiwayatTransaksi table columns mismatch");
            }

            // Verifikasi StrukDialog 42 karakter, non-focusable, non-editable, padding simetris, baris Customer ada
            StrukDialog strukDlg = new StrukDialog(mf, sampleTrx);
            strukDlg.validate();
            if (strukDlg.getTxtReceipt().isEditable() || strukDlg.getTxtReceipt().isFocusable()) {
                strukDlg.dispose();
                throw new AssertionError("StrukDialog txtReceipt must be non-editable and non-focusable");
            }
            if (!strukDlg.getTxtReceipt().getText().contains("==========================================")) {
                strukDlg.dispose();
                throw new AssertionError("Expected 42-char divider in StrukDialog");
            }
            Point receiptLoc = SwingUtilities.convertPoint(
                    strukDlg.getTxtReceipt().getParent(),
                    strukDlg.getTxtReceipt().getLocation(),
                    strukDlg.getPaperCard());
            int leftMargin = receiptLoc.x;
            int rightMargin = strukDlg.getPaperCard().getWidth()
                    - (receiptLoc.x + strukDlg.getTxtReceipt().getWidth());
            if (Math.abs(leftMargin - rightMargin) > 4 || leftMargin < 16) {
                strukDlg.dispose();
                throw new AssertionError("Asymmetric receipt margins in StrukDialog: left="
                        + leftMargin + ", right=" + rightMargin);
            }
            strukDlg.dispose();

            // Verifikasi LoginFrame bersih tanpa nilai default
            LoginFrame lf = new LoginFrame();
            if (!lf.getUsernameText().isEmpty() || !lf.getPasswordText().isEmpty()) {
                lf.dispose();
                throw new AssertionError("Expected empty username and password on LoginFrame");
            }
            lf.dispose();

            // Verifikasi navigasi ke Transaksi & mulai loading state
            mf.navigateTo(MainFrame.CARD_TRANSAKSI);
            if (!MainFrame.CARD_TRANSAKSI.equals(mf.getActiveCardKey())) {
                throw new AssertionError("Kasir failed navigating to TRANSAKSI");
            }
        });

        // Tunggu RiwayatTransaksiPanel selesai memuat & menampilkan status "● Ready"
        long deadline = System.currentTimeMillis() + 5000L;
        while (System.currentTimeMillis() < deadline) {
            final boolean[] ready = {false};
            SwingUtilities.invokeAndWait(() -> {
                RiwayatTransaksiPanel rtp = mf.getRiwayatTransaksiPanel();
                if (!rtp.isLoadingState() && rtp.getStatusAndTotalText().contains("Ready")) {
                    ready[0] = true;
                }
            });
            if (ready[0]) {
                break;
            }
            Thread.sleep(60);
        }

        SwingUtilities.invokeAndWait(() -> {
            RiwayatTransaksiPanel rtp = mf.getRiwayatTransaksiPanel();
            if (rtp.isLoadingState() || rtp.isProgressBarVisible()
                    || !rtp.getStatusAndTotalText().contains("Ready")
                    || !rtp.getStatusAndTotalText().contains("transaksi")) {
                throw new AssertionError("Expected Ready indicator with count, got: " + rtp.getStatusAndTotalText());
            }

            mf.navigateTo(MainFrame.CARD_TERMINAL_KASIR);
            if (!MainFrame.CARD_TERMINAL_KASIR.equals(mf.getActiveCardKey())) {
                throw new AssertionError("Kasir failed returning to KASIR");
            }

            // Verifikasi UI Responsif 6 threshold: 1440, 1280, 1024, 850, 680, 500
            verifyResponsiveWidthsAcrossKasir(mf);

            // Verifikasi strict RBAC untuk BARISTA & MANAGER
            try {
                UserSession.switchPreviewRole(Role.BARISTA);
                MainFrame mfBarista = new MainFrame();
                mfBarista.setSize(1280, 720);
                mfBarista.validate();
                if (!MainFrame.CARD_ANTREAN_BARISTA.equals(mfBarista.getActiveCardKey())
                        || !Arrays.asList(MainFrame.CARD_ANTREAN_BARISTA, MainFrame.CARD_KETERSEDIAAN_STOK)
                                .equals(mfBarista.getVisibleNavKeys())) {
                    mfBarista.dispose();
                    throw new AssertionError("Barista RBAC mismatch: active=" + mfBarista.getActiveCardKey()
                            + ", nav=" + mfBarista.getVisibleNavKeys());
                }
                mfBarista.dispose();

                UserSession.switchPreviewRole(Role.MANAGER);
                MainFrame mfManager = new MainFrame();
                mfManager.setSize(1280, 720);
                mfManager.validate();
                if (!MainFrame.CARD_DASHBOARD.equals(mfManager.getActiveCardKey())
                        || !Arrays.asList(
                                        MainFrame.CARD_DASHBOARD,
                                        MainFrame.CARD_PRODUK_MENU,
                                        MainFrame.CARD_LAPORAN,
                                        MainFrame.CARD_PENGGUNA)
                                .equals(mfManager.getVisibleNavKeys())) {
                    mfManager.dispose();
                    throw new AssertionError("Manager RBAC mismatch: active=" + mfManager.getActiveCardKey()
                            + ", nav=" + mfManager.getVisibleNavKeys());
                }
                mfManager.dispose();
            } finally {
                UserSession.switchPreviewRole(Role.KASIR);
            }
        });
    }

    private static void verifyMainFrameGeometry(MainFrame mf, StringBuilder uiSummary) {
        if (MainFrame.SHOW_ALL_SIDEBAR_PREVIEW || AppConfig.SHOW_ALL_SIDEBAR_PREVIEW) {
            throw new AssertionError("Expected strict RBAC (SHOW_ALL_SIDEBAR_PREVIEW = false)");
        }
        if (mf.getProfileChip().getHeight() != 38) {
            throw new AssertionError("Expected ProfileChip height 38, got " + mf.getProfileChip().getHeight());
        }
        if (!"NS".equals(mf.getAvatarInitialsText())) {
            throw new AssertionError("Expected avatar NS, got " + mf.getAvatarInitialsText());
        }
        if (!"Neza Shendio Nugraha".equals(mf.getUserNameText())) {
            throw new AssertionError("Expected user name Neza Shendio Nugraha, got " + mf.getUserNameText());
        }
        if (!"KASIR".equals(mf.getRoleBadgeText())) {
            throw new AssertionError("Expected role badge KASIR, got " + mf.getRoleBadgeText());
        }

        // Pastikan Brand Header & Top Header Bar sejajar tepat 56px
        Point brandTopLeft = SwingUtilities.convertPoint(
                mf.getBrandHeader().getParent(), mf.getBrandHeader().getLocation(), mf.getContentPane());
        Point topBarTopLeft = SwingUtilities.convertPoint(
                mf.getTopHeaderBar().getParent(), mf.getTopHeaderBar().getLocation(), mf.getContentPane());
        int brandBottomY = brandTopLeft.y + mf.getBrandHeader().getHeight();
        int topBottomY = topBarTopLeft.y + mf.getTopHeaderBar().getHeight();
        if (mf.getBrandHeader().getHeight() != 56
                || mf.getTopHeaderBar().getHeight() != 56
                || brandBottomY != topBottomY) {
            throw new AssertionError("Header divider misaligned: brandH=" + mf.getBrandHeader().getHeight()
                    + " (bottomY=" + brandBottomY + "), topH=" + mf.getTopHeaderBar().getHeight()
                    + " (bottomY=" + topBottomY + ")");
        }

        // Pastikan tombol footer sidebar tidak terpotong ke kanan
        Point switchLoc = SwingUtilities.convertPoint(
                mf.getBtnSwitchAccount().getParent(),
                mf.getBtnSwitchAccount().getLocation(),
                mf.getSidebarContainer());
        int switchRight = switchLoc.x + mf.getBtnSwitchAccount().getWidth();
        if (switchRight > mf.getSidebarContainer().getWidth() - 6) {
            throw new AssertionError("Sidebar footer button clipped: "
                    + switchRight + " vs " + mf.getSidebarContainer().getWidth());
        }

        // Pastikan sidebar Kasir hanya menampilkan menu Kasir
        if (!Arrays.asList(MainFrame.CARD_TERMINAL_KASIR, MainFrame.CARD_TRANSAKSI)
                .equals(mf.getVisibleNavKeys())) {
            throw new AssertionError("Expected strict KASIR nav items, got " + mf.getVisibleNavKeys());
        }
        mf.navigateTo(MainFrame.CARD_DASHBOARD);
        if (!MainFrame.CARD_TERMINAL_KASIR.equals(mf.getActiveCardKey())) {
            throw new AssertionError("Strict RBAC failed: KASIR navigated to DASHBOARD");
        }

        TerminalKasirPanel tkp = mf.getTerminalKasirPanel();
        JPanel catHeader = tkp.getCatalogHeader();
        JLabel lblCount = tkp.getLblCatalogCount();
        if (lblCount.getX() + lblCount.getWidth() > catHeader.getWidth()
                || lblCount.getWidth() < lblCount.getPreferredSize().width) {
            throw new AssertionError("Catalog count clipped: x=" + lblCount.getX()
                    + ", w=" + lblCount.getWidth()
                    + ", prefW=" + lblCount.getPreferredSize().width
                    + ", headerW=" + catHeader.getWidth());
        }

        Component[] comps = tkp.getCardsGridPanel().getComponents();
        if (comps.length != 12) {
            throw new AssertionError("Expected 12 MenuCardPanel components, got " + comps.length);
        }
        MenuCardPanel c0 = (MenuCardPanel) comps[0];
        MenuCardPanel c1 = (MenuCardPanel) comps[1];
        MenuCardPanel c2 = (MenuCardPanel) comps[2];
        int viewportW = tkp.getCatalogScrollPane().getViewport().getWidth();
        if (c0.getY() != c1.getY() || c1.getY() != c2.getY()) {
            throw new AssertionError("Expected 3 cards on row 1 at width " + mf.getWidth()
                    + ", viewportW=" + viewportW + ", y=(" + c0.getY() + "," + c1.getY() + "," + c2.getY() + ")");
        }
        if (c2.getX() + c2.getWidth() > viewportW) {
            throw new AssertionError("Rightmost card clipped by viewport: " + (c2.getX() + c2.getWidth())
                    + " > " + viewportW);
        }

        boolean seenOutOfStock = false;
        for (int i = 0; i < comps.length; i++) {
            MenuCardPanel card = (MenuCardPanel) comps[i];
            String badgeText = card.getStockBadgeText();
            if (!"Tersedia".equals(badgeText) && !"Habis".equals(badgeText)) {
                throw new AssertionError("Card " + i + " expected 'Tersedia' or 'Habis', got: " + badgeText);
            }
            if ("Habis".equals(badgeText)) {
                seenOutOfStock = true;
            } else if (seenOutOfStock) {
                throw new AssertionError("Card " + i + " is 'Tersedia' after an 'Habis' card");
            }
            int artRight = card.getArtPanel().getX() + card.getArtPanel().getWidth();
            if (artRight > card.getWidth() - 9) {
                throw new AssertionError("Card " + i + " artPanel clipped: " + artRight + " vs " + card.getWidth());
            }
            int catRight = card.getCategoryBadge().getX() + card.getCategoryBadge().getWidth();
            if (catRight > card.getArtPanel().getWidth() - 7) {
                throw new AssertionError("Card " + i + " catBadge clipped: " + catRight + " vs " + card.getArtPanel().getWidth());
            }
            Point btnLoc = SwingUtilities.convertPoint(card.getAddButton().getParent(), card.getAddButton().getLocation(), card);
            int btnRight = btnLoc.x + card.getAddButton().getWidth();
            if (btnRight > card.getWidth() - 9) {
                throw new AssertionError("Card " + i + " addButton clipped: " + btnRight + " vs " + card.getWidth());
            }
        }

        uiSummary.append(", ui=LIVE(chipH=").append(mf.getProfileChip().getHeight())
                .append(", status=").append(mf.getSyncStatusText())
                .append(", viewportW=").append(viewportW)
                .append(", row1Cols=3, cardsVerified=12, photos=12, responsive6=OK, strictRBAC=OK)");
    }

    private static void verifyResponsiveWidthsAcrossKasir(MainFrame mf) {
        int originalW = mf.getWidth();
        int originalH = mf.getHeight();
        int[] widths = {1440, 1280, 1024, 850, 680, 500};

        TerminalKasirPanel tkp = mf.getTerminalKasirPanel();
        KeranjangPanel kp = tkp.getKeranjangPanel();
        RiwayatTransaksiPanel rtp = mf.getRiwayatTransaksiPanel();

        for (int w : widths) {
            mf.setSize(w, 720);
            mf.applyResponsiveBreakpoints(w);
            mf.validate();

            // 1. Cek TopHeaderBar anti-overlap antara breadcrumb dan ProfileChip
            Point chipLoc = SwingUtilities.convertPoint(
                    mf.getProfileChip().getParent(),
                    mf.getProfileChip().getLocation(),
                    mf.getTopHeaderBar());
            int breadRight = mf.getLblBreadcrumb().getX() + mf.getLblBreadcrumb().getWidth();
            if (breadRight > chipLoc.x) {
                throw new AssertionError("Header overlap at width " + w + ": breadcrumbRight="
                        + breadRight + " > chipX=" + chipLoc.x);
            }
            if (mf.getTopHeaderBar().getHeight() != 56) {
                throw new AssertionError("Expected topHeaderBar height 56 at width " + w
                        + ", got " + mf.getTopHeaderBar().getHeight());
            }

            // 2. Cek Sidebar vs CompactTopNavBar
            if (w <= ResponsiveBreakpoints.COMPACT_VIEW_MAX) {
                if (mf.getSidebarContainer().isVisible() || !mf.getCompactTopNavBar().isVisible()) {
                    throw new AssertionError("Expected compact top nav bar at width " + w);
                }
            } else {
                if (!mf.getSidebarContainer().isVisible() || mf.getCompactTopNavBar().isVisible()) {
                    throw new AssertionError("Expected left sidebar at width " + w);
                }
                if (mf.getBrandHeader().getHeight() != 56) {
                    throw new AssertionError("Expected brandHeader height 56 at width " + w
                            + ", got " + mf.getBrandHeader().getHeight());
                }
                Point swLoc = SwingUtilities.convertPoint(
                        mf.getBtnSwitchAccount().getParent(),
                        mf.getBtnSwitchAccount().getLocation(),
                        mf.getSidebarContainer());
                if (swLoc.x + mf.getBtnSwitchAccount().getWidth() > mf.getSidebarContainer().getWidth()) {
                    throw new AssertionError("Sidebar switch button clipped at width " + w);
                }
            }

            // 3. Cek TerminalKasirPanel & KeranjangPanel anti-overlap
            if (w <= ResponsiveBreakpoints.INTERMEDIATE_VIEW_MAX) {
                if (!tkp.isStackedVerticalLayout()) {
                    throw new AssertionError("Expected stacked vertical layout at width " + w);
                }
                int catBottom = tkp.getLeftCatalogZone().getY() + tkp.getLeftCatalogZone().getHeight();
                if (catBottom > kp.getY()) {
                    throw new AssertionError("Catalog overlaps Cart in stacked mode at width " + w
                            + ": catBottom=" + catBottom + " > cartY=" + kp.getY());
                }
            }
            int hBot = kp.getHeaderSectionPanel().getY() + kp.getHeaderSectionPanel().getHeight();
            int cTop = kp.getCenterSectionPanel().getY();
            int cBot = cTop + kp.getCenterSectionPanel().getHeight();
            int bTop = kp.getBottomSectionPanel().getY();
            int bBot = bTop + kp.getBottomSectionPanel().getHeight();
            if (hBot > cTop || cBot > bTop || bBot > kp.getHeight()) {
                throw new AssertionError("Keranjang internal overlap at width " + w
                        + ": hBot=" + hBot + ", cTop=" + cTop + ", cBot=" + cBot
                        + ", bTop=" + bTop + ", bBot=" + bBot + ", kpH=" + kp.getHeight());
            }

            // 4. Cek RiwayatTransaksiPanel (filter bar tidak menabrak tabel/footer)
            rtp.rebuildLayout(w);
            rtp.validate();
            int filterBot = rtp.getFilterBarPanel().getY() + rtp.getFilterBarPanel().getHeight();
            int footerTop = rtp.getFooterPanel().getY();
            if (filterBot >= footerTop) {
                throw new AssertionError("RiwayatTransaksi layout collapse at width " + w
                        + ": filterBot=" + filterBot + ", footerTop=" + footerTop);
            }
        }

        mf.setSize(originalW, originalH);
        mf.applyResponsiveBreakpoints(originalW);
        mf.validate();
    }
}
