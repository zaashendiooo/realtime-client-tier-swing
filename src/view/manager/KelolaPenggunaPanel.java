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
import java.awt.Cursor;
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
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JComboBox;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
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
import model.manager.KaryawanAccount;
import net.miginfocom.swing.MigLayout;

public class KelolaPenggunaPanel extends BaseManagerPanel {

    private static final String[] ROLE_FILTERS = {"Semua", "KASIR", "BARISTA", "MANAGER"};

    private List<KaryawanAccount> currentUsers = new ArrayList<>();
    private final Map<String, JButton> roleFilterButtons = new LinkedHashMap<>();

    private JPanel headerPanel;
    private JPanel headerLeftPanel;
    private JButton btnTambah;

    private RoundedPanel toolbarPanel;
    private JTextField txtSearch;
    private JPanel roleButtonsPanel;
    private JPanel toolbarActionPanel;
    private JButton btnEdit;
    private JButton btnHapus;
    private String selectedRoleFilter = "Semua";

    private RoundedPanel tableCard;
    private DefaultTableModel tableModel;
    private JTable tblUsers;
    private JScrollPane usersTableScroll;

    public KelolaPenggunaPanel() {
        this(new ManagerController());
    }

    public KelolaPenggunaPanel(ManagerController controller) {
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

        lblTitle = new JLabel("Kelola Pengguna");
        lblTitle.setFont(ThemeConfig.FONT_TITLE);
        lblTitle.setForeground(ThemeConfig.TEXT_PRIMARY);

        JLabel lblSub = new JLabel("Manajemen akun staf Kasir, Barista, dan Manager serta hak akses RBAC.");
        lblSub.setFont(ThemeConfig.FONT_SUBTITLE);
        lblSub.setForeground(ThemeConfig.TEXT_SECONDARY);

        headerLeftPanel.add(lblTitle, "growx, w 0:pref:");
        headerLeftPanel.add(lblSub, "growx, w 0:pref:");

        btnTambah = ThemeConfig.createPrimaryCobaltButton("+ Tambah Akun Baru", 10);
        btnTambah.addActionListener(e -> openUserDialog(null));

        add(headerPanel, "growx");
    }

    private void initToolbar() {
        toolbarPanel = new RoundedPanel(12, ThemeConfig.SURFACE, ThemeConfig.BORDER_SOFT, 1.0f);

        txtSearch = new JTextField();
        txtSearch.putClientProperty(FlatClientProperties.PLACEHOLDER_TEXT, "Cari nama lengkap atau username...");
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

        roleButtonsPanel = new JPanel();
        roleButtonsPanel.setOpaque(false);
        for (String role : ROLE_FILTERS) {
            JButton btnRole = new JButton(role);
            btnRole.setFocusPainted(false);
            btnRole.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            btnRole.addActionListener(e -> selectRoleFilter(role));
            roleFilterButtons.put(role, btnRole);
        }
        updateRoleFilterStyles();

        btnEdit = ThemeConfig.createTerracottaButton("Edit Akun", 8);
        btnEdit.addActionListener(e -> {
            KaryawanAccount selected = getSelectedUser();
            if (selected != null) {
                openUserDialog(selected);
            }
        });

        btnHapus = createDangerButton("Hapus", 8, btnEdit);
        btnHapus.addActionListener(e -> deleteSelectedUser());

        toolbarActionPanel = new JPanel();
        toolbarActionPanel.setOpaque(false);

        add(toolbarPanel, "growx");
    }

    private void selectRoleFilter(String role) {
        selectedRoleFilter = role;
        updateRoleFilterStyles();
        reloadData();
    }

    private void updateRoleFilterStyles() {
        for (Map.Entry<String, JButton> entry : roleFilterButtons.entrySet()) {
            boolean active = entry.getKey().equalsIgnoreCase(selectedRoleFilter);
            JButton btn = entry.getValue();
            btn.setOpaque(true);
            if (active) {
                btn.setBackground(ThemeConfig.ACCENT_COBALT);
                btn.setForeground(Color.WHITE);
                btn.putClientProperty(FlatClientProperties.STYLE, "arc: 8; borderWidth: 0");
            } else {
                btn.setBackground(ThemeConfig.SURFACE);
                btn.setForeground(ThemeConfig.TEXT_PRIMARY);
                btn.putClientProperty(FlatClientProperties.STYLE, "arc: 8; borderWidth: 1; borderColor: #D6DEE8");
            }
            btn.repaint();
        }
    }

