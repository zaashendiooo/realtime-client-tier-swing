package view.barista;

import com.formdev.flatlaf.FlatClientProperties;
import com.google.gson.JsonObject;
import common.config.AppConfig;
import common.layout.WrapLayout;
import common.session.UserSession;
import common.theme.RoundedPanel;
import common.theme.ThemeConfig;
import controller.barista.BaristaController;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Insets;
import java.awt.Rectangle;
import java.awt.Window;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextField;
import javax.swing.Scrollable;
import javax.swing.SwingConstants;
import javax.swing.SwingUtilities;
import javax.swing.border.EmptyBorder;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import model.auth.Role;
import model.kasir.MenuItem;
import net.miginfocom.swing.MigLayout;

/**
 * Panel Ketersediaan Stok Cepat (Modul Barista).
 * Menampilkan daftar menu dengan pencarian, filter kategori, kontrol angka stok (-/+/Simpan),
 * serta toggle Tersedia/Habis yang tersinkron real-time dengan Terminal Kasir & Master Menu Manager.
 */
public class KetersediaanStokPanel extends JPanel {

    private static final String[] CATEGORIES = {"Semua", "Coffee", "Non-Coffee", "Freezy", "Food"};

    private final BaristaController controller;
    private Consumer<Boolean> serverStatusListener;

    private final List<MenuItem> allMenus = new ArrayList<>();
    private final Map<String, ThemeConfig.RoundedButton> categoryPills = new LinkedHashMap<>();
    private String activeCategory = "Semua";

    private JLabel lblTitle;
    private JLabel lblSummaryTotal;
    private JLabel lblSummaryTersedia;
    private JLabel lblSummaryHabis;
    private JTextField txtSearch;
    private ScrollableListPanel listPanel;
    private JScrollPane scrollPane;

    public KetersediaanStokPanel() {
        this(new BaristaController());
    }

    public KetersediaanStokPanel(BaristaController controller) {
        this.controller = controller != null ? controller : new BaristaController();
        setBackground(ThemeConfig.BG_CANVAS);
        setLayout(new MigLayout("wrap 1, insets 20 24 20 24, gapy 12, fill", "[grow, fill]", "[]8[]12[grow, fill]"));

        initHeader();
        initToolbar();
        initListArea();

        if (AppConfig.USE_MOCK_DATA || (UserSession.isLoggedIn() && UserSession.getCurrentUser().getRole() == Role.BARISTA)) {
            reloadData();
        }
    }

    public void setServerStatusListener(Consumer<Boolean> listener) {
        this.serverStatusListener = listener;
    }

