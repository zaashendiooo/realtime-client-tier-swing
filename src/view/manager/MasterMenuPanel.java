package view.manager;

import com.formdev.flatlaf.FlatClientProperties;
import common.theme.RoundedPanel;
import common.theme.ThemeConfig;
import controller.manager.ManagerController;
import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.Window;
import java.util.ArrayList;
import java.util.List;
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
import javax.swing.SwingUtilities;
import javax.swing.border.EmptyBorder;
import javax.swing.event.DocumentListener;
import javax.swing.table.DefaultTableModel;
import model.kasir.MenuItem;
import net.miginfocom.swing.MigLayout;
import java.awt.Color;
import java.awt.Cursor;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;

public class MasterMenuPanel extends JPanel {

    private final ManagerController controller = new ManagerController();
    private List<MenuItem> currentMenus = new ArrayList<>();

    private JLabel lblTitle;
    private JTextField txtSearch;
    private JComboBox<String> cmbKategoriFilter;
    private DefaultTableModel tableModel;
    private JTable tblMenu;

    public MasterMenuPanel() {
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

        lblTitle = new JLabel("Produk & Menu");
        lblTitle.setFont(ThemeConfig.FONT_TITLE);
        lblTitle.setForeground(ThemeConfig.TEXT_PRIMARY);

        JLabel lblSub = new JLabel("Kelola katalog menu Kopi Kenangan, kategori, dan daftar harga (stok dikelola oleh Barista).");
        lblSub.setFont(ThemeConfig.FONT_SUBTITLE);
        lblSub.setForeground(ThemeConfig.TEXT_SECONDARY);

        left.add(lblTitle);
        left.add(lblSub);

        JButton btnTambah = ThemeConfig.createPrimaryCobaltButton("+ Tambah Menu Baru", 10);
        btnTambah.addActionListener(e -> openMenuDialog(null));

        header.add(left, BorderLayout.WEST);
        header.add(btnTambah, BorderLayout.EAST);
        add(header, "growx");
    }

    private void initToolbar() {
        RoundedPanel bar = new RoundedPanel(12, ThemeConfig.SURFACE, ThemeConfig.BORDER_SOFT, 1.0f);
        bar.setLayout(new MigLayout("insets 10 14 10 14, gap 10, fillx", "[grow, fill][170!][][]", "[]"));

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

        JButton btnEdit = ThemeConfig.createTerracottaButton("Edit Terpilih", 8);
        btnEdit.addActionListener(e -> {
            MenuItem selected = getSelectedMenu();
            if (selected != null) {
                openMenuDialog(selected);
            }
        });

        JButton btnHapus = createDangerButton("Hapus", 8, btnEdit);
        btnHapus.addActionListener(e -> {
            MenuItem selected = getSelectedMenu();
            if (selected != null) {
                deleteSelectedMenu();
            }
        });

        bar.add(txtSearch, "growx");
        bar.add(cmbKategoriFilter, "w 170!");
        bar.add(btnEdit);
        bar.add(btnHapus);

        add(bar, "growx");
    }

