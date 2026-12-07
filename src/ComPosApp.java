import api.kasir.MenuApiClient;
import common.session.UserSession;
import common.theme.ThemeConfig;
import controller.kasir.KasirController;
import controller.kasir.TransaksiController;
import java.awt.Component;
import java.awt.GraphicsEnvironment;
import java.awt.Point;
import java.util.List;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.SwingUtilities;
import model.auth.Role;
import model.kasir.CartItem;
import model.kasir.MenuItem;
import model.kasir.Transaksi;
import view.MainFrame;
import view.auth.LoginFrame;
import view.kasir.MenuCardPanel;
import view.kasir.TerminalKasirPanel;

/**
 * Entry point utama Client-Tier Desktop ComPOS (Composed Point of Sale) — Kopi Kenangan.
 *
 * <p>Argumen opsional:
 * - {@code --login}      : Membuka LoginFrame terlebih dahulu sebelum MainFrame.
 * - {@code --smoke-test} : Menjalankan verifikasi komprehensif dataset Excel, controller, dan anti-clipping UI.
 */
public final class ComPosApp {

    private ComPosApp() {
    }

    public static void main(String[] args) throws Exception {
        ThemeConfig.setupLookAndFeel();

        boolean startWithLogin = false;
        boolean smokeTest = false;
        if (args != null) {
            for (String arg : args) {
                if ("--login".equalsIgnoreCase(arg)) {
                    startWithLogin = true;
                } else if ("--smoke-test".equalsIgnoreCase(arg)) {
                    smokeTest = true;
                }
            }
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
        if (!"Neza Shendio Nugraha".equals(UserSession.getCurrentUser().getNama())
                || !"NS".equals(UserSession.getCurrentUser().getInitials())
                || UserSession.getCurrentUser().getRole() != Role.KASIR) {
            throw new AssertionError("Default user session mismatch");
        }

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

        // Verifikasi layout, chip profil, dan anti-clipping katalog pada EDT
        final StringBuilder uiSummary = new StringBuilder();
        if (!GraphicsEnvironment.isHeadless()) {
            SwingUtilities.invokeAndWait(() -> {
                MainFrame mf = new MainFrame();
                mf.setVisible(true);
                if (mf.getWidth() < 1260) {
                    mf.setSize(1280, 720);
                }
                mf.validate();

                // 1. Cek Profile Chip (38px pill, avatar NS, nama Neza Shendio Nugraha, badge KASIR)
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

                // 2. Cek counter "12 menu" tidak terpotong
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

                // 3. Cek 12 MenuCardPanel: 3 kolom di baris 1 & tidak terpotong di dalam kartu/viewport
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
                        .append(", user=").append(mf.getAvatarInitialsText())
                        .append(", viewportW=").append(viewportW)
                        .append(", row1Cols=3, cardsVerified=12)");

                // 4. Cek semua 8 card sidebar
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

                mf.dispose();
                LoginFrame lf = new LoginFrame();
                lf.dispose();
            });
        } else {
            uiSummary.append(", ui=HEADLESS_SKIPPED");
        }

        System.out.println("SMOKE_TEST_OK: menus=" + menus.size()
                + ", tunai=" + trxTunai.getNoNota() + " (" + ThemeConfig.formatRupiah(trxTunai.getTotalBayar()) + ")"
                + ", qris=" + trxQris.getNoNota() + " (" + ThemeConfig.formatRupiah(trxQris.getTotalBayar()) + ")"
                + uiSummary);
    }
}
