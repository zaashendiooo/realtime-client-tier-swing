import api.auth.AuthApiClient;
import api.kasir.MenuApiClient;
import api.kasir.TransaksiApiClient;
import common.api.ApiClient;
import common.api.RealtimeEvent;
import common.api.WebSocketClientHandler;
import common.config.AppConfig;
import common.session.UserSession;
import common.theme.ThemeConfig;
import controller.kasir.KasirController;
import controller.kasir.TransaksiController;
import java.awt.Component;
import java.awt.GraphicsEnvironment;
import java.awt.Point;
import java.time.LocalDateTime;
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
import view.kasir.MenuCardPanel;
import view.kasir.TerminalKasirPanel;

/**
 * Entry point utama Client-Tier Desktop ComPOS (Composed Point of Sale) — Kopi Kenangan.
 *
 * <p>Argumen opsional:
 * - {@code --login}      : Membuka LoginFrame terlebih dahulu sebelum MainFrame.
 * - {@code --smoke-test} : Menjalankan verifikasi end-to-end (live PHP+MySQL atau mock) & anti-clipping UI.
 */
public final class ComPosApp {

    private ComPosApp() {
    }

    public static void main(String[] args) throws Exception {
        ThemeConfig.setupLookAndFeel();

        boolean startWithLogin = false;
        boolean smokeTest = false;
        boolean wsTest = false;
        if (args != null) {
            for (String arg : args) {
                if ("--login".equalsIgnoreCase(arg)) {
                    startWithLogin = true;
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

        final boolean openLogin = startWithLogin;
        SwingUtilities.invokeLater(() -> {
            if (openLogin) {
                new LoginFrame().setVisible(true);
            } else {
                // Pastikan sesi default aktif (Neza Shendio Nugraha [KASIR])
                UserSession.getCurrentUser();
                new MainFrame().setVisible(true);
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
                    "Diproses",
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

        TransaksiPageResponse page = new TransaksiApiClient().fetchTransaksiPage(1, 15, null, null, null, null);
        if (page.getItems().isEmpty() || page.getTotalItems() < 3) {
            throw new AssertionError("Expected >= 3 live transactions, got " + page.getTotalItems());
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

            SwingUtilities.invokeAndWait(() -> {
                MainFrame mf = frameRef.get();
                mf.validate();
                verifyMainFrameGeometry(mf, uiSummary);
                if (!mf.getSyncStatusText().contains("3-Tier Live")) {
                    throw new AssertionError("Expected 3-Tier Live indicator, got: " + mf.getSyncStatusText());
                }
                mf.dispose();
                LoginFrame lf = new LoginFrame();
                lf.dispose();
            });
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
        if (trxTunai.getKembalian() != 3000L || !"Diproses".equals(trxTunai.getStatus())) {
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
            SwingUtilities.invokeAndWait(() -> {
                MainFrame mf = new MainFrame();
                mf.setVisible(true);
                if (mf.getWidth() < 1260) {
                    mf.setSize(1280, 720);
                }
                mf.validate();
                verifyMainFrameGeometry(mf, uiSummary);
                mf.dispose();
                LoginFrame lf = new LoginFrame();
                lf.dispose();
            });
        } else {
            uiSummary.append(", ui=HEADLESS_SKIPPED");
        }

        System.out.println("SMOKE_TEST_OK (MOCK): menus=" + menus.size()
                + ", tunai=" + trxTunai.getNoNota() + " (" + ThemeConfig.formatRupiah(trxTunai.getTotalBayar()) + ")"
                + ", qris=" + trxQris.getNoNota() + " (" + ThemeConfig.formatRupiah(trxQris.getTotalBayar()) + ")"
                + uiSummary);
    }

    private static void verifyMainFrameGeometry(MainFrame mf, StringBuilder uiSummary) {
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

        for (int i = 0; i < comps.length; i++) {
            MenuCardPanel card = (MenuCardPanel) comps[i];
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
                .append(", row1Cols=3, cardsVerified=12)");

        String[] allCards = {
                MainFrame.CARD_TRANSAKSI,
                MainFrame.CARD_ANTREAN_BARISTA,
                MainFrame.CARD_KETERSEDIAAN_STOK,
                MainFrame.CARD_DASHBOARD,
                MainFrame.CARD_PRODUK_MENU,
                MainFrame.CARD_LAPORAN,
                MainFrame.CARD_PENGGUNA,
                MainFrame.CARD_TERMINAL_KASIR
        };
        for (String card : allCards) {
            mf.navigateTo(card);
            if (!card.equals(mf.getActiveCardKey())) {
                throw new AssertionError("Navigation failed for card: " + card);
            }
        }
    }
}
