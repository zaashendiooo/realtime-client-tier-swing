package view.kasir;

import com.formdev.flatlaf.FlatClientProperties;
import common.layout.ResponsiveBreakpoints;
import common.layout.ResponsiveBreakpoints.BreakpointCategory;
import common.layout.WrapLayout;
import common.theme.RoundedPanel;
import common.theme.ThemeConfig;
import controller.kasir.KasirController;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Rectangle;
import java.awt.Window;
import java.awt.event.ActionEvent;
import java.awt.event.ComponentAdapter;
import java.awt.event.ComponentEvent;
import java.awt.event.FocusAdapter;
import java.awt.event.FocusEvent;
import java.awt.event.KeyEvent;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.BiConsumer;
import java.util.function.Consumer;
import javax.swing.AbstractAction;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextField;
import javax.swing.KeyStroke;
import javax.swing.Scrollable;
import javax.swing.SwingUtilities;
import javax.swing.border.EmptyBorder;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import model.kasir.MenuItem;
import model.kasir.Transaksi;
import net.miginfocom.swing.MigLayout;

/**
 * Layar utama Terminal Kasir dengan UI Responsif 6-Threshold ({@link ResponsiveBreakpoints}):
 * - Desktop Large (&gt; 1400): Katalog 4 kolom (kiri) + Keranjang 340px (kanan)
 * - Desktop Standard (1201 - 1400): Katalog 3 kolom (kiri) + Keranjang 315px (kanan)
 * - Desktop Small (993 - 1200): Katalog 2 kolom (kiri) + Keranjang 295px (kanan)
 * - Intermediate / Split / Compact (&lt;= 992): Tata letak vertikal tersusun (Katalog di atas, Keranjang penuh di bawah)
 */
public class TerminalKasirPanel extends JPanel {

    private static final String[] CATEGORIES = {"Semua", "Coffee", "Non-Coffee", "Freezy", "Food"};

    private final KasirController controller;
    private final Consumer<Transaksi> onTransactionCompleted;

    private JPanel topControlsPanel;
    private JLabel lblTitle;
    private JLabel lblSubtitle;
    private RoundedPanel searchContainer;
    private JTextField txtSearch;
    private JPanel pillsPanel;
    private final Map<String, ThemeConfig.RoundedButton> categoryPills = new LinkedHashMap<>();
    private JPanel catalogHeader;
    private JLabel lblCatalogCount;
    private ScrollableGridPanel cardsGridPanel;
    private JScrollPane catalogScrollPane;

    private JPanel leftCatalogZone;
    private KeranjangPanel keranjangPanel;
    private JPanel sideBySideStage;
    private JScrollPane outerStackedScroll;
    private ScrollableStackedPanel stackedStage;

    private BreakpointCategory currentCategory = null;
    private int cardPreferredWidth = 196;
    private int renderedCardCount = 0;
    private boolean backendOffline = false;
    private String lastOfflineError = "";
    private BiConsumer<Boolean, String> serverStatusListener;

    public TerminalKasirPanel(KasirController controller, Consumer<Transaksi> onTransactionCompleted) {
        this.controller = controller;
        this.onTransactionCompleted = onTransactionCompleted;

        setBackground(ThemeConfig.BG_CANVAS);
        setLayout(new BorderLayout());

        initLeftCatalogZone();
        initRightCartZone();
        initLayoutContainers();
        rebuildLayout(1280);
        bindShortcuts();
        bindResponsiveResize();

        renderCatalogCards();
        loadCatalogData();
    }