    private void initHeader() {
        JPanel header = new JPanel(new BorderLayout(16, 8));
        header.setOpaque(false);

        JPanel left = new JPanel(new MigLayout("wrap 1, insets 0, gap 2"));
        left.setOpaque(false);

        lblTitle = new JLabel("Ketersediaan Stok");
        lblTitle.setFont(ThemeConfig.FONT_TITLE);
        lblTitle.setForeground(ThemeConfig.TEXT_PRIMARY);

        JLabel lblSub = new JLabel("Atur jumlah stok & status Tersedia/Habis secara real-time untuk Terminal Kasir.");
        lblSub.setFont(ThemeConfig.FONT_SUBTITLE);
        lblSub.setForeground(ThemeConfig.TEXT_SECONDARY);

        left.add(lblTitle);
        left.add(lblSub);

        JPanel rightChips = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 2));
        rightChips.setOpaque(false);

        lblSummaryTotal = createSummaryChip("Total: 0", ThemeConfig.SURFACE, ThemeConfig.TEXT_PRIMARY, ThemeConfig.BORDER_SOFT);
        lblSummaryTersedia = createSummaryChip("Tersedia: 0", ThemeConfig.SUCCESS_SOFT, ThemeConfig.SUCCESS, null);
        lblSummaryHabis = createSummaryChip("Habis: 0", ThemeConfig.DANGER_SOFT, ThemeConfig.DANGER, null);

        rightChips.add(lblSummaryTotal);
        rightChips.add(lblSummaryTersedia);
        rightChips.add(lblSummaryHabis);

        header.add(left, BorderLayout.WEST);
        header.add(rightChips, BorderLayout.EAST);
        add(header, "growx");
    }

    private JLabel createSummaryChip(String text, Color bg, Color fg, Color border) {
        JLabel lbl = new JLabel(text);
        lbl.setFont(ThemeConfig.FONT_META_BOLD);
        lbl.setForeground(fg);
        lbl.setOpaque(true);
        lbl.setBackground(bg);
        lbl.setBorder(border != null
                ? javax.swing.BorderFactory.createCompoundBorder(
                        javax.swing.BorderFactory.createLineBorder(border, 1),
                        new EmptyBorder(5, 11, 5, 11))
                : new EmptyBorder(6, 12, 6, 12));
        return lbl;
    }

    private void initToolbar() {
        RoundedPanel bar = new RoundedPanel(12, ThemeConfig.SURFACE, ThemeConfig.BORDER_SOFT, 1.0f);
        bar.setLayout(new MigLayout("wrap 1, insets 12 14 12 14, gapy 8, fillx", "[grow, fill]"));

        txtSearch = new JTextField();
        txtSearch.setPreferredSize(new Dimension(0, 38));
        txtSearch.putClientProperty(FlatClientProperties.PLACEHOLDER_TEXT, "Cari kode atau nama menu...");
        txtSearch.getDocument().addDocumentListener(new DocumentListener() {
            @Override
            public void insertUpdate(DocumentEvent e) {
                renderMenuRows();
            }

            @Override
            public void removeUpdate(DocumentEvent e) {
                renderMenuRows();
            }

            @Override
            public void changedUpdate(DocumentEvent e) {
                renderMenuRows();
            }
        });

        JPanel pills = new JPanel(new WrapLayout(FlowLayout.LEFT, 8, 2));
        pills.setOpaque(false);
        for (String cat : CATEGORIES) {
            ThemeConfig.RoundedButton pill = new ThemeConfig.RoundedButton(
                    cat,
                    ThemeConfig.BG_CANVAS,
                    ThemeConfig.PRIMARY_SAND_HOVER,
                    ThemeConfig.TEXT_PRIMARY,
                    ThemeConfig.BORDER_SOFT,
                    999);
            pill.setBorder(new EmptyBorder(6, 14, 6, 14));
            pill.addActionListener(e -> {
                activeCategory = cat;
                updateCategoryPillStyles();
                renderMenuRows();
            });
            categoryPills.put(cat, pill);
            pills.add(pill);
        }
        updateCategoryPillStyles();

        bar.add(txtSearch, "growx, height 38!");
        bar.add(pills, "growx");
        add(bar, "growx");
    }

    private void updateCategoryPillStyles() {
        for (Map.Entry<String, ThemeConfig.RoundedButton> entry : categoryPills.entrySet()) {
            boolean isActive = entry.getKey().equalsIgnoreCase(activeCategory);
            ThemeConfig.RoundedButton pill = entry.getValue();
            if (isActive) {
                pill.setColors(ThemeConfig.SECONDARY_TERRA, ThemeConfig.SECONDARY_TERRA_DARK, Color.WHITE, null);
            } else {
                pill.setColors(ThemeConfig.BG_CANVAS, ThemeConfig.PRIMARY_SAND_HOVER, ThemeConfig.TEXT_PRIMARY, ThemeConfig.BORDER_SOFT);
            }
        }
    }

    private void initListArea() {
        listPanel = new ScrollableListPanel();
        listPanel.setBackground(ThemeConfig.BG_CANVAS);

        scrollPane = new JScrollPane(listPanel);
        scrollPane.setBorder(null);
        scrollPane.setOpaque(false);
        scrollPane.getViewport().setBackground(ThemeConfig.BG_CANVAS);
        scrollPane.setHorizontalScrollBarPolicy(JScrollPane.HORIZONTAL_SCROLLBAR_NEVER);
        scrollPane.getVerticalScrollBar().setUnitIncrement(16);

        add(scrollPane, "grow");
        renderMenuRows();
    }

    public void reloadData() {
        controller.loadStokMenus(
                null,
                null,
                menus -> {
                    if (serverStatusListener != null) {
                        serverStatusListener.accept(Boolean.TRUE);
                    }
                    allMenus.clear();
                    if (menus != null) {
                        allMenus.addAll(menus);
                    }
                    renderMenuRows();
                },
                err -> {
                    if (serverStatusListener != null) {
                        serverStatusListener.accept(Boolean.FALSE);
                    }
                    Window owner = SwingUtilities.getWindowAncestor(this);
                    if (owner != null && owner.isShowing()) {
                        JOptionPane.showMessageDialog(owner, err, "Gagal Memuat Stok Menu", JOptionPane.WARNING_MESSAGE);
                    }
                });
    }

    public void reloadDataSilently() {
        controller.loadStokMenus(
                null,
                null,
                menus -> {
                    if (serverStatusListener != null) {
                        serverStatusListener.accept(Boolean.TRUE);
                    }
                    allMenus.clear();
                    if (menus != null) {
                        allMenus.addAll(menus);
                    }
                    renderMenuRows();
                },
                err -> System.err.println("Silent barista stok sync failed: " + err));
    }

    /**
     * Menerima event WebSocket MENU_STOCK_UPDATED / STOCK_UPDATED / MENU_UPDATED.
     */
    public void onRealtimeStockEvent(JsonObject data) {
        if (data == null) {
            reloadDataSilently();
            return;
        }
        String menuId = extractString(data, "id");
        if (menuId == null) {
            menuId = extractString(data, "menuId");
        }
        if (menuId == null) {
            menuId = extractString(data, "menu_id");
        }
        if (menuId == null) {
            reloadDataSilently();
            return;
        }

        Integer stok = data.has("stok") && !data.get("stok").isJsonNull() ? data.get("stok").getAsInt() : null;
        Boolean tersedia = null;
        if (data.has("active") && !data.get("active").isJsonNull()) {
            tersedia = data.get("active").getAsBoolean();
        } else if (data.has("tersedia") && !data.get("tersedia").isJsonNull()) {
            if (data.get("tersedia").getAsJsonPrimitive().isBoolean()) {
                tersedia = data.get("tersedia").getAsBoolean();
            } else {
                tersedia = data.get("tersedia").getAsInt() == 1;
            }
        }

        boolean updatedLocally = false;
        for (MenuItem m : allMenus) {
            if (menuId.equals(m.getId())) {
                if (stok != null) {
                    m.setStok(Math.max(0, stok));
                }
                if (tersedia != null) {
                    m.setActive(tersedia);
                }
                updatedLocally = true;
                break;
            }
        }

        if (updatedLocally) {
            renderMenuRows();
        } else {
            reloadDataSilently();
        }
    }

    private String extractString(JsonObject obj, String key) {
        if (obj == null || !obj.has(key) || obj.get(key).isJsonNull()) {
            return null;
        }
        String val = obj.get(key).getAsString();
        return (val != null && !val.isBlank()) ? val.trim() : null;
    }

    private void renderMenuRows() {
        int tersediaCount = 0;
        int habisCount = 0;
        for (MenuItem m : allMenus) {
            if (m.isActive() && m.getStok() > 0) {
                tersediaCount++;
            } else {
                habisCount++;
            }
        }
        lblSummaryTotal.setText("Total: " + allMenus.size());
        lblSummaryTersedia.setText("Tersedia: " + tersediaCount);
        lblSummaryHabis.setText("Habis: " + habisCount);

        String q = txtSearch.getText() != null ? txtSearch.getText().trim().toLowerCase() : "";
        List<MenuItem> filtered = new ArrayList<>();
        for (MenuItem m : allMenus) {
            boolean matchCat = "Semua".equalsIgnoreCase(activeCategory)
                    || activeCategory.equalsIgnoreCase(m.getKategori());
            boolean matchQuery = q.isEmpty()
                    || (m.getNamaMenu() != null && m.getNamaMenu().toLowerCase().contains(q))
                    || (m.getKodeMenu() != null && m.getKodeMenu().toLowerCase().contains(q));
            if (matchCat && matchQuery) {
                filtered.add(m);
            }
        }

        listPanel.removeAll();
        if (filtered.isEmpty()) {
            RoundedPanel emptyCard = new RoundedPanel(12, ThemeConfig.SURFACE, ThemeConfig.BORDER_SOFT, 1.0f);
            emptyCard.setLayout(new MigLayout("wrap 1, insets 24, align center center", "[center]"));
            JLabel lblEmpty = new JLabel(allMenus.isEmpty()
                    ? "Memuat daftar menu..."
                    : "Tidak ada menu yang cocok dengan pencarian / kategori ini.");
            lblEmpty.setFont(ThemeConfig.FONT_BODY);
            lblEmpty.setForeground(ThemeConfig.TEXT_SECONDARY);
            emptyCard.add(lblEmpty);
            listPanel.add(emptyCard, "growx");
        } else {
            for (MenuItem item : filtered) {
                listPanel.add(createMenuStockRow(item), "growx");
            }
        }

        listPanel.revalidate();
        listPanel.repaint();
    }

    private JPanel createMenuStockRow(MenuItem item) {
        boolean isAvailable = item.isActive() && item.getStok() > 0;
        RoundedPanel row = new RoundedPanel(12, ThemeConfig.SURFACE, ThemeConfig.BORDER_SOFT, 1.0f);
        row.setLayout(new MigLayout("insets 12 16 12 16, gap 14, aligny center, fillx", "[grow, fill][][132!]", "[]"));

        // 1. Info Menu
        JPanel infoLeft = new JPanel(new BorderLayout(12, 0));
        infoLeft.setOpaque(false);

        RoundedPanel iconBox = new RoundedPanel(10, ThemeConfig.PRIMARY_SAND_TINT, null, 0f);
        iconBox.setLayout(new BorderLayout());
        iconBox.setPreferredSize(new Dimension(44, 44));
        JLabel lblIcon = new JLabel(ThemeConfig.createCategoryArtIcon(item.getKategori(), 24));
        lblIcon.setHorizontalAlignment(SwingConstants.CENTER);
        iconBox.add(lblIcon, BorderLayout.CENTER);

        JPanel textCol = new JPanel(new MigLayout("wrap 1, insets 0, gap 2"));
        textCol.setOpaque(false);

        JPanel titleLine = new JPanel(new WrapLayout(FlowLayout.LEFT, 6, 0));
        titleLine.setOpaque(false);
        JLabel lblNama = new JLabel(item.getNamaMenu());
        lblNama.setFont(ThemeConfig.FONT_MENU_NAME);
        lblNama.setForeground(isAvailable ? ThemeConfig.TEXT_PRIMARY : ThemeConfig.TEXT_SECONDARY);

        RoundedPanel catBadge = new RoundedPanel(6, ThemeConfig.BG_CANVAS, ThemeConfig.BORDER_SOFT, 1f);
        catBadge.setLayout(new BorderLayout());
        catBadge.setBorder(new EmptyBorder(2, 7, 2, 7));
        JLabel lblCat = new JLabel(item.getKategori());
        lblCat.setFont(ThemeConfig.FONT_META_BOLD);
        lblCat.setForeground(ThemeConfig.TEXT_SECONDARY);
        catBadge.add(lblCat, BorderLayout.CENTER);

        titleLine.add(lblNama);
        titleLine.add(catBadge);

        String priceText = ThemeConfig.formatRupiah(item.getHargaRegular())
                + (item.hasLargeOption() ? (" • Large " + ThemeConfig.formatRupiah(item.getHargaLarge())) : "");
        JLabel lblMeta = new JLabel(item.getKodeMenu() + " • " + priceText);
        lblMeta.setFont(ThemeConfig.FONT_META);
        lblMeta.setForeground(ThemeConfig.TEXT_SECONDARY);

        textCol.add(titleLine);
        textCol.add(lblMeta);

        infoLeft.add(iconBox, BorderLayout.WEST);
        infoLeft.add(textCol, BorderLayout.CENTER);

        // 2. Kontrol Jumlah Stok (- | input | + | Simpan)
        JPanel stockControls = new JPanel(new MigLayout("insets 0, gap 6, aligny center", "[36!][56!][36!][76!]", "[32!]"));
        stockControls.setOpaque(false);

        JButton btnMinus = createStepperButton("-");
        JTextField txtStok = new JTextField(String.valueOf(item.getStok()));
        txtStok.setHorizontalAlignment(SwingConstants.CENTER);
        txtStok.setFont(ThemeConfig.FONT_BODY_BOLD);
        JButton btnPlus = createStepperButton("+");
        JButton btnSaveStok = ThemeConfig.createPrimaryCobaltButton("Simpan", 8);
        btnSaveStok.setMargin(new Insets(0, 8, 0, 8));
        btnSaveStok.setBorder(new EmptyBorder(0, 10, 0, 10));

        // 3. Tombol Toggle Tersedia / Habis
        JButton btnToggle = ThemeConfig.createRoundedButton(
                isAvailable ? "Tersedia" : "Habis",
                isAvailable ? ThemeConfig.SUCCESS : ThemeConfig.DANGER,
                isAvailable ? new Color(0x16, 0x65, 0x34) : new Color(0xB9, 0x1C, 0x1C),
                Color.WHITE,
                null,
                8);

        Runnable disableAll = () -> {
            btnMinus.setEnabled(false);
            btnPlus.setEnabled(false);
            btnSaveStok.setEnabled(false);
            btnToggle.setEnabled(false);
            txtStok.setEnabled(false);
        };
        Runnable enableAll = () -> {
            btnMinus.setEnabled(true);
            btnPlus.setEnabled(true);
            btnSaveStok.setEnabled(true);
            btnToggle.setEnabled(true);
            txtStok.setEnabled(true);
        };

        btnMinus.addActionListener(e -> {
            int next = Math.max(0, item.getStok() - 1);
            Boolean nextActive = next == 0 ? Boolean.FALSE : null;
            submitStockUpdate(item, next, nextActive, disableAll, enableAll);
        });

        btnPlus.addActionListener(e -> {
            int next = item.getStok() + 1;
            Boolean nextActive = (item.getStok() == 0 && !item.isActive()) ? Boolean.TRUE : null;
            submitStockUpdate(item, next, nextActive, disableAll, enableAll);
        });

        Runnable saveTypedStock = () -> {
            try {
                int parsed = Integer.parseInt(txtStok.getText().trim());
                if (parsed < 0) {
                    throw new NumberFormatException("Negative");
                }
                Boolean nextActive = parsed == 0 ? Boolean.FALSE : (!item.isActive() && item.getStok() == 0 ? Boolean.TRUE : null);
                submitStockUpdate(item, parsed, nextActive, disableAll, enableAll);
            } catch (NumberFormatException nfe) {
                txtStok.setText(String.valueOf(item.getStok()));
                Window owner = SwingUtilities.getWindowAncestor(this);
                if (owner != null && owner.isShowing()) {
                    JOptionPane.showMessageDialog(owner, "Stok harus berupa bilangan bulat >= 0.", "Input Tidak Valid", JOptionPane.WARNING_MESSAGE);
                }
            }
        };
        btnSaveStok.addActionListener(e -> saveTypedStock.run());
        txtStok.addActionListener(e -> saveTypedStock.run());

        btnToggle.addActionListener(e -> {
            if (isAvailable) {
                submitStockUpdate(item, null, Boolean.FALSE, disableAll, enableAll);
            } else if (item.getStok() > 0) {
                submitStockUpdate(item, null, Boolean.TRUE, disableAll, enableAll);
            } else {
                Window owner = SwingUtilities.getWindowAncestor(this);
                String input = JOptionPane.showInputDialog(
                        owner,
                        "Stok '" + item.getNamaMenu() + "' saat ini 0.\nMasukkan jumlah stok baru untuk mengaktifkan kembali menu:",
                        "20");
                if (input == null) {
                    return;
                }
                try {
                    int restock = Integer.parseInt(input.trim());
                    if (restock <= 0) {
                        throw new NumberFormatException("Must be > 0");
                    }
                    submitStockUpdate(item, restock, Boolean.TRUE, disableAll, enableAll);
                } catch (NumberFormatException nfe) {
                    if (owner != null && owner.isShowing()) {
                        JOptionPane.showMessageDialog(owner, "Masukkan angka stok bulat lebih dari 0.", "Input Tidak Valid", JOptionPane.WARNING_MESSAGE);
                    }
                }
            }
        });

        stockControls.add(btnMinus, "width 36!, height 32!");
        stockControls.add(txtStok, "width 56!, height 32!");
        stockControls.add(btnPlus, "width 36!, height 32!");
        stockControls.add(btnSaveStok, "width 76!, height 32!");

        row.add(infoLeft, "growx");
        row.add(stockControls);
        row.add(btnToggle, "width 126!, height 36!");

        return row;
    }

    private JButton createStepperButton(String symbol) {
        JButton btn = ThemeConfig.createOutlineButton(symbol, 8);
        Dimension size = new Dimension(36, 32);
        btn.setPreferredSize(size);
        btn.setMinimumSize(size);
        btn.setMaximumSize(size);
        btn.setFont(ThemeConfig.fontBold(16));
        btn.setBorder(new EmptyBorder(0, 0, 0, 0));
        btn.setMargin(new Insets(0, 0, 0, 0));
        btn.putClientProperty("JButton.margin", new Insets(0, 0, 0, 0));
        btn.setHorizontalAlignment(SwingConstants.CENTER);
        btn.setVerticalAlignment(SwingConstants.CENTER);
        return btn;
    }

    private void submitStockUpdate(
            MenuItem target,
            Integer newStok,
            Boolean newTersedia,
            Runnable onBefore,
            Runnable onAfterRestore) {
        onBefore.run();
        controller.updateMenuStok(
                target.getId(),
                newStok,
                newTersedia,
                updated -> {
                    if (updated != null) {
                        target.setStok(updated.getStok());
                        target.setActive(updated.isActive());
                    } else {
                        if (newStok != null) {
                            target.setStok(Math.max(0, newStok));
                        }
                        if (newTersedia != null) {
                            target.setActive(newTersedia);
                        }
                    }
                    renderMenuRows();
                },
                err -> {
                    onAfterRestore.run();
                    Window owner = SwingUtilities.getWindowAncestor(this);
                    if (owner != null && owner.isShowing()) {
                        JOptionPane.showMessageDialog(owner, err, "Gagal Memperbarui Stok", JOptionPane.ERROR_MESSAGE);
                    }
                });
    }

    public void applyResponsiveBreakpoint(int windowWidth) {
        lblTitle.setFont(windowWidth < 850 ? ThemeConfig.FONT_TITLE_COMPACT : ThemeConfig.FONT_TITLE);
        setBorder(windowWidth < 850 ? new EmptyBorder(14, 16, 14, 16) : new EmptyBorder(20, 24, 20, 24));
    }

    private static final class ScrollableListPanel extends JPanel implements Scrollable {

        private ScrollableListPanel() {
            super(new MigLayout("wrap 1, insets 0 0 12 4, gapy 8, fillx", "[0:0, grow, fill]"));
        }

        @Override
        public Dimension getPreferredScrollableViewportSize() {
            return new Dimension(300, 300);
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