    private JButton createDangerButton(String text, int radius, JButton referenceButton) {
        java.awt.Color normalBg = new java.awt.Color(220, 38, 38);
        java.awt.Color hoverBg = new java.awt.Color(185, 28, 28);
        JButton btn = new JButton(text) {
            @Override
            protected void paintComponent(java.awt.Graphics g) {
                java.awt.Graphics2D g2 = (java.awt.Graphics2D) g.create();
                g2.setRenderingHint(java.awt.RenderingHints.KEY_ANTIALIASING, java.awt.RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(getModel().isRollover() ? hoverBg : normalBg);
                g2.fillRoundRect(0, 0, getWidth(), getHeight(), radius, radius);
                g2.dispose();
                super.paintComponent(g);
            }
        };
        btn.setForeground(java.awt.Color.WHITE);
        btn.setFocusPainted(false);
        btn.setBorderPainted(false);
        btn.setContentAreaFilled(false);
        btn.setOpaque(false);
        btn.setCursor(java.awt.Cursor.getPredefinedCursor(java.awt.Cursor.HAND_CURSOR));
        if (referenceButton != null) {
            btn.setFont(referenceButton.getFont());
            btn.setMargin(referenceButton.getMargin());
            btn.putClientProperty(FlatClientProperties.STYLE, referenceButton.getClientProperty(FlatClientProperties.STYLE));
            java.awt.Dimension refPref = referenceButton.getPreferredSize();
            if (refPref != null && refPref.height > 0) {
                btn.setPreferredSize(new java.awt.Dimension(Math.max(refPref.width, btn.getPreferredSize().width), refPref.height));
            }
        }
        return btn;
    }

    private void initTableCard() {
        RoundedPanel card = new RoundedPanel(14, ThemeConfig.SURFACE, ThemeConfig.BORDER_SOFT, 1.0f);
        card.setLayout(new BorderLayout());
        card.setBorder(new EmptyBorder(12, 14, 12, 14));

        tableModel = new DefaultTableModel(
                new String[]{"Kode Menu", "Nama Menu", "Kategori", "Harga Regular", "Harga Large", "Status", "Deskripsi"}, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
            
            
        };

        

        tblMenu = new JTable(tableModel);
        applyStatusCellRenderer(tblMenu, 5);
        tblMenu.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        tblMenu.setFillsViewportHeight(true);

        JScrollPane scroll = new JScrollPane(tblMenu);
        scroll.setBorder(null);
        card.add(scroll, BorderLayout.CENTER);
        add(card, "grow");
    }

    private void applyStatusCellRenderer(JTable table, int statusColumnIndex) {
        if (table == null || statusColumnIndex < 0 || statusColumnIndex >= table.getColumnModel().getColumnCount()) {
            return;
        }
        table.getColumnModel().getColumn(statusColumnIndex).setCellRenderer(new javax.swing.table.DefaultTableCellRenderer() {
            @Override
            public java.awt.Component getTableCellRendererComponent(
                    JTable tbl, Object value, boolean isSelected, boolean hasFocus, int row, int column) {
                java.awt.Component c = super.getTableCellRendererComponent(tbl, value, isSelected, hasFocus, row, column);
                setOpaque(true);
                setHorizontalAlignment(javax.swing.SwingConstants.CENTER);

                boolean isAktif = false;
                boolean isNonaktif = false;

                if (value instanceof Boolean b) {
                    isAktif = b;
                    isNonaktif = !b;
                } else {
                    String text = value == null ? "" : value.toString().trim().toLowerCase();
                    if (text.contains("nonaktif")
                            || text.contains("non-aktif")
                            || text.contains("tidak aktif")
                            || text.equals("inactive")
                            || text.equals("false")
                            || text.equals("0")) {
                        isNonaktif = true;
                    } else if (text.contains("tersedia")
                            || text.contains("aktif")
                            || text.contains("active")
                            || text.equals("true")
                            || text.equals("1")) {
                        isAktif = true;
                    }
                }

                if (!isSelected) {
                    if (isAktif) {
                        c.setBackground(new java.awt.Color(220, 252, 231));
                        c.setForeground(new java.awt.Color(22, 101, 52));
                    } else if (isNonaktif) {
                        c.setBackground(new java.awt.Color(254, 226, 226));
                        c.setForeground(new java.awt.Color(153, 27, 27));
                    } else {
                        c.setBackground(tbl.getBackground());
                        c.setForeground(tbl.getForeground());
                    }
                }
                return c;
            }
        });
    }

    public void reloadData() {
        String kat = (String) cmbKategoriFilter.getSelectedItem();
        String kw = txtSearch.getText();
        controller.loadMenus(
                kat,
                kw,
                menus -> {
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
                },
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
                menus -> {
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
                },
                err -> System.err.println("Silent master menu sync failed: " + err));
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

    public void applyResponsiveBreakpoint(int windowWidth) {
        lblTitle.setFont(windowWidth < 850 ? ThemeConfig.FONT_TITLE_COMPACT : ThemeConfig.FONT_TITLE);
        setBorder(windowWidth < 850 ? new EmptyBorder(14, 16, 14, 16) : new EmptyBorder(20, 24, 20, 24));
    }
}