    private void initTableCard() {
        tableCard = new RoundedPanel(14, ThemeConfig.SURFACE, ThemeConfig.BORDER_SOFT, 1.0f);
        tableCard.setLayout(new BorderLayout());
        tableCard.setBorder(new EmptyBorder(12, 14, 12, 14));

        tableModel = new DefaultTableModel(
                new String[]{"ID", "Nama Lengkap", "Username", "Role / Peran", "Status Akun"}, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };

        tblUsers = new JTable(tableModel);
        tblUsers.setRowHeight(42);
        tblUsers.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        tblUsers.setFillsViewportHeight(true);
        tblUsers.getTableHeader().setReorderingAllowed(false);
        centerTableHeader(tblUsers);
        configureUsersTableColumns();
        tblUsers.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                if (e.getClickCount() == 2 && tblUsers.getSelectedRow() >= 0) {
                    KaryawanAccount selected = getSelectedUser();
                    if (selected != null) {
                        openUserDialog(selected);
                    }
                }
            }
        });

        usersTableScroll = new JScrollPane(
                tblUsers,
                JScrollPane.VERTICAL_SCROLLBAR_AS_NEEDED,
                JScrollPane.HORIZONTAL_SCROLLBAR_AS_NEEDED);
        usersTableScroll.setBorder(null);
        usersTableScroll.setMinimumSize(new Dimension(0, 220));
        usersTableScroll.getVerticalScrollBar().setUnitIncrement(16);
        usersTableScroll.getHorizontalScrollBar().setUnitIncrement(16);
        tableCard.add(usersTableScroll, BorderLayout.CENTER);
        add(tableCard, "grow, hmin 250");
    }

    private void configureUsersTableColumns() {
        if (tblUsers == null || tblUsers.getColumnModel().getColumnCount() < 5) {
            return;
        }
        configureColumn(tblUsers.getColumnModel().getColumn(0), 60, 70, createAlignedRenderer(SwingConstants.CENTER));
        configureColumn(tblUsers.getColumnModel().getColumn(1), 165, 210, createAlignedRenderer(SwingConstants.CENTER));
        configureColumn(tblUsers.getColumnModel().getColumn(2), 130, 160, createAlignedRenderer(SwingConstants.CENTER));
        configureColumn(tblUsers.getColumnModel().getColumn(3), 110, 130, createAlignedRenderer(SwingConstants.CENTER));
        configureColumn(tblUsers.getColumnModel().getColumn(4), 105, 120, new StatusBadgeRenderer());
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
        String role = selectedRoleFilter;
        String kw = txtSearch.getText();
        controller.loadUsers(
                role,
                kw,
                users -> {
                    currentUsers = users;
                    tableModel.setRowCount(0);
                    for (KaryawanAccount u : users) {
                        tableModel.addRow(new Object[]{
                            u.getId(),
                            u.getNama(),
                            u.getUsername(),
                            u.getRole(),
                            u.isActive() ? "Aktif" : "Nonaktif"
                        });
                    }
                },
                err -> JOptionPane.showMessageDialog(
                        SwingUtilities.getWindowAncestor(this),
                        err,
                        "Gagal Memuat Pengguna",
                        JOptionPane.WARNING_MESSAGE));
    }

    private KaryawanAccount getSelectedUser() {
        int row = tblUsers.getSelectedRow();
        if (row < 0 || row >= currentUsers.size()) {
            JOptionPane.showMessageDialog(
                    SwingUtilities.getWindowAncestor(this),
                    "Pilih satu akun pengguna pada tabel terlebih dahulu.",
                    "Pilih Pengguna",
                    JOptionPane.INFORMATION_MESSAGE);
            return null;
        }
        return currentUsers.get(row);
    }

    private void deleteSelectedUser() {
        KaryawanAccount selected = getSelectedUser();
        if (selected == null) {
            return;
        }
        int confirm = JOptionPane.showConfirmDialog(
                SwingUtilities.getWindowAncestor(this),
                "Hapus akun '" + selected.getNama() + "' (@" + selected.getUsername() + ")?",
                "Konfirmasi Hapus Akun",
                JOptionPane.YES_NO_OPTION,
                JOptionPane.WARNING_MESSAGE);
        if (confirm != JOptionPane.YES_OPTION) {
            return;
        }
        controller.deleteUser(
                selected.getId(),
                () -> {
                    reloadData();
                    JOptionPane.showMessageDialog(
                            SwingUtilities.getWindowAncestor(this),
                            "Akun pengguna berhasil dihapus.",
                            "Sukses",
                            JOptionPane.INFORMATION_MESSAGE);
                },
                err -> JOptionPane.showMessageDialog(
                        SwingUtilities.getWindowAncestor(this),
                        err,
                        "Gagal Menghapus Akun",
                        JOptionPane.ERROR_MESSAGE));
    }

    private void openUserDialog(KaryawanAccount existing) {
        boolean isEdit = existing != null;
        Window owner = SwingUtilities.getWindowAncestor(this);
        JDialog dialog = new JDialog(owner, isEdit ? "Edit Akun Pengguna" : "Tambah Akun Pengguna Baru", JDialog.ModalityType.APPLICATION_MODAL);
        dialog.setSize(new Dimension(430, 350));
        dialog.setLocationRelativeTo(owner);

        JPanel form = new JPanel(new MigLayout("wrap 2, insets 20, gap 10, fillx", "[125!][grow, fill]"));
        form.setBackground(ThemeConfig.SURFACE);

        JTextField txtNama = new JTextField(isEdit ? existing.getNama() : "");
        JTextField txtUsername = new JTextField(isEdit ? existing.getUsername() : "");
        JPasswordField txtPassword = new JPasswordField();
        txtPassword.putClientProperty(FlatClientProperties.PLACEHOLDER_TEXT,
                isEdit ? "Kosongkan jika tidak ganti password" : "Minimal 4 karakter");

        JComboBox<String> cmbRole = new JComboBox<>(new String[]{"KASIR", "BARISTA", "MANAGER"});
        if (isEdit && existing.getRole() != null) {
            cmbRole.setSelectedItem(existing.getRole().toUpperCase());
        }

        JCheckBox chkActive = new JCheckBox("Status Akun Aktif", !isEdit || existing.isActive());
        chkActive.setOpaque(false);

        form.add(new JLabel("Nama Lengkap:"));
        form.add(txtNama, "height 34!");
        form.add(new JLabel("Username:"));
        form.add(txtUsername, "height 34!");
        form.add(new JLabel("Password:"));
        form.add(txtPassword, "height 34!");
        form.add(new JLabel("Role / Peran:"));
        form.add(cmbRole, "height 34!");
        form.add(new JLabel("Status:"));
        form.add(chkActive);

        JPanel actions = new JPanel(new MigLayout("insets 10 0 0 0, gap 8, align right"));
        actions.setOpaque(false);
        JButton btnBatal = ThemeConfig.createOutlineButton("Batal", 8);
        btnBatal.addActionListener(e -> dialog.dispose());

        JButton btnSimpan = ThemeConfig.createPrimaryCobaltButton("Simpan Akun", 8);
        btnSimpan.addActionListener(e -> {
            KaryawanAccount payload = new KaryawanAccount();
            if (isEdit) {
                payload.setId(existing.getId());
            }
            try {
                payload.setNama(txtNama.getText());
                payload.setUsername(txtUsername.getText());
                payload.setPassword(new String(txtPassword.getPassword()));
                payload.setRole((String) cmbRole.getSelectedItem());
                payload.setActive(chkActive.isSelected());
            } catch (IllegalArgumentException ex) {
                JOptionPane.showMessageDialog(dialog, ex.getMessage(), "Input Tidak Valid", JOptionPane.WARNING_MESSAGE);
                return;
            }

            controller.saveUser(
                    payload,
                    isEdit,
                    saved -> {
                        dialog.dispose();
                        reloadData();
                    },
                    err -> JOptionPane.showMessageDialog(dialog, err, "Validasi Gagal", JOptionPane.ERROR_MESSAGE));
        });

        actions.add(btnBatal);
        actions.add(btnSimpan);
        form.add(actions, "span 2, growx");

        dialog.setContentPane(form);
        dialog.setVisible(true);
    }

    private void rebuildRoleButtons(boolean grid2x2) {
        roleButtonsPanel.removeAll();
        if (grid2x2) {
            roleButtonsPanel.setLayout(new MigLayout("wrap 2, insets 0, gap 6, fillx", "[0:0, grow, fill][0:0, grow, fill]"));
            for (JButton btnRole : roleFilterButtons.values()) {
                roleButtonsPanel.add(btnRole, "growx, height 34!");
            }
        } else {
            roleButtonsPanel.setLayout(new MigLayout("insets 0, gap 6"));
            for (JButton btnRole : roleFilterButtons.values()) {
                roleButtonsPanel.add(btnRole, "height 34!");
            }
        }
        roleButtonsPanel.revalidate();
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

            rebuildRoleButtons(false);
            toolbarPanel.setLayout(new MigLayout("insets 10 14 10 14, gap 10, fillx", "[0:0, grow, fill][][][]", "[]"));
            toolbarPanel.add(txtSearch, "growx, height 34!");
            toolbarPanel.add(roleButtonsPanel);
            toolbarPanel.add(btnEdit, "height 34!");
            toolbarPanel.add(btnHapus, "height 34!");

            tblUsers.setAutoResizeMode(JTable.AUTO_RESIZE_ALL_COLUMNS);
        } else if (!isCompact(category)) {
            headerPanel.setLayout(new MigLayout("wrap 1, insets 0, gapy 8, fillx", "[0:0, grow, fill]"));
            headerPanel.add(headerLeftPanel, "growx");
            headerPanel.add(btnTambah, "alignx left, height 36!");

            rebuildRoleButtons(false);
            toolbarActionPanel.setLayout(new MigLayout("insets 0, gap 8"));
            toolbarActionPanel.add(btnEdit, "height 34!");
            toolbarActionPanel.add(btnHapus, "height 34!");

            toolbarPanel.setLayout(new MigLayout("wrap 2, insets 10 14 10 14, gap 8, fillx", "[0:0, grow, fill][]"));
            toolbarPanel.add(txtSearch, "growx, height 34!");
            toolbarPanel.add(toolbarActionPanel);
            toolbarPanel.add(roleButtonsPanel, "span 2, alignx left");

            tblUsers.setAutoResizeMode(JTable.AUTO_RESIZE_OFF);
        } else {
            headerPanel.setLayout(new MigLayout("wrap 1, insets 0, gapy 8, fillx", "[0:0, grow, fill]"));
            headerPanel.add(headerLeftPanel, "growx");
            headerPanel.add(btnTambah, "growx, height 36!");

            rebuildRoleButtons(true);
            toolbarActionPanel.setLayout(new MigLayout("insets 0, gap 8, fillx", "[0:0, grow, fill][0:0, grow, fill]"));
            toolbarActionPanel.add(btnEdit, "growx, height 34!");
            toolbarActionPanel.add(btnHapus, "growx, height 34!");

            toolbarPanel.setLayout(new MigLayout("wrap 1, insets 10 12 10 12, gapy 8, fillx", "[0:0, grow, fill]"));
            toolbarPanel.add(txtSearch, "growx, height 34!");
            toolbarPanel.add(roleButtonsPanel, "growx");
            toolbarPanel.add(toolbarActionPanel, "growx");

            tblUsers.setAutoResizeMode(JTable.AUTO_RESIZE_OFF);
        }

        configureUsersTableColumns();
        tblUsers.revalidate();
        tblUsers.repaint();
        headerPanel.revalidate();
        toolbarActionPanel.revalidate();
        toolbarPanel.revalidate();
    }

    /**
     * Renderer pill/badge semantik untuk kolom Status Akun pada tabel Kelola Pengguna.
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
                display = b ? "Aktif" : "Nonaktif";
            } else {
                String raw = value != null ? value.toString().trim() : "";
                display = raw.isEmpty() ? "-" : raw;
                String lower = raw.toLowerCase(Locale.ROOT);
                if ("aktif".equals(lower)
                        || "active".equals(lower)
                        || "true".equals(lower)
                        || "1".equals(lower)) {
                    isAktif = true;
                } else if ("nonaktif".equals(lower)
                        || "non-aktif".equals(lower)
                        || "tidak aktif".equals(lower)
                        || "inactive".equals(lower)
                        || "false".equals(lower)
                        || "0".equals(lower)) {
                    isNonaktif = true;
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