    private void initLeftCatalogZone() {
        leftCatalogZone = new JPanel(new BorderLayout(0, 8));
        leftCatalogZone.setOpaque(false);

        topControlsPanel = new JPanel(new MigLayout("wrap 1, insets 0, gapy 8, hidemode 3, fillx", "[0:0, grow, fill]"));
        topControlsPanel.setOpaque(false);

        // 1. Header Judul & Subjudul
        JPanel headerPanel = new JPanel(new MigLayout("wrap 1, insets 0, gap 2, hidemode 3, fillx", "[0:0, grow, fill]"));
        headerPanel.setOpaque(false);

        lblTitle = new JLabel("Terminal Kasir");
        lblTitle.setFont(ThemeConfig.FONT_TITLE);
        lblTitle.setForeground(ThemeConfig.TEXT_PRIMARY);

        lblSubtitle = new JLabel("Pilih menu Kopi Kenangan untuk ditambahkan ke keranjang.");
        lblSubtitle.setFont(ThemeConfig.FONT_SUBTITLE);
        lblSubtitle.setForeground(ThemeConfig.TEXT_SECONDARY);

        headerPanel.add(lblTitle, "growx");
        headerPanel.add(lblSubtitle, "growx");
        topControlsPanel.add(headerPanel, "growx");

        // 2. Search Bar (tinggi 42px, rounded 10px, badge F2)
        searchContainer = new RoundedPanel(10, ThemeConfig.SURFACE, ThemeConfig.BORDER_SOFT, 1.0f);
        searchContainer.setLayout(new BorderLayout(10, 0));
        searchContainer.setPreferredSize(new Dimension(0, 42));
        searchContainer.setMinimumSize(new Dimension(0, 42));
        searchContainer.setBorder(new EmptyBorder(0, 12, 0, 10));

        JLabel searchIcon = new JLabel(ThemeConfig.createVectorIcon(ThemeConfig.IconKind.SEARCH, 16, ThemeConfig.TEXT_SECONDARY));
        txtSearch = new JTextField();
        txtSearch.setFont(ThemeConfig.FONT_BODY);
        txtSearch.setBorder(null);
        txtSearch.setOpaque(false);
        txtSearch.putClientProperty(FlatClientProperties.PLACEHOLDER_TEXT, "Cari nama atau kode menu Kopi Kenangan...");
        txtSearch.addFocusListener(new FocusAdapter() {
            @Override
            public void focusGained(FocusEvent e) {
                searchContainer.setBorderColor(ThemeConfig.ACCENT_COBALT);
                searchContainer.setBorderThickness(1.6f);
            }

            @Override
            public void focusLost(FocusEvent e) {
                searchContainer.setBorderColor(ThemeConfig.BORDER_SOFT);
                searchContainer.setBorderThickness(1.0f);
            }
        });
        txtSearch.getDocument().addDocumentListener(new DocumentListener() {
            @Override
            public void insertUpdate(DocumentEvent e) {
                onSearchChanged();
            }

            @Override
            public void removeUpdate(DocumentEvent e) {
                onSearchChanged();
            }

            @Override
            public void changedUpdate(DocumentEvent e) {
                onSearchChanged();
            }
        });

        RoundedPanel f2Badge = new RoundedPanel(6, ThemeConfig.BG_CANVAS, ThemeConfig.BORDER_SOFT, 1f);
        f2Badge.setLayout(new FlowLayout(FlowLayout.CENTER, 7, 2));
        JLabel lblF2 = new JLabel("F2");
        lblF2.setFont(ThemeConfig.FONT_META_BOLD);
        lblF2.setForeground(ThemeConfig.TEXT_SECONDARY);
        f2Badge.add(lblF2);

        JPanel f2Wrap = new JPanel(new FlowLayout(FlowLayout.RIGHT, 0, 9));
        f2Wrap.setOpaque(false);
        f2Wrap.add(f2Badge);

        searchContainer.add(searchIcon, BorderLayout.WEST);
        searchContainer.add(txtSearch, BorderLayout.CENTER);
        searchContainer.add(f2Wrap, BorderLayout.EAST);
        topControlsPanel.add(searchContainer, "growx, height 42!");

        // 3. Category Filter Pills
        pillsPanel = new JPanel(new WrapLayout(FlowLayout.LEFT, 8, 4));
        pillsPanel.setOpaque(false);

        for (String cat : CATEGORIES) {
            ThemeConfig.RoundedButton pill = new ThemeConfig.RoundedButton(
                    cat,
                    ThemeConfig.SURFACE,
                    ThemeConfig.PRIMARY_SAND_HOVER,
                    ThemeConfig.TEXT_PRIMARY,
                    ThemeConfig.BORDER_SOFT,
                    999);
            pill.setFont(ThemeConfig.FONT_BUTTON);
            pill.setBorder(new EmptyBorder(7, 15, 7, 15));
            pill.addActionListener(e -> selectCategory(cat));
            categoryPills.put(cat, pill);
            pillsPanel.add(pill);
        }
        updateCategoryPillStyles();
        topControlsPanel.add(pillsPanel, "growx");

        // 4. Header Katalog ("Katalog menu" kiri, "12 menu" kanan dengan margin aman)
        catalogHeader = new JPanel(new BorderLayout(12, 0));
        catalogHeader.setOpaque(false);
        catalogHeader.setBorder(new EmptyBorder(4, 2, 4, 12));

        JLabel lblCatalogTitle = new JLabel("Katalog menu");
        lblCatalogTitle.setFont(ThemeConfig.FONT_SECTION);
        lblCatalogTitle.setForeground(ThemeConfig.TEXT_PRIMARY);

        lblCatalogCount = new JLabel("0 menu");
        lblCatalogCount.setFont(ThemeConfig.FONT_BODY_BOLD);
        lblCatalogCount.setForeground(ThemeConfig.TEXT_SECONDARY);

        catalogHeader.add(lblCatalogTitle, BorderLayout.WEST);
        catalogHeader.add(lblCatalogCount, BorderLayout.EAST);
        topControlsPanel.add(catalogHeader, "growx");

        leftCatalogZone.add(topControlsPanel, BorderLayout.NORTH);

        // 5. Grid Kartu Menu
        cardsGridPanel = new ScrollableGridPanel();
        cardsGridPanel.setBackground(ThemeConfig.BG_CANVAS);
        cardsGridPanel.setBorder(new EmptyBorder(0, 0, 12, 8));

        catalogScrollPane = new JScrollPane(cardsGridPanel);
        catalogScrollPane.setBorder(null);
        catalogScrollPane.setOpaque(false);
        catalogScrollPane.getViewport().setBackground(ThemeConfig.BG_CANVAS);
        catalogScrollPane.setHorizontalScrollBarPolicy(JScrollPane.HORIZONTAL_SCROLLBAR_NEVER);
        catalogScrollPane.setVerticalScrollBarPolicy(JScrollPane.VERTICAL_SCROLLBAR_AS_NEEDED);
        catalogScrollPane.getVerticalScrollBar().setUnitIncrement(18);
        catalogScrollPane.getViewport().addComponentListener(new ComponentAdapter() {
            @Override
            public void componentResized(ComponentEvent e) {
                cardsGridPanel.revalidate();
                pillsPanel.revalidate();
            }
        });

        leftCatalogZone.add(catalogScrollPane, BorderLayout.CENTER);
    }

