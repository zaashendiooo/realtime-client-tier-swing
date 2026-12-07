package view.manager;

import com.formdev.flatlaf.FlatClientProperties;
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
import java.awt.RenderingHints;
import java.awt.Window;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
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
import model.manager.KaryawanAccount;
import net.miginfocom.swing.MigLayout;

public class KelolaPenggunaPanel extends JPanel {

    private static final String[] ROLE_FILTERS = {"Semua", "KASIR", "BARISTA", "MANAGER"};

    private final ManagerController controller = new ManagerController();
    private List<KaryawanAccount> currentUsers = new ArrayList<>();
    private final Map<String, JButton> roleFilterButtons = new LinkedHashMap<>();

    private JLabel lblTitle;
    private JTextField txtSearch;
    private String selectedRoleFilter = "Semua";
    private DefaultTableModel tableModel;
    private JTable tblUsers;

    public KelolaPenggunaPanel() {
        setBackground(ThemeConfig.BG_CANVAS);
        setLayout(new MigLayout("wrap 1, insets 20 24 20 24, gapy 14, fill", "[grow, fill]", "[]10[]12[grow, fill]"));

        initHeader();
        initToolbar();
        initTableCard();
        reloadData();
    }

    private void initHeader() {
        JPanel header = new JPanel(new BorderLayout(12, 0));
        header.setOpaque(false);

        JPanel left = new JPanel(new MigLayout("wrap 1, insets 0, gap 2"));
        left.setOpaque(false);

        lblTitle = new JLabel("Kelola Pengguna");
        lblTitle.setFont(ThemeConfig.FONT_TITLE);
        lblTitle.setForeground(ThemeConfig.TEXT_PRIMARY);

        JLabel lblSub = new JLabel("Manajemen akun staf Kasir, Barista, dan Manager serta hak akses RBAC.");
        lblSub.setFont(ThemeConfig.FONT_SUBTITLE);
        lblSub.setForeground(ThemeConfig.TEXT_SECONDARY);

        left.add(lblTitle);
        left.add(lblSub);

        JButton btnTambah = ThemeConfig.createPrimaryCobaltButton("+ Tambah Akun Baru", 10);
        btnTambah.addActionListener(e -> openUserDialog(null));

        header.add(left, BorderLayout.WEST);
        header.add(btnTambah, BorderLayout.EAST);
        add(header, "growx");
    }

    private void initToolbar() {
        RoundedPanel bar = new RoundedPanel(12, ThemeConfig.SURFACE, ThemeConfig.BORDER_SOFT, 1.0f);
        bar.setLayout(new MigLayout("insets 10 14 10 14, gap 10, fillx", "[grow, fill][][][]", "[]"));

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

        JPanel roleButtonsPanel = new JPanel(new MigLayout("insets 0, gap 6"));
        roleButtonsPanel.setOpaque(false);
        for (String role : ROLE_FILTERS) {
            JButton btnRole = new JButton(role);
            btnRole.setFocusPainted(false);
            btnRole.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            btnRole.addActionListener(e -> selectRoleFilter(role));
            roleFilterButtons.put(role, btnRole);
            roleButtonsPanel.add(btnRole, "height 36!");
        }
        updateRoleFilterStyles();

        JButton btnEdit = ThemeConfig.createTerracottaButton("Edit Akun", 8);
        btnEdit.addActionListener(e -> {
            KaryawanAccount selected = getSelectedUser();
            if (selected != null) {
                openUserDialog(selected);
            }
        });

        JButton btnHapus = createDangerButton("Hapus", 8, btnEdit);
        btnHapus.addActionListener(e -> deleteSelectedUser());

        bar.add(txtSearch, "growx");
        bar.add(roleButtonsPanel);
        bar.add(btnEdit);
        bar.add(btnHapus);
        add(bar, "growx");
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

    private JButton createDangerButton(String text, int radius, JButton referenceButton) {
        Color normalBg = new Color(220, 38, 38);
        Color hoverBg = new Color(185, 28, 28);
        JButton btn = new JButton(text) {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(getModel().isRollover() ? hoverBg : normalBg);
                g2.fillRoundRect(0, 0, getWidth(), getHeight(), radius, radius);
                g2.dispose();
                super.paintComponent(g);
            }
        };
        btn.setForeground(Color.WHITE);
        btn.setFocusPainted(false);
        btn.setBorderPainted(false);
        btn.setContentAreaFilled(false);
        btn.setOpaque(false);
        btn.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        if (referenceButton != null) {
            btn.setFont(referenceButton.getFont());
            btn.setMargin(referenceButton.getMargin());
            btn.putClientProperty(FlatClientProperties.STYLE, referenceButton.getClientProperty(FlatClientProperties.STYLE));
            Dimension refPref = referenceButton.getPreferredSize();
            if (refPref != null && refPref.height > 0) {
                btn.setPreferredSize(new Dimension(Math.max(refPref.width, btn.getPreferredSize().width), refPref.height));
            }
        }
        return btn;
    }

    private void initTableCard() {
        RoundedPanel card = new RoundedPanel(14, ThemeConfig.SURFACE, ThemeConfig.BORDER_SOFT, 1.0f);
        card.setLayout(new BorderLayout());
        card.setBorder(new EmptyBorder(12, 14, 12, 14));

        tableModel = new DefaultTableModel(
                new String[]{"ID", "Nama Lengkap", "Username", "Role / Peran", "Status Akun"}, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };

        tblUsers = new JTable(tableModel);
        tblUsers.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        tblUsers.setFillsViewportHeight(true);
        applyAccountStatusRenderer();

        JScrollPane scroll = new JScrollPane(tblUsers);
        scroll.setBorder(null);
        card.add(scroll, BorderLayout.CENTER);
        add(card, "grow");
    }

    private void applyAccountStatusRenderer() {
        tblUsers.getColumnModel().getColumn(4).setCellRenderer(new DefaultTableCellRenderer() {
            @Override
            public Component getTableCellRendererComponent(
                    JTable tbl, Object value, boolean isSelected, boolean hasFocus, int row, int column) {
                Component c = super.getTableCellRendererComponent(tbl, value, isSelected, hasFocus, row, column);
                String status = value == null ? "" : value.toString().trim().toLowerCase();
                setHorizontalAlignment(SwingConstants.CENTER);

                if (!isSelected) {
                    if ("aktif".equals(status)) {
                        c.setBackground(new Color(220, 252, 231));
                        c.setForeground(new Color(22, 101, 52));
                    } else {
                        c.setBackground(new Color(254, 226, 226));
                        c.setForeground(new Color(153, 27, 27));
                    }
                }
                return c;
            }
        });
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
            KaryawanAccount payload = isEdit ? existing : new KaryawanAccount();
            payload.setNama(txtNama.getText().trim());
            payload.setUsername(txtUsername.getText().trim());
            payload.setPassword(new String(txtPassword.getPassword()));
            payload.setRole((String) cmbRole.getSelectedItem());
            payload.setActive(chkActive.isSelected());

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

    public void applyResponsiveBreakpoint(int windowWidth) {
        lblTitle.setFont(windowWidth < 850 ? ThemeConfig.FONT_TITLE_COMPACT : ThemeConfig.FONT_TITLE);
        setBorder(windowWidth < 850 ? new EmptyBorder(14, 16, 14, 16) : new EmptyBorder(20, 24, 20, 24));
    }
}