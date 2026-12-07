package view.kasir;

import com.formdev.flatlaf.FlatClientProperties;
import common.config.AppConfig;
import common.theme.RoundedPanel;
import common.theme.ThemeConfig;
import controller.kasir.TransaksiController;
import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.function.Consumer;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComboBox;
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
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.TableColumn;
import model.kasir.Transaksi;
import net.miginfocom.swing.MigLayout;
import view.kasir.tablemodel.TransaksiTableModel;

/**
 * Panel Riwayat Transaksi Kasir (Sidebar: Transaksi).
 * Menyediakan filter Nomor Nota, Metode, Rentang Tanggal, JTable bersih,
 * Pagination, dan aksi melihat/mencetak ulang Struk.
 */
public class RiwayatTransaksiPanel extends JPanel {

    private final TransaksiController controller;
    private final TransaksiTableModel tableModel;

    private JLabel lblTitle;
    private JTextField txtNoNota;
    private JComboBox<String> cmbMetode;
    private JTextField txtDariTanggal;
    private JTextField txtSampaiTanggal;

    private JTable tblTransaksi;
    private JLabel lblTotalCount;
    private JButton btnPrev;
    private JLabel lblPageInfo;
    private JButton btnNext;
    private Consumer<Boolean> serverStatusListener;

    public RiwayatTransaksiPanel(TransaksiController controller) {
        this.controller = controller;
        this.tableModel = new TransaksiTableModel();

        setBackground(ThemeConfig.BG_CANVAS);
        setLayout(new MigLayout("wrap 1, insets 20 24 20 24, gapy 16, fill", "[grow, fill]", "[]12[grow, fill]"));

        initHeader();
        initMainCard();
        refreshTableAndFooter();
        if (AppConfig.USE_MOCK_DATA) {
            reloadData();
        }
    }

    public void setServerStatusListener(Consumer<Boolean> listener) {
        this.serverStatusListener = listener;
    }

    private void initHeader() {
        JPanel header = new JPanel(new MigLayout("wrap 1, insets 0, gap 2"));
        header.setOpaque(false);

        lblTitle = new JLabel("Riwayat Transaksi");
        lblTitle.setFont(ThemeConfig.FONT_TITLE);
        lblTitle.setForeground(ThemeConfig.TEXT_PRIMARY);

        JLabel lblSubtitle = new JLabel("Cari nota dan cetak kembali struk pembelian.");
        lblSubtitle.setFont(ThemeConfig.FONT_SUBTITLE);
        lblSubtitle.setForeground(ThemeConfig.TEXT_SECONDARY);

        header.add(lblTitle);
        header.add(lblSubtitle);
        add(header);
    }