    private void initRightCartZone() {
        keranjangPanel = new KeranjangPanel(
                controller,
                this::renderCatalogCards,
                savedTrx -> {
                    renderCatalogCards();
                    if (onTransactionCompleted != null) {
                        onTransactionCompleted.accept(savedTrx);
                    }
                });
    }

    private void initLayoutContainers() {
        sideBySideStage = new JPanel();
        sideBySideStage.setBackground(ThemeConfig.BG_CANVAS);

        stackedStage = new ScrollableStackedPanel();
        stackedStage.setBackground(ThemeConfig.BG_CANVAS);

        outerStackedScroll = new JScrollPane(stackedStage);
        outerStackedScroll.setBorder(null);
        outerStackedScroll.getViewport().setBackground(ThemeConfig.BG_CANVAS);
        outerStackedScroll.setHorizontalScrollBarPolicy(JScrollPane.HORIZONTAL_SCROLLBAR_NEVER);
        outerStackedScroll.setVerticalScrollBarPolicy(JScrollPane.VERTICAL_SCROLLBAR_AS_NEEDED);
        outerStackedScroll.getVerticalScrollBar().setUnitIncrement(18);
    }

    private void bindShortcuts() {
        getInputMap(JComponent.WHEN_IN_FOCUSED_WINDOW).put(KeyStroke.getKeyStroke(KeyEvent.VK_F2, 0), "focusSearch");
        getActionMap().put("focusSearch", new AbstractAction() {
            @Override
            public void actionPerformed(ActionEvent e) {
                txtSearch.requestFocusInWindow();
                txtSearch.selectAll();
            }
        });

        getInputMap(JComponent.WHEN_IN_FOCUSED_WINDOW).put(KeyStroke.getKeyStroke(KeyEvent.VK_F9, 0), "triggerCheckout");
        getActionMap().put("triggerCheckout", new AbstractAction() {
            @Override
            public void actionPerformed(ActionEvent e) {
                keranjangPanel.triggerCheckout();
            }
        });
    }

