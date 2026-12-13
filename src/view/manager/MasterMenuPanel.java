package view.manager;

import com.formdev.flatlaf.FlatClientProperties;
import common.layout.ResponsiveBreakpoints;
import common.layout.ResponsiveBreakpoints.BreakpointCategory;
import common.theme.RoundedPanel;
import common.theme.ThemeConfig;
import controller.manager.ManagerController;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GridBagLayout;
import java.awt.RenderingHints;
import java.awt.Window;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.geom.RoundRectangle2D;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JComboBox;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.ListSelectionModel;
import javax.swing.SwingConstants;
import javax.swing.SwingUtilities;
import javax.swing.border.EmptyBorder;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;
import javax.swing.table.TableCellRenderer;
import javax.swing.table.TableColumn;
import model.kasir.MenuItem;
import net.miginfocom.swing.MigLayout;

public class MasterMenuPanel extends BaseManagerPanel {

    private List<MenuItem> currentMenus = new ArrayList<>();

    private JPanel headerPanel;
    private JPanel headerLeftPanel;
    private JButton btnTambah;

    private RoundedPanel toolbarPanel;
    private JTextField txtSearch;
    private JComboBox<String> cmbKategoriFilter;
    private JButton btnEdit;
    private JButton btnHapus;
    private JPanel toolbarActionPanel;

    private RoundedPanel tableCard;
    private DefaultTableModel tableModel;
    private JTable tblMenu;
    private JScrollPane menuTableScroll;

    public MasterMenuPanel() {
        this(new ManagerController());
    }

    public MasterMenuPanel(ManagerController controller) {
        super(controller);
        setBackground(ThemeConfig.BG_CANVAS);
        setLayout(new MigLayout("wrap 1, insets 0, gapy 12, fill", "[0:0, grow, fill]", "[]8[]10[grow, fill]"));

        initHeader();
        initToolbar();
        initTableCard();

        applyResponsiveBreakpoint(ResponsiveBreakpoints.DESKTOP_STANDARD_MAX);
        reloadData();
    }

    private void initHeader() {
        headerPanel = new JPanel();
        headerPanel.setOpaque(false);

        headerLeftPanel = new JPanel(new MigLayout("wrap 1, insets 0, gap 2, fillx", "[0:0, grow, fill]"));
        headerLeftPanel.setOpaque(false);

        lblTitle = new JLabel("Produk & Menu");
        lblTitle.setFont(ThemeConfig.FONT_TITLE);
        lblTitle.setForeground(ThemeConfig.TEXT_PRIMARY);

        JLabel lblSub = new JLabel("Kelola katalog menu Kopi Kenangan, kategori, dan daftar harga (stok dikelola oleh Barista).");
        lblSub.setFont(ThemeConfig.FONT_SUBTITLE);
        lblSub.setForeground(ThemeConfig.TEXT_SECONDARY);

        headerLeftPanel.add(lblTitle, "growx, w 0:pref:");
        headerLeftPanel.add(lblSub, "growx, w 0:pref:");

        btnTambah = ThemeConfig.createPrimaryCobaltButton("+ Tambah Menu Baru", 10);
        btnTambah.addActionListener(e -> openMenuDialog(null));

        add(headerPanel, "growx");
    }

    private void initToolbar() {
        toolbarPanel = new RoundedPanel(12, ThemeConfig.SURFACE, ThemeConfig.BORDER_SOFT, 1.0f);

        txtSearch = new JTextField();
        txtSearch.putClientProperty(FlatClientProperties.PLACEHOLDER_TEXT, "Cari kode atau nama menu...");
        txtSearch.addActionListener(e -> reloadData());
        txtSearch.getDocument().addDocumentListener(new DocumentListener() {
            @Override
            public void insertUpdate(DocumentEvent e) {
                reloadData();
            }

            @Override
            public void removeUpdate(DocumentEvent e) {
                reloadData();
            }

            @Override
            public void changedUpdate(DocumentEvent e) {
                reloadData();
            }
        });

        cmbKategoriFilter = new JComboBox<>(new String[]{"Semua", "Coffee", "Non-Coffee", "Freezy", "Food"});
        cmbKategoriFilter.addActionListener(e -> reloadData());

        btnEdit = ThemeConfig.createTerracottaButton("Edit Terpilih", 8);
        btnEdit.addActionListener(e -> {
            MenuItem selected = getSelectedMenu();
            if (selected != null) {
                openMenuDialog(selected);
            }
        });

        btnHapus = createDangerButton("Hapus", 8, btnEdit);
        btnHapus.addActionListener(e -> {
            MenuItem selected = getSelectedMenu();
            if (selected != null) {
                deleteSelectedMenu();
            }
        });

        toolbarActionPanel = new JPanel();
        toolbarActionPanel.setOpaque(false);

        add(toolbarPanel, "growx");
    }

