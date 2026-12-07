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
import javax.swing.JProgressBar;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.ListSelectionModel;
import javax.swing.SwingConstants;
import javax.swing.SwingUtilities;
import javax.swing.Timer;
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.TableColumn;
import model.kasir.Transaksi;
import net.miginfocom.swing.MigLayout;
import view.kasir.tablemodel.TransaksiTableModel;

/**
 * Panel Riwayat Transaksi Kasir (Sidebar: Transaksi).
 * Menyediakan filter Nomor Nota, Metode, Rentang Tanggal, JTable bersih,
 * indikator animasi loading + status "● Ready", Pagination, dan aksi cetak ulang Struk.
 */
public class RiwayatTransaksiPanel extends JPanel {

    private static final String[] SPINNER_FRAMES = {"◐", "◓", "◑", "◒"};
    private static final String[] DOT_FRAMES = {".", "..", "..."};

    private final TransaksiController controller;
    private final TransaksiTableModel tableModel;

    private JLabel lblTitle;
    private JTextField txtNoNota;
    private JComboBox<String> cmbMetode;
    private JTextField txtDariTanggal;
    private JTextField txtSampaiTanggal;
    private JButton btnTerapkan;
    private JButton btnReset;

    private JTable tblTransaksi;
    private JProgressBar loadingProgressBar;
    private JLabel lblStatusAndTotal;
    private JButton btnPrev;
    private JLabel lblPageInfo;
    private JButton btnNext;
    private Consumer<Boolean> serverStatusListener;

    private Timer loadingAnimTimer;
    private boolean isLoading = false;
    private String baseLoadingMessage = "Sedang memuat data transaksi";
    private int animTick = 0;

    public RiwayatTransaksiPanel(TransaksiController controller) {
        this.controller = controller;
        this.tableModel = new TransaksiTableModel();

        setBackground(ThemeConfig.BG_CANVAS);
        setLayout(new MigLayout("wrap 1, insets 20 24 20 24, gapy 16, fill", "[grow, fill]", "[]12[grow, fill]"));

        initHeader();
        initMainCard();
        initLoadingTimer();
        if (AppConfig.USE_MOCK_DATA) {
            reloadData();
        }
    }

    public void setServerStatusListener(Consumer<Boolean> listener) {
        this.serverStatusListener = listener;
    }

    private void initLoadingTimer() {
        loadingAnimTimer = new Timer(130, e -> {
            if (!isLoading) {
                return;
            }
            String spinner = SPINNER_FRAMES[animTick % SPINNER_FRAMES.length];
            String dots = DOT_FRAMES[animTick % DOT_FRAMES.length];
            lblStatusAndTotal.setText(spinner + " " + baseLoadingMessage + dots);
            animTick++;
        });
    }