    private void bindResponsiveResize() {
        addComponentListener(new ComponentAdapter() {
            @Override
            public void componentResized(ComponentEvent e) {
                Window win = SwingUtilities.getWindowAncestor(TerminalKasirPanel.this);
                int refWidth = win != null ? ResponsiveBreakpoints.computeInnerWidth(win) : getWidth();
                if (refWidth > 0) {
                    rebuildLayout(refWidth);
                }
            }
        });
    }

    /**
     * Backward-compatible alias untuk {@link #rebuildLayout(int)}.
     */
    public void applyResponsiveBreakpoint(int innerWidth) {
        rebuildLayout(innerWidth);
    }

    /**
     * Menyusun ulang layout Katalog + Keranjang sesuai 6 threshold {@link ResponsiveBreakpoints}.
     */
    public void rebuildLayout(int innerWidth) {
        BreakpointCategory nextCat = ResponsiveBreakpoints.getCategory(innerWidth);
        int targetCardWidth = resolveCardWidth(nextCat);

        lblTitle.setFont(nextCat.ordinal() <= BreakpointCategory.INTERMEDIATE.ordinal()
                ? ThemeConfig.FONT_TITLE_COMPACT
                : ThemeConfig.FONT_TITLE);
        lblSubtitle.setVisible(nextCat != BreakpointCategory.COMPACT);

        boolean categoryChanged = currentCategory != nextCat;
        boolean cardWidthChanged = cardPreferredWidth != targetCardWidth;
        currentCategory = nextCat;
        cardPreferredWidth = targetCardWidth;

        if (categoryChanged) {
            removeAll();
            sideBySideStage.removeAll();
            stackedStage.removeAll();

            if (nextCat == BreakpointCategory.DESKTOP_LARGE) {
                sideBySideStage.setLayout(new MigLayout(
                        "fill, insets 16 20 16 20, gap 16",
                        "[0:0, grow, fill][340!]",
                        "[0:0, grow, fill]"));
                keranjangPanel.setPreferredSize(new Dimension(340, 0));
                keranjangPanel.setMinimumSize(new Dimension(340, 420));
                leftCatalogZone.setMinimumSize(new Dimension(0, 0));
                sideBySideStage.add(leftCatalogZone, "grow");
                sideBySideStage.add(keranjangPanel, "growy");
                add(sideBySideStage, BorderLayout.CENTER);
            } else if (nextCat == BreakpointCategory.DESKTOP_STANDARD) {
                sideBySideStage.setLayout(new MigLayout(
                        "fill, insets 16 20 16 20, gap 16",
                        "[0:0, grow, fill][315!]",
                        "[0:0, grow, fill]"));
                keranjangPanel.setPreferredSize(new Dimension(315, 0));
                keranjangPanel.setMinimumSize(new Dimension(315, 420));
                leftCatalogZone.setMinimumSize(new Dimension(0, 0));
                sideBySideStage.add(leftCatalogZone, "grow");
                sideBySideStage.add(keranjangPanel, "growy");
                add(sideBySideStage, BorderLayout.CENTER);
            } else if (nextCat == BreakpointCategory.DESKTOP_SMALL) {
                sideBySideStage.setLayout(new MigLayout(
                        "fill, insets 14 16 14 16, gap 14",
                        "[0:0, grow, fill][295!]",
                        "[0:0, grow, fill]"));
                keranjangPanel.setPreferredSize(new Dimension(295, 0));
                keranjangPanel.setMinimumSize(new Dimension(295, 420));
                leftCatalogZone.setMinimumSize(new Dimension(0, 0));
                sideBySideStage.add(leftCatalogZone, "grow");
                sideBySideStage.add(keranjangPanel, "growy");
                add(sideBySideStage, BorderLayout.CENTER);
            } else {
                // Intermediate (769-992), Split (577-768), Compact (<=576):
                // Tata letak vertikal tersusun (Katalog di atas, Keranjang penuh 100% di bawah)
                stackedStage.setLayout(new MigLayout(
                        "wrap 1, fillx, insets 12, gapy 14",
                        "[0:0, grow, fill]"));
                leftCatalogZone.setMinimumSize(new Dimension(0, 390));
                keranjangPanel.setMinimumSize(new Dimension(0, 445));
                keranjangPanel.setPreferredSize(null);
                stackedStage.add(leftCatalogZone, "growx, h 395!");
                stackedStage.add(keranjangPanel, "growx, h 445::");
                add(outerStackedScroll, BorderLayout.CENTER);
            }
        }

        if (cardWidthChanged) {
            renderCatalogCards();
        }
        pillsPanel.revalidate();
        cardsGridPanel.revalidate();
        revalidate();
        repaint();
    }