    private void initTableCard() {
        tableCard = new RoundedPanel(14, ThemeConfig.SURFACE, ThemeConfig.BORDER_SOFT, 1.0f);
        tableCard.setLayout(new BorderLayout());
        tableCard.setBorder(new EmptyBorder(12, 14, 12, 14));

        tableModel = new DefaultTableModel(
                new String[]{"Kode Menu", "Nama Menu", "Kategori", "Harga Regular", "Harga Large", "Status", "Deskripsi"}, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };

        tblMenu = new JTable(tableModel);
        tblMenu.setRowHeight(42);
        tblMenu.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        tblMenu.setFillsViewportHeight(true);
        tblMenu.getTableHeader().setReorderingAllowed(false);
        centerTableHeader(tblMenu);
        configureMenuTableColumns();
        tblMenu.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                if (e.getClickCount() == 2 && tblMenu.getSelectedRow() >= 0) {
                    MenuItem selected = getSelectedMenu();
                    if (selected != null) {
                        openMenuDialog(selected);
                    }
                }
            }
        });

        menuTableScroll = new JScrollPane(
                tblMenu,
                JScrollPane.VERTICAL_SCROLLBAR_AS_NEEDED,
                JScrollPane.HORIZONTAL_SCROLLBAR_AS_NEEDED);
        menuTableScroll.setBorder(null);
        menuTableScroll.setMinimumSize(new Dimension(0, 220));
        menuTableScroll.getVerticalScrollBar().setUnitIncrement(16);
        menuTableScroll.getHorizontalScrollBar().setUnitIncrement(16);
        tableCard.add(menuTableScroll, BorderLayout.CENTER);
        add(tableCard, "grow, hmin 250");
    }

    private void configureMenuTableColumns() {
        if (tblMenu == null || tblMenu.getColumnModel().getColumnCount() < 7) {
            return;
        }
        configureColumn(tblMenu.getColumnModel().getColumn(0), 95, 110, createAlignedRenderer(SwingConstants.CENTER));
        configureColumn(tblMenu.getColumnModel().getColumn(1), 165, 200, createAlignedRenderer(SwingConstants.CENTER));
        configureColumn(tblMenu.getColumnModel().getColumn(2), 100, 115, createAlignedRenderer(SwingConstants.CENTER));
        configureColumn(tblMenu.getColumnModel().getColumn(3), 115, 130, createAlignedRenderer(SwingConstants.CENTER));
        configureColumn(tblMenu.getColumnModel().getColumn(4), 115, 130, createAlignedRenderer(SwingConstants.CENTER));
        configureColumn(tblMenu.getColumnModel().getColumn(5), 100, 115, new StatusBadgeRenderer());
        configureColumn(tblMenu.getColumnModel().getColumn(6), 180, 240, createAlignedRenderer(SwingConstants.CENTER));
    }

    private static void configureColumn(TableColumn col, int minWidth, int preferredWidth, TableCellRenderer renderer) {
        col.setMinWidth(minWidth);
        col.setPreferredWidth(preferredWidth);
        col.setCellRenderer(renderer);
    }

    private static void centerTableHeader(JTable table) {
        if (table == null || table.getTableHeader() == null) {
            return;
        }
        TableCellRenderer defaultRenderer = table.getTableHeader().getDefaultRenderer();
        table.getTableHeader().setDefaultRenderer((tbl, value, isSelected, hasFocus, row, column) -> {
            Component c = defaultRenderer.getTableCellRendererComponent(tbl, value, isSelected, hasFocus, row, column);
            if (c instanceof JLabel label) {
                label.setHorizontalAlignment(SwingConstants.CENTER);
            }
            return c;
        });
    }

    private static DefaultTableCellRenderer createAlignedRenderer(int horizontalAlignment) {
        DefaultTableCellRenderer renderer = new DefaultTableCellRenderer() {
            @Override
            public Component getTableCellRendererComponent(
                    JTable table, Object value, boolean isSelected, boolean hasFocus, int row, int column) {
                Component c = super.getTableCellRendererComponent(table, value, isSelected, hasFocus, row, column);
                setBorder(new EmptyBorder(0, 10, 0, 10));
                return c;
            }
        };
        renderer.setHorizontalAlignment(horizontalAlignment);
        return renderer;
    }

    @Override
    public void refreshData() {
        reloadData();
    }

    public void reloadData() {
        String kat = (String) cmbKategoriFilter.getSelectedItem();
        String kw = txtSearch.getText();
        controller.loadMenus(
                kat,
                kw,
                this::renderMenuTable,
                err -> JOptionPane.showMessageDialog(
                        SwingUtilities.getWindowAncestor(this),
                        err,
                        "Gagal Memuat Menu",
                        JOptionPane.WARNING_MESSAGE));
    }

    public void reloadDataSilently() {
        String kat = (String) cmbKategoriFilter.getSelectedItem();
        String kw = txtSearch.getText();
        controller.loadMenus(
                kat,
                kw,
                this::renderMenuTable,
                err -> System.err.println("Silent master menu sync failed: " + err));
    }

    private void renderMenuTable(List<MenuItem> menus) {
        currentMenus = menus;
        tableModel.setRowCount(0);
        for (MenuItem m : menus) {
            tableModel.addRow(new Object[]{
                m.getKodeMenu(),
                m.getNamaMenu(),
                m.getKategori(),
                ThemeConfig.formatRupiah(m.getHargaRegular()),
                m.getHargaLarge() > 0 ? ThemeConfig.formatRupiah(m.getHargaLarge()) : "-",
                m.isActive() ? "Aktif" : "Nonaktif",
                m.getDeskripsi()
            });
        }
    }

    private MenuItem getSelectedMenu() {
        int row = tblMenu.getSelectedRow();
        if (row < 0 || row >= currentMenus.size()) {
            JOptionPane.showMessageDialog(
                    SwingUtilities.getWindowAncestor(this),
                    "Pilih satu baris menu pada tabel terlebih dahulu.",
                    "Pilih Menu",
                    JOptionPane.INFORMATION_MESSAGE);
            return null;
        }
        return currentMenus.get(row);
    }

    private void deleteSelectedMenu() {
        MenuItem selected = getSelectedMenu();
        if (selected == null) {
            return;
        }
        int confirm = JOptionPane.showConfirmDialog(
                SwingUtilities.getWindowAncestor(this),
                "Hapus menu '" + selected.getNamaMenu() + "' (" + selected.getKodeMenu() + ")?",
                "Konfirmasi Hapus Menu",
                JOptionPane.YES_NO_OPTION,
                JOptionPane.WARNING_MESSAGE);
        if (confirm != JOptionPane.YES_OPTION) {
            return;
        }
        controller.deleteMenu(
                selected.getId(),
                () -> {
                    reloadData();
                    JOptionPane.showMessageDialog(
                            SwingUtilities.getWindowAncestor(this),
                            "Menu berhasil dihapus.",
                            "Sukses",
                            JOptionPane.INFORMATION_MESSAGE);
                },
                err -> JOptionPane.showMessageDialog(
                        SwingUtilities.getWindowAncestor(this),
                        err,
                        "Gagal Menghapus Menu",
                        JOptionPane.ERROR_MESSAGE));
    }

    private void openMenuDialog(MenuItem existing) {
        boolean isEdit = existing != null;
        Window owner = SwingUtilities.getWindowAncestor(this);
        JDialog dialog = new JDialog(owner, isEdit ? "Edit Menu Kopi Kenangan" : "Tambah Menu Baru", JDialog.ModalityType.APPLICATION_MODAL);
        dialog.setSize(new Dimension(460, 430));
        dialog.setLocationRelativeTo(owner);

        JPanel form = new JPanel(new MigLayout("wrap 2, insets 20, gap 10, fillx", "[130!][grow, fill]"));
        form.setBackground(ThemeConfig.SURFACE);

        JTextField txtKode = new JTextField(isEdit ? existing.getKodeMenu() : "");
        txtKode.putClientProperty(FlatClientProperties.PLACEHOLDER_TEXT, "Otomatis jika dikosongkan");

        JTextField txtNama = new JTextField(isEdit ? existing.getNamaMenu() : "");
        JComboBox<String> cmbKat = new JComboBox<>(new String[]{"1 - Coffee", "2 - Non-Coffee", "3 - Freezy", "4 - Food"});
        if (isEdit) {
            cmbKat.setSelectedIndex(Math.max(0, Math.min(3, existing.getIdKategori() - 1)));
        }

        JTextField txtHargaReg = new JTextField(isEdit ? String.valueOf(existing.getHargaRegular()) : "");
        JTextField txtHargaLarge = new JTextField(isEdit ? String.valueOf(existing.getHargaLarge()) : "0");
        JTextField txtDeskripsi = new JTextField(isEdit && existing.getDeskripsi() != null ? existing.getDeskripsi() : "");
        JCheckBox chkActive = new JCheckBox("Menu Aktif / Tersedia di Katalog", !isEdit || existing.isActive());
        chkActive.setOpaque(false);

        form.add(new JLabel("Kode Menu:"));
        form.add(txtKode, "height 34!");
        form.add(new JLabel("Nama Menu:"));
        form.add(txtNama, "height 34!");
        form.add(new JLabel("Kategori:"));
        form.add(cmbKat, "height 34!");
        form.add(new JLabel("Harga Regular (Rp):"));
        form.add(txtHargaReg, "height 34!");
        form.add(new JLabel("Harga Large (Rp):"));
        form.add(txtHargaLarge, "height 34!");
        form.add(new JLabel("Deskripsi:"));
        form.add(txtDeskripsi, "height 34!");
        form.add(new JLabel("Status:"));
        form.add(chkActive);

        JPanel actions = new JPanel(new MigLayout("insets 10 0 0 0, gap 8, align right"));
        actions.setOpaque(false);
        JButton btnBatal = ThemeConfig.createOutlineButton("Batal", 8);
        btnBatal.addActionListener(e -> dialog.dispose());

        JButton btnSimpan = ThemeConfig.createPrimaryCobaltButton("Simpan Menu", 8);
        btnSimpan.addActionListener(e -> {
            try {
                MenuItem payload = isEdit ? existing : new MenuItem();
                payload.setKodeMenu(txtKode.getText().trim());
                payload.setNamaMenu(txtNama.getText().trim());
                payload.setIdKategori(cmbKat.getSelectedIndex() + 1);
                payload.setHargaRegular(Long.parseLong(txtHargaReg.getText().trim()));
                String largeRaw = txtHargaLarge.getText().trim();
                payload.setHargaLarge(largeRaw.isEmpty() ? 0L : Long.parseLong(largeRaw));
                payload.setDeskripsi(txtDeskripsi.getText().trim());
                payload.setActive(chkActive.isSelected());

                controller.saveMenu(
                        payload,
                        isEdit,
                        saved -> {
                            dialog.dispose();
                            reloadData();
                        },
                        err -> JOptionPane.showMessageDialog(dialog, err, "Validasi Gagal", JOptionPane.ERROR_MESSAGE));
            } catch (NumberFormatException nfe) {
                JOptionPane.showMessageDialog(dialog, "Harga harus berupa angka bulat tanpa titik/koma.", "Input Tidak Valid", JOptionPane.WARNING_MESSAGE);
            }
        });

        actions.add(btnBatal);
        actions.add(btnSimpan);
        form.add(actions, "span 2, growx");

        dialog.setContentPane(form);
        dialog.setVisible(true);
    }

    @Override
    protected void onBreakpointChanged(BreakpointCategory category, int windowWidth) {
        headerPanel.removeAll();
        toolbarPanel.removeAll();
        toolbarActionPanel.removeAll();

        if (isDesktopWide(category)) {
            headerPanel.setLayout(new MigLayout("insets 0, gap 12, fillx", "[0:0, grow, fill][]", "[]"));
            headerPanel.add(headerLeftPanel, "growx");
            headerPanel.add(btnTambah, "height 38!");

            toolbarPanel.setLayout(new MigLayout("insets 10 14 10 14, gap 10, fillx", "[0:0, grow, fill][170!][][]", "[]"));
            toolbarPanel.add(txtSearch, "growx, height 34!");
            toolbarPanel.add(cmbKategoriFilter, "w 170!, height 34!");
            toolbarPanel.add(btnEdit, "height 34!");
            toolbarPanel.add(btnHapus, "height 34!");

            tblMenu.setAutoResizeMode(JTable.AUTO_RESIZE_ALL_COLUMNS);
        } else if (!isCompact(category)) {
            headerPanel.setLayout(new MigLayout("wrap 1, insets 0, gapy 8, fillx", "[0:0, grow, fill]"));
            headerPanel.add(headerLeftPanel, "growx");
            headerPanel.add(btnTambah, "alignx left, height 36!");

            toolbarActionPanel.setLayout(new MigLayout("insets 0, gap 8"));
            toolbarActionPanel.add(btnEdit, "height 34!");
            toolbarActionPanel.add(btnHapus, "height 34!");

            toolbarPanel.setLayout(new MigLayout("wrap 2, insets 10 14 10 14, gap 8, fillx", "[0:0, grow, fill][]"));
            toolbarPanel.add(txtSearch, "growx, height 34!");
            toolbarPanel.add(toolbarActionPanel);
            toolbarPanel.add(cmbKategoriFilter, "span 2, w 220!, height 34!");

            tblMenu.setAutoResizeMode(JTable.AUTO_RESIZE_OFF);
        } else {
            headerPanel.setLayout(new MigLayout("wrap 1, insets 0, gapy 8, fillx", "[0:0, grow, fill]"));
            headerPanel.add(headerLeftPanel, "growx");
            headerPanel.add(btnTambah, "growx, height 36!");

            toolbarActionPanel.setLayout(new MigLayout("insets 0, gap 8, fillx", "[0:0, grow, fill][0:0, grow, fill]"));
            toolbarActionPanel.add(btnEdit, "growx, height 34!");
            toolbarActionPanel.add(btnHapus, "growx, height 34!");

            toolbarPanel.setLayout(new MigLayout("wrap 1, insets 10 12 10 12, gapy 8, fillx", "[0:0, grow, fill]"));
            toolbarPanel.add(txtSearch, "growx, height 34!");
            toolbarPanel.add(cmbKategoriFilter, "growx, height 34!");
            toolbarPanel.add(toolbarActionPanel, "growx");

            tblMenu.setAutoResizeMode(JTable.AUTO_RESIZE_OFF);
        }

        configureMenuTableColumns();
        tblMenu.revalidate();
        tblMenu.repaint();
        headerPanel.revalidate();
        toolbarActionPanel.revalidate();
        toolbarPanel.revalidate();
    }

    /**
     * Renderer pill/badge semantik untuk kolom Status produk pada tabel Master Menu.
     */
    private static final class StatusBadgeRenderer extends JPanel implements TableCellRenderer {
        private final BadgeLabel badgeLabel;

        private StatusBadgeRenderer() {
            super(new GridBagLayout());
            setOpaque(true);
            badgeLabel = new BadgeLabel();
            add(badgeLabel);
        }

        @Override
        public Component getTableCellRendererComponent(
                JTable table, Object value, boolean isSelected, boolean hasFocus, int row, int column) {
            boolean isAktif = false;
            boolean isNonaktif = false;
            String display;

            if (value instanceof Boolean b) {
                isAktif = b;
                isNonaktif = !b;
                display = b ? "Tersedia" : "Nonaktif";
            } else {
                String raw = value != null ? value.toString().trim() : "";
                display = raw.isEmpty() ? "-" : raw;
                String lower = raw.toLowerCase(Locale.ROOT);
                if (lower.contains("nonaktif")
                        || lower.contains("non-aktif")
                        || lower.contains("tidak aktif")
                        || lower.contains("habis")
                        || lower.equals("inactive")
                        || lower.equals("false")
                        || lower.equals("0")) {
                    isNonaktif = true;
                } else if (lower.contains("tersedia")
                        || lower.contains("aktif")
                        || lower.contains("active")
                        || lower.equals("true")
                        || lower.equals("1")) {
                    isAktif = true;
                }
            }

            Color fg;
            Color bg;
            if (isAktif) {
                fg = ThemeConfig.SUCCESS;
                bg = ThemeConfig.SUCCESS_SOFT;
            } else if (isNonaktif) {
                fg = ThemeConfig.DANGER;
                bg = ThemeConfig.DANGER_SOFT;
            } else {
                fg = ThemeConfig.TEXT_SECONDARY;
                bg = ThemeConfig.PRIMARY_SAND_TINT;
            }

            setBackground(isSelected ? table.getSelectionBackground() : table.getBackground());
            badgeLabel.setText(display);
            badgeLabel.setForeground(fg);
            badgeLabel.setPillBackground(bg);
            return this;
        }

        private static final class BadgeLabel extends JLabel {
            private Color pillBackground = ThemeConfig.PRIMARY_SAND_TINT;

            private BadgeLabel() {
                setOpaque(false);
                setFont(ThemeConfig.FONT_META_BOLD);
                setHorizontalAlignment(SwingConstants.CENTER);
                setBorder(new EmptyBorder(4, 10, 4, 10));
            }

            private void setPillBackground(Color pillBackground) {
                this.pillBackground = pillBackground;
            }

            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                try {
                    g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                    int w = getWidth();
                    int h = getHeight();
                    g2.setColor(pillBackground);
                    g2.fill(new RoundRectangle2D.Double(0, 0, w - 1.0, h - 1.0, h, h));
                } finally {
                    g2.dispose();
                }
                super.paintComponent(g);
            }
        }
    }
}
