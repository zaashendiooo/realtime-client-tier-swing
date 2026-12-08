package view.kasir;

import com.formdev.flatlaf.FlatClientProperties;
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
 * Layar utama Terminal Kasir (Tata Letak 2 Zona: Katalog Kiri 68-72% & Keranjang Kanan 28-32%).
 * Mendukung shortcut keyboard F2 (fokus pencarian), F9 (Bayar & Kirim ke Barista),
 * ScrollableGridPanel + WrapLayout responsif tanpa clipping, dan 3 breakpoint adaptif.
 */
public class TerminalKasirPanel extends JPanel {

    private static final String[] CATEGORIES = {"Semua", "Coffee", "Non-Coffee", "Freezy", "Food"};

    private final KasirController controller;
    private final Consumer<Transaksi> onTransactionCompleted;

    private JLabel lblTitle;
    private JLabel lblSubtitle;
    private RoundedPanel searchContainer;
    private JTextField txtSearch;
    private final Map<String, ThemeConfig.RoundedButton> categoryPills = new LinkedHashMap<>();
    private JPanel catalogHeader;
    private JLabel lblCatalogCount;
    private ScrollableGridPanel cardsGridPanel;
    private JScrollPane catalogScrollPane;

    private JPanel leftCatalogZone;
    private KeranjangPanel keranjangPanel;
    private boolean cartDockedBottom = false;
    private int renderedCardCount = 0;
    private boolean backendOffline = false;
    private String lastOfflineError = "";
    private BiConsumer<Boolean, String> serverStatusListener;

    public TerminalKasirPanel(KasirController controller, Consumer<Transaksi> onTransactionCompleted) {
        this.controller = controller;
        this.onTransactionCompleted = onTransactionCompleted;

        setBackground(ThemeConfig.BG_CANVAS);
        setLayout(new BorderLayout(16, 0));
        setBorder(new EmptyBorder(16, 20, 16, 20));

        initLeftCatalogZone();
        initRightCartZone();
        bindShortcuts();
        bindResponsiveResize();

        renderCatalogCards();
        loadCatalogData();
    }

    private void initLeftCatalogZone() {
        leftCatalogZone = new JPanel(new BorderLayout(0, 8));
        leftCatalogZone.setOpaque(false);

        // Kontrol atas zona katalog dengan lebar terkunci mengikuti lebar leftCatalogZone
        JPanel topControlsPanel = new JPanel(new MigLayout("wrap 1, insets 0, gapy 8, fillx", "[0:0, grow, fill]"));
        topControlsPanel.setOpaque(false);

        // 1. Header Judul & Subjudul
        JPanel headerPanel = new JPanel(new MigLayout("wrap 1, insets 0, gap 2"));
        headerPanel.setOpaque(false);

        lblTitle = new JLabel("Terminal Kasir");
        lblTitle.setFont(ThemeConfig.FONT_TITLE);
        lblTitle.setForeground(ThemeConfig.TEXT_PRIMARY);

        lblSubtitle = new JLabel("Pilih menu Kopi Kenangan untuk ditambahkan ke keranjang.");
        lblSubtitle.setFont(ThemeConfig.FONT_SUBTITLE);
        lblSubtitle.setForeground(ThemeConfig.TEXT_SECONDARY);

        headerPanel.add(lblTitle);
        headerPanel.add(lblSubtitle);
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
        JPanel pillsPanel = new JPanel(new WrapLayout(FlowLayout.LEFT, 8, 4));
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

        // 4. Header Katalog ("Katalog menu" kiri, "12 menu" kanan dengan margin aman dari tepi)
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

        // 5. Grid Kartu Menu (ScrollableGridPanel + WrapLayout agar lebar grid selalu mengikuti viewport)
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
            }
        });

        leftCatalogZone.add(catalogScrollPane, BorderLayout.CENTER);
        add(leftCatalogZone, BorderLayout.CENTER);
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
        keranjangPanel.setPreferredSize(new Dimension(308, 0));
        add(keranjangPanel, BorderLayout.EAST);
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
                int refWidth = win != null ? win.getWidth() : getWidth();
                applyResponsiveBreakpoint(refWidth);
            }
        });
    }

    public void applyResponsiveBreakpoint(int windowWidth) {
        if (windowWidth >= 1150) {
            lblTitle.setFont(ThemeConfig.FONT_TITLE);
            setBorder(new EmptyBorder(16, 20, 16, 20));
            dockCartEast(308);
        } else if (windowWidth >= 850) {
            lblTitle.setFont(ThemeConfig.FONT_TITLE);
            setBorder(new EmptyBorder(14, 16, 14, 16));
            dockCartEast(290);
        } else if (windowWidth >= 680) {
            lblTitle.setFont(ThemeConfig.FONT_TITLE_COMPACT);
            setBorder(new EmptyBorder(12, 14, 12, 14));
            dockCartEast(260);
        } else {
            lblTitle.setFont(ThemeConfig.FONT_TITLE_COMPACT);
            setBorder(new EmptyBorder(10, 12, 10, 12));
            dockCartSouth(290);
        }
        cardsGridPanel.revalidate();
        revalidate();
    }

    private void dockCartEast(int width) {
        if (cartDockedBottom) {
            remove(keranjangPanel);
            add(keranjangPanel, BorderLayout.EAST);
            cartDockedBottom = false;
        }
        keranjangPanel.setPreferredSize(new Dimension(width, 0));
    }

    private void dockCartSouth(int height) {
        if (!cartDockedBottom) {
            remove(keranjangPanel);
            add(keranjangPanel, BorderLayout.SOUTH);
            cartDockedBottom = true;
        }
        keranjangPanel.setPreferredSize(new Dimension(0, height));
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
                MenuCardPanel card = new MenuCardPanel(item, avail, this::openCustomizationModal);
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
                    "Stok menu '" + menu.getNamaMenu() + "' sedang habis atau seluruh sisa stok sudah berada di keranjang.",
                    "Stok Habis",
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

    /**
     * Panel grid pembungkus kartu menu yang mengimplementasikan Scrollable
     * agar lebarnya selalu mengikuti lebar viewport JScrollPane (anti-overflow ke kanan).
     */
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
}