    private static int resolveCardWidth(BreakpointCategory cat) {
        switch (cat) {
            case DESKTOP_LARGE:
                return 184; // 4 kolom di > 1400px
            case DESKTOP_STANDARD:
                return 196; // 3 kolom di 1201-1400px
            case DESKTOP_SMALL:
                return 194; // 2 kolom di 993-1200px
            case INTERMEDIATE:
                return 196;
            case SPLIT:
                return 190;
            case COMPACT:
            default:
                return 196;
        }
    }

    public boolean isStackedVerticalLayout() {
        return outerStackedScroll != null && outerStackedScroll.getParent() == this;
    }

    public void setServerStatusListener(BiConsumer<Boolean, String> listener) {
        this.serverStatusListener = listener;
    }

    public void loadCatalogData() {
        controller.loadMenus(
                menus -> {
                    backendOffline = false;
                    lastOfflineError = "";
                    if (serverStatusListener != null) {
                        serverStatusListener.accept(Boolean.TRUE, null);
                    }
                    renderCatalogCards();
                },
                err -> {
                    System.err.println(err);
                    backendOffline = true;
                    lastOfflineError = err != null ? err : "Server PHP tidak merespons.";
                    if (serverStatusListener != null) {
                        serverStatusListener.accept(Boolean.FALSE, lastOfflineError);
                    }
                    renderCatalogCards();
                    Window owner = SwingUtilities.getWindowAncestor(this);
                    if (owner != null && owner.isShowing()) {
                        Object[] options = {"Coba Hubungkan Ulang", "Tutup"};
                        int choice = JOptionPane.showOptionDialog(
                                owner,
                                lastOfflineError + "\n\nTips: Pastikan MySQL aktif dan server PHP berjalan di port 8000 (php -S localhost:8000 -t public public/router.php).",
                                "Koneksi Server PHP Gagal",
                                JOptionPane.YES_NO_OPTION,
                                JOptionPane.WARNING_MESSAGE,
                                null,
                                options,
                                options[0]);
                        if (choice == 0) {
                            SwingUtilities.invokeLater(this::loadCatalogData);
                        }
                    }
                });
    }