    private void initMainCard() {
        RoundedPanel card = new RoundedPanel(14, ThemeConfig.SURFACE, ThemeConfig.BORDER_SOFT, 1.0f);
        card.setLayout(new MigLayout("wrap 1, insets 18, gapy 14, fill", "[grow, fill]", "[]10[grow, fill]10[]"));

        // Baris Filter
        JPanel filterBar = new JPanel(new MigLayout("wrap 6, insets 0, gap 10, fillx", "[grow, fill][130!][135!][135!][100!][90!]"));
        filterBar.setOpaque(false);

        txtNoNota = new JTextField();
        txtNoNota.setPreferredSize(new Dimension(160, 38));
        txtNoNota.putClientProperty(FlatClientProperties.PLACEHOLDER_TEXT, "TRX-...");

        cmbMetode = new JComboBox<>(new String[]{"Semua", "Tunai", "QRIS"});
        cmbMetode.setPreferredSize(new Dimension(130, 38));

        txtDariTanggal = new JTextField();
        txtDariTanggal.setPreferredSize(new Dimension(135, 38));
        txtDariTanggal.putClientProperty(FlatClientProperties.PLACEHOLDER_TEXT, "dd/MM/yyyy");

        txtSampaiTanggal = new JTextField();
        txtSampaiTanggal.setPreferredSize(new Dimension(135, 38));
        txtSampaiTanggal.putClientProperty(FlatClientProperties.PLACEHOLDER_TEXT, "dd/MM/yyyy");

        JButton btnTerapkan = ThemeConfig.createTerracottaButton("Terapkan", 10);
        btnTerapkan.setPreferredSize(new Dimension(100, 38));
        btnTerapkan.addActionListener(e -> applyFilters());

        JButton btnReset = ThemeConfig.createOutlineButton("Reset", 10);
        btnReset.setPreferredSize(new Dimension(90, 38));
        btnReset.addActionListener(e -> resetFilters());

        filterBar.add(createFieldBox("Nomor nota", txtNoNota));
        filterBar.add(createFieldBox("Metode", cmbMetode));
        filterBar.add(createFieldBox("Dari tanggal", txtDariTanggal));
        filterBar.add(createFieldBox("Sampai tanggal", txtSampaiTanggal));
        filterBar.add(wrapBottomAligned(btnTerapkan));
        filterBar.add(wrapBottomAligned(btnReset));
        card.add(filterBar, "growx");

        // Tabel Transaksi
        tblTransaksi = new JTable(tableModel);
        tblTransaksi.setFont(ThemeConfig.FONT_BODY);
        tblTransaksi.setRowHeight(42);
        tblTransaksi.setShowVerticalLines(false);
        tblTransaksi.setShowHorizontalLines(true);
        tblTransaksi.setGridColor(ThemeConfig.BORDER_SOFT);
        tblTransaksi.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        tblTransaksi.setSelectionBackground(ThemeConfig.PRIMARY_SAND_HOVER);
        tblTransaksi.setSelectionForeground(ThemeConfig.TEXT_PRIMARY);
        tblTransaksi.getTableHeader().setReorderingAllowed(false);
        tblTransaksi.getTableHeader().setPreferredSize(new Dimension(0, 38));
        tblTransaksi.getTableHeader().setBorder(BorderFactory.createMatteBorder(0, 0, 1, 0, ThemeConfig.BORDER_SOFT));

        configureColumnsAndRenderers();

        tblTransaksi.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                int row = tblTransaksi.rowAtPoint(e.getPoint());
                int col = tblTransaksi.columnAtPoint(e.getPoint());
                if (row >= 0 && (col == 6 || e.getClickCount() == 2)) {
                    Transaksi selected = tableModel.getTransaksiAt(row);
                    if (selected != null) {
                        new StrukDialog(SwingUtilities.getWindowAncestor(RiwayatTransaksiPanel.this), selected).setVisible(true);
                    }
                }
            }
        });
        tblTransaksi.addMouseMotionListener(new MouseAdapter() {
            @Override
            public void mouseMoved(MouseEvent e) {
                int col = tblTransaksi.columnAtPoint(e.getPoint());
                tblTransaksi.setCursor(col == 6
                        ? Cursor.getPredefinedCursor(Cursor.HAND_CURSOR)
                        : Cursor.getDefaultCursor());
            }
        });

        JScrollPane tableScroll = new JScrollPane(tblTransaksi);
        tableScroll.setBorder(BorderFactory.createLineBorder(ThemeConfig.BORDER_SOFT, 1));
        tableScroll.getViewport().setBackground(ThemeConfig.SURFACE);
        card.add(tableScroll, "grow");

        // Footer Pagination
        JPanel footer = new JPanel(new BorderLayout());
        footer.setOpaque(false);

        lblTotalCount = new JLabel("0 transaksi");
        lblTotalCount.setFont(ThemeConfig.FONT_BODY);
        lblTotalCount.setForeground(ThemeConfig.TEXT_SECONDARY);

        JPanel pagination = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        pagination.setOpaque(false);

        btnPrev = ThemeConfig.createOutlineButton("Sebelumnya", 8);
        btnPrev.setPreferredSize(new Dimension(112, 34));
        btnPrev.addActionListener(e -> {
            if (controller.canPrevPage()) {
                controller.prevPage();
                reloadData();
            }
        });

        lblPageInfo = new JLabel("1 / 1", SwingConstants.CENTER);
        lblPageInfo.setFont(ThemeConfig.FONT_BODY_BOLD);
        lblPageInfo.setForeground(ThemeConfig.TEXT_PRIMARY);
        lblPageInfo.setMinimumSize(new Dimension(72, 34));
        lblPageInfo.setBorder(new EmptyBorder(0, 8, 0, 8));

        btnNext = ThemeConfig.createOutlineButton("Berikutnya", 8);
        btnNext.setPreferredSize(new Dimension(112, 34));
        btnNext.addActionListener(e -> {
            if (controller.canNextPage()) {
                controller.nextPage();
                reloadData();
            }
        });

        pagination.add(btnPrev);
        pagination.add(lblPageInfo);
        pagination.add(btnNext);

        footer.add(lblTotalCount, BorderLayout.WEST);
        footer.add(pagination, BorderLayout.EAST);
        card.add(footer, "growx");

        add(card, "grow");
    }

    private JPanel createFieldBox(String label, Component field) {
        JPanel box = new JPanel(new MigLayout("wrap 1, insets 0, gap 4, fillx", "[grow, fill]"));
        box.setOpaque(false);
        JLabel lbl = new JLabel(label);
        lbl.setFont(ThemeConfig.FONT_META_BOLD);
        lbl.setForeground(ThemeConfig.TEXT_SECONDARY);
        box.add(lbl);
        box.add(field);
        return box;
    }

    private JPanel wrapBottomAligned(JButton button) {
        JPanel box = new JPanel(new MigLayout("wrap 1, insets 0, gap 4, fillx", "[grow, fill]"));
        box.setOpaque(false);
        JLabel spacer = new JLabel(" ");
        spacer.setFont(ThemeConfig.FONT_META_BOLD);
        box.add(spacer);
        box.add(button);
        return box;
    }

    private void configureColumnsAndRenderers() {
        DefaultTableCellRenderer standardRenderer = new DefaultTableCellRenderer() {
            @Override
            public Component getTableCellRendererComponent(
                    JTable table, Object value, boolean isSelected, boolean hasFocus, int row, int column) {
                JLabel lbl = (JLabel) super.getTableCellRendererComponent(table, value, isSelected, hasFocus, row, column);
                lbl.setBorder(new EmptyBorder(0, 12, 0, 12));
                if (column == 5) {
                    lbl.setHorizontalAlignment(SwingConstants.RIGHT);
                    lbl.setFont(ThemeConfig.FONT_BODY_BOLD);
                    lbl.setForeground(ThemeConfig.SECONDARY_TERRA);
                } else if (column == 0) {
                    lbl.setHorizontalAlignment(SwingConstants.LEFT);
                    lbl.setFont(ThemeConfig.FONT_BODY_BOLD);
                    lbl.setForeground(ThemeConfig.TEXT_PRIMARY);
                } else {
                    lbl.setHorizontalAlignment(SwingConstants.LEFT);
                    lbl.setFont(ThemeConfig.FONT_BODY);
                    lbl.setForeground(ThemeConfig.TEXT_PRIMARY);
                }
                if (!isSelected) {
                    lbl.setBackground(ThemeConfig.SURFACE);
                }
                return lbl;
            }
        };

        for (int i = 0; i < 6; i++) {
            tblTransaksi.getColumnModel().getColumn(i).setCellRenderer(standardRenderer);
        }

        // Status column renderer (kolom 4)
        tblTransaksi.getColumnModel().getColumn(4).setCellRenderer(new DefaultTableCellRenderer() {
            @Override
            public Component getTableCellRendererComponent(
                    JTable table, Object value, boolean isSelected, boolean hasFocus, int row, int column) {
                JLabel lbl = (JLabel) super.getTableCellRendererComponent(table, value, isSelected, hasFocus, row, column);
                lbl.setBorder(new EmptyBorder(0, 12, 0, 12));
                lbl.setFont(ThemeConfig.FONT_META_BOLD);
                String status = value != null ? value.toString() : "";
                if ("Selesai".equalsIgnoreCase(status)) {
                    lbl.setForeground(ThemeConfig.SUCCESS);
                } else if ("Siap Diambil".equalsIgnoreCase(status)) {
                    lbl.setForeground(ThemeConfig.ACCENT_COBALT);
                } else {
                    lbl.setForeground(ThemeConfig.WARNING);
                }
                if (!isSelected) {
                    lbl.setBackground(ThemeConfig.SURFACE);
                }
                return lbl;
            }
        });

        // Action Struk button renderer (kolom 6)
        TableColumn actionCol = tblTransaksi.getColumnModel().getColumn(6);
        actionCol.setMinWidth(95);
        actionCol.setMaxWidth(110);
        actionCol.setCellRenderer((table, value, isSelected, hasFocus, row, column) -> {
            JPanel cell = new JPanel(new FlowLayout(FlowLayout.CENTER, 0, 6));
            cell.setBackground(isSelected ? ThemeConfig.PRIMARY_SAND_HOVER : ThemeConfig.SURFACE);
            RoundedPanel btnPill = new RoundedPanel(8, ThemeConfig.PRIMARY_SAND_TINT, ThemeConfig.PRIMARY_SAND, 1f);
            btnPill.setLayout(new FlowLayout(FlowLayout.CENTER, 12, 3));
            JLabel lbl = new JLabel("Struk");
            lbl.setFont(ThemeConfig.FONT_META_BOLD);
            lbl.setForeground(ThemeConfig.SECONDARY_TERRA);
            btnPill.add(lbl);
            cell.add(btnPill);
            return cell;
        });

        tblTransaksi.getColumnModel().getColumn(0).setPreferredWidth(155);
        tblTransaksi.getColumnModel().getColumn(1).setPreferredWidth(145);
        tblTransaksi.getColumnModel().getColumn(2).setPreferredWidth(160);
        tblTransaksi.getColumnModel().getColumn(3).setPreferredWidth(75);
        tblTransaksi.getColumnModel().getColumn(4).setPreferredWidth(110);
        tblTransaksi.getColumnModel().getColumn(5).setPreferredWidth(110);
    }

    public void applyResponsiveBreakpoint(int windowWidth) {
        if (windowWidth < 850) {
            lblTitle.setFont(ThemeConfig.FONT_TITLE_COMPACT);
            setBorder(new EmptyBorder(14, 16, 14, 16));
        } else {
            lblTitle.setFont(ThemeConfig.FONT_TITLE);
            setBorder(new EmptyBorder(20, 24, 20, 24));
        }
    }

    public void reloadData() {
        btnPrev.setEnabled(false);
        btnNext.setEnabled(false);
        controller.loadTransaksi(
                () -> {
                    if (serverStatusListener != null) {
                        serverStatusListener.accept(Boolean.TRUE);
                    }
                    refreshTableAndFooter();
                },
                err -> {
                    if (serverStatusListener != null) {
                        serverStatusListener.accept(Boolean.FALSE);
                    }
                    refreshTableAndFooter();
                    Object[] options = {"Coba Hubungkan Ulang", "Tutup"};
                    int choice = JOptionPane.showOptionDialog(
                            SwingUtilities.getWindowAncestor(this),
                            err + "\n\nTips: Pastikan MySQL aktif dan server PHP berjalan di port 8000 (php -S localhost:8000 -t public public/router.php).",
                            "Gagal Memuat Transaksi",
                            JOptionPane.YES_NO_OPTION,
                            JOptionPane.ERROR_MESSAGE,
                            null,
                            options,
                            options[0]);
                    if (choice == 0) {
                        SwingUtilities.invokeLater(this::reloadData);
                    }
                });
    }

    /**
     * Memuat ulang riwayat transaksi secara senyap tanpa pop-up (dipicu event WebSocket).
     */
    public void reloadDataSilently() {
        controller.loadTransaksi(
                () -> {
                    if (serverStatusListener != null) {
                        serverStatusListener.accept(Boolean.TRUE);
                    }
                    refreshTableAndFooter();
                },
                err -> System.err.println("Silent transaksi sync failed: " + err));
    }

    private void applyFilters() {
        try {
            controller.applyFilter(
                    txtNoNota.getText(),
                    (String) cmbMetode.getSelectedItem(),
                    txtDariTanggal.getText(),
                    txtSampaiTanggal.getText());
            reloadData();
        } catch (IllegalArgumentException ex) {
            JOptionPane.showMessageDialog(
                    SwingUtilities.getWindowAncestor(this),
                    ex.getMessage(),
                    "Filter Tidak Valid",
                    JOptionPane.WARNING_MESSAGE);
        }
    }

    private void resetFilters() {
        txtNoNota.setText("");
        cmbMetode.setSelectedIndex(0);
        txtDariTanggal.setText("");
        txtSampaiTanggal.setText("");
        controller.resetFilter();
        reloadData();
    }

    private void refreshTableAndFooter() {
        tableModel.setRows(controller.getCurrentPageItems());
        lblTotalCount.setText(controller.getFormattedTotalCountText());
        lblPageInfo.setText(controller.getPageInfoText());
        btnPrev.setEnabled(controller.canPrevPage());
        btnNext.setEnabled(controller.canNextPage());
    }
}