    @Override
    public void removeNotify() {
        if (loadingAnimTimer != null && loadingAnimTimer.isRunning()) {
            loadingAnimTimer.stop();
        }
        super.removeNotify();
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

        btnTerapkan = ThemeConfig.createTerracottaButton("Terapkan", 10);
        btnTerapkan.setPreferredSize(new Dimension(100, 38));
        btnTerapkan.addActionListener(e -> applyFilters());

        btnReset = ThemeConfig.createOutlineButton("Reset", 10);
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

        // Footer Status Loading/Ready + Pagination
        JPanel footer = new JPanel(new BorderLayout(16, 0));
        footer.setOpaque(false);

        JPanel statusPanel = new JPanel(new MigLayout("insets 0, gapx 10, hidemode 3, aligny center", "[][]", "[34!, center]"));
        statusPanel.setOpaque(false);

        loadingProgressBar = new JProgressBar();
        loadingProgressBar.setIndeterminate(false);
        loadingProgressBar.setPreferredSize(new Dimension(90, 6));
        loadingProgressBar.setMinimumSize(new Dimension(90, 6));
        loadingProgressBar.setMaximumSize(new Dimension(90, 6));
        loadingProgressBar.setForeground(ThemeConfig.ACCENT_COBALT);
        loadingProgressBar.setBackground(ThemeConfig.ACCENT_COBALT_SOFT);
        loadingProgressBar.setBorderPainted(false);
        loadingProgressBar.setVisible(false);

        lblStatusAndTotal = new JLabel(" ");
        lblStatusAndTotal.setFont(ThemeConfig.FONT_BODY_BOLD);
        lblStatusAndTotal.setForeground(ThemeConfig.TEXT_PRIMARY);

        statusPanel.add(loadingProgressBar);
        statusPanel.add(lblStatusAndTotal);

        JPanel pagination = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        pagination.setOpaque(false);

        btnPrev = ThemeConfig.createOutlineButton("Sebelumnya", 8);
        btnPrev.setPreferredSize(new Dimension(112, 34));
        btnPrev.addActionListener(e -> {
            if (!isLoading && controller.canPrevPage()) {
                controller.prevPage();
                reloadData("Sedang memuat halaman sebelumnya...");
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
            if (!isLoading && controller.canNextPage()) {
                controller.nextPage();
                reloadData("Sedang memuat halaman berikutnya...");
            }
        });

        pagination.add(btnPrev);
        pagination.add(lblPageInfo);
        pagination.add(btnNext);

        footer.add(statusPanel, BorderLayout.WEST);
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
        reloadData("Sedang memuat data transaksi...");
    }

    public void reloadData(String customLoadingMessage) {
        setLoadingState(true, customLoadingMessage);
        controller.loadTransaksi(
                () -> {
                    if (serverStatusListener != null) {
                        serverStatusListener.accept(Boolean.TRUE);
                    }
                    refreshTableRowsAndPages();
                    setLoadingState(false, null);
                },
                err -> {
                    if (serverStatusListener != null) {
                        serverStatusListener.accept(Boolean.FALSE);
                    }
                    refreshTableRowsAndPages();
                    setLoadingState(false, "Gagal memuat data");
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
                    refreshTableRowsAndPages();
                    if (!isLoading) {
                        setLoadingState(false, null);
                    }
                },
                err -> System.err.println("Silent transaksi sync failed: " + err));
    }

    private void setLoadingState(boolean loading, String customMessage) {
        if (loading) {
            isLoading = true;
            baseLoadingMessage = (customMessage != null && !customMessage.isBlank())
                    ? customMessage.replaceAll("\\.+$", "").trim()
                    : "Sedang memuat data transaksi";
            animTick = 1;

            // Sembunyikan total transaksi lama saat proses loading berjalan
            lblStatusAndTotal.setForeground(ThemeConfig.ACCENT_COBALT);
            lblStatusAndTotal.setText("◐ " + baseLoadingMessage + "...");

            loadingProgressBar.setVisible(true);
            loadingProgressBar.setIndeterminate(true);
            if (loadingAnimTimer != null && !loadingAnimTimer.isRunning()) {
                loadingAnimTimer.start();
            }

            btnPrev.setEnabled(false);
            btnNext.setEnabled(false);
            btnTerapkan.setEnabled(false);
            btnReset.setEnabled(false);
            setCursor(Cursor.getPredefinedCursor(Cursor.WAIT_CURSOR));
        } else {
            isLoading = false;
            if (loadingAnimTimer != null && loadingAnimTimer.isRunning()) {
                loadingAnimTimer.stop();
            }
            loadingProgressBar.setIndeterminate(false);
            loadingProgressBar.setVisible(false);
            setCursor(Cursor.getDefaultCursor());

            btnTerapkan.setEnabled(true);
            btnReset.setEnabled(true);
            btnPrev.setEnabled(controller.canPrevPage());
            btnNext.setEnabled(controller.canNextPage());

            if (customMessage != null && !customMessage.isBlank()) {
                lblStatusAndTotal.setForeground(ThemeConfig.DANGER);
                lblStatusAndTotal.setText("● " + customMessage);
            } else {
                lblStatusAndTotal.setForeground(ThemeConfig.TEXT_PRIMARY);
                lblStatusAndTotal.setText("<html><span style='color:#1E7E34;'>&#9679; Ready</span>"
                        + "<span style='color:#6E655F;'>&nbsp;&nbsp;&bull;&nbsp;&nbsp;</span>"
                        + "<span style='color:#1E1B18;'>" + controller.getFormattedTotalCountText() + "</span></html>");
            }
        }
        revalidate();
        repaint();
    }

    private void applyFilters() {
        try {
            controller.applyFilter(
                    txtNoNota.getText(),
                    (String) cmbMetode.getSelectedItem(),
                    txtDariTanggal.getText(),
                    txtSampaiTanggal.getText());
            reloadData("Sedang memuat data transaksi...");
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
        reloadData("Sedang memuat data transaksi...");
    }

    private void refreshTableRowsAndPages() {
        tableModel.setRows(controller.getCurrentPageItems());
        lblPageInfo.setText(controller.getPageInfoText());
    }

    // ==================== GETTERS UNTUK VERIFIKASI OTOMATIS ====================

    public boolean isLoadingState() {
        return isLoading;
    }

    public boolean isProgressBarVisible() {
        return loadingProgressBar != null && loadingProgressBar.isVisible();
    }

    public String getStatusAndTotalText() {
        return lblStatusAndTotal != null ? lblStatusAndTotal.getText() : "";
    }
}