    /**
     * Memuat ulang katalog menu dari server PHP secara senyap (dipicu event WebSocket).
     */
    public void refreshCatalogSilently() {
        controller.loadMenus(
                menus -> {
                    backendOffline = false;
                    lastOfflineError = "";
                    if (serverStatusListener != null) {
                        serverStatusListener.accept(Boolean.TRUE, null);
                    }
                    renderCatalogCards();
                },
                err -> System.err.println("Silent menu sync failed: " + err));
    }

    /**
     * Memperbarui stok/status aktif satu menu secara instan dari payload WebSocket sebelum sync penuh.
     */
    public void onRealtimeMenuStockUpdated(String menuId, Integer stok, Boolean active) {
        if (controller.applyRealtimeMenuStockUpdate(menuId, stok, active)) {
            renderCatalogCards();
        }
    }

    private void selectCategory(String category) {
        controller.setActiveCategory(category);
        updateCategoryPillStyles();
        renderCatalogCards();
    }

    private void onSearchChanged() {
        controller.setSearchKeyword(txtSearch.getText());
        renderCatalogCards();
    }

    private void updateCategoryPillStyles() {
        String active = controller.getActiveCategory();
        for (Map.Entry<String, ThemeConfig.RoundedButton> entry : categoryPills.entrySet()) {
            boolean isActive = entry.getKey().equalsIgnoreCase(active);
            ThemeConfig.RoundedButton pill = entry.getValue();
            if (isActive) {
                pill.setColors(ThemeConfig.SECONDARY_TERRA, ThemeConfig.SECONDARY_TERRA_DARK, Color.WHITE, null);
            } else {
                pill.setColors(ThemeConfig.SURFACE, ThemeConfig.PRIMARY_SAND_HOVER, ThemeConfig.TEXT_PRIMARY, ThemeConfig.BORDER_SOFT);
            }
        }
    }

    public void renderCatalogCards() {
        List<MenuItem> menus = controller.getFilteredMenus();
        renderedCardCount = menus.size();
        lblCatalogCount.setText(menus.size() + " menu");

        cardsGridPanel.removeAll();
        if (menus.isEmpty()) {
            JPanel emptyBox = new JPanel(new MigLayout("wrap 1, insets 30, align center center", "[center]"));
            emptyBox.setOpaque(false);
            if (backendOffline) {
                JLabel lblOffline = new JLabel("Server PHP Offline — Katalog menu belum dapat dimuat");
                lblOffline.setFont(ThemeConfig.FONT_SECTION);
                lblOffline.setForeground(ThemeConfig.DANGER);
                JLabel lblDetail = new JLabel("<html><center>" + escapeHtml(lastOfflineError) + "</center></html>");
                lblDetail.setFont(ThemeConfig.FONT_META);
                lblDetail.setForeground(ThemeConfig.TEXT_SECONDARY);
                JButton btnRetry = ThemeConfig.createPrimaryCobaltButton("Coba Hubungkan Ulang", 10);
                btnRetry.addActionListener(e -> loadCatalogData());
                emptyBox.add(lblOffline);
                emptyBox.add(lblDetail, "gapy 6");
                emptyBox.add(btnRetry, "gapy 12");
            } else {
                JLabel lblEmpty = new JLabel("Menu tidak ditemukan untuk kata kunci / kategori saat ini.");
                lblEmpty.setFont(ThemeConfig.FONT_BODY);
                lblEmpty.setForeground(ThemeConfig.TEXT_SECONDARY);
                JButton btnReset = ThemeConfig.createOutlineButton("Tampilkan Semua Menu", 10);
                btnReset.addActionListener(e -> {
                    txtSearch.setText("");
                    selectCategory("Semua");
                });
                emptyBox.add(lblEmpty);
                emptyBox.add(btnReset, "gapy 10");
            }
            cardsGridPanel.add(emptyBox);
        } else {
            for (MenuItem item : menus) {
                int avail = controller.getRemainingAvailableStock(item);
                MenuCardPanel card = new MenuCardPanel(item, avail, cardPreferredWidth, this::openCustomizationModal);
                cardsGridPanel.add(card);
            }
        }
        cardsGridPanel.revalidate();
        cardsGridPanel.repaint();
        catalogScrollPane.revalidate();
        revalidate();
        repaint();
    }

    public int getRenderedCardCount() {
        return renderedCardCount;
    }

    public JPanel getCatalogHeader() {
        return catalogHeader;
    }

    public JLabel getLblCatalogCount() {
        return lblCatalogCount;
    }

    public JPanel getCardsGridPanel() {
        return cardsGridPanel;
    }

    public JScrollPane getCatalogScrollPane() {
        return catalogScrollPane;
    }

    public JPanel getLeftCatalogZone() {
        return leftCatalogZone;
    }

    public KeranjangPanel getKeranjangPanel() {
        return keranjangPanel;
    }

    private String escapeHtml(String raw) {
        if (raw == null) {
            return "";
        }
        return raw.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;");
    }

    private void openCustomizationModal(MenuItem menu) {
        int available = controller.getRemainingAvailableStock(menu);
        if (available <= 0) {
            JOptionPane.showMessageDialog(
                    SwingUtilities.getWindowAncestor(this),
                    "Menu '" + menu.getNamaMenu() + "' sedang habis atau seluruh sisa stok sudah berada di keranjang.",
                    "Menu Habis",
                    JOptionPane.INFORMATION_MESSAGE);
            return;
        }
        Window owner = SwingUtilities.getWindowAncestor(this);
        KustomisasiMenuDialog dialog = new KustomisasiMenuDialog(owner, menu, available, cartItem -> {
            if (controller.addOrMergeItem(cartItem)) {
                keranjangPanel.refreshCart();
                renderCatalogCards();
            }
        });
        dialog.setVisible(true);
    }

    private static final class ScrollableGridPanel extends JPanel implements Scrollable {

        private ScrollableGridPanel() {
            super(new WrapLayout(FlowLayout.LEFT, 10, 12));
        }

        @Override
        public Dimension getPreferredScrollableViewportSize() {
            return new Dimension(200, 200);
        }

        @Override
        public int getScrollableUnitIncrement(Rectangle visibleRect, int orientation, int direction) {
            return 24;
        }

        @Override
        public int getScrollableBlockIncrement(Rectangle visibleRect, int orientation, int direction) {
            return Math.max(48, visibleRect.height - 24);
        }

        @Override
        public boolean getScrollableTracksViewportWidth() {
            return true;
        }

        @Override
        public boolean getScrollableTracksViewportHeight() {
            return false;
        }
    }

    private static final class ScrollableStackedPanel extends JPanel implements Scrollable {

        @Override
        public Dimension getPreferredScrollableViewportSize() {
            return getPreferredSize();
        }

        @Override
        public int getScrollableUnitIncrement(Rectangle visibleRect, int orientation, int direction) {
            return 24;
        }

        @Override
        public int getScrollableBlockIncrement(Rectangle visibleRect, int orientation, int direction) {
            return Math.max(64, visibleRect.height - 24);
        }

        @Override
        public boolean getScrollableTracksViewportWidth() {
            return true;
        }

        @Override
        public boolean getScrollableTracksViewportHeight() {
            return false;
        }
    }
}
