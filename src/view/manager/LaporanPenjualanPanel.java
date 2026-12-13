package view.manager;

import com.google.gson.JsonObject;
import common.component.DatePickerField;
import common.export.CsvReportExporter;
import common.export.PdfReportExporter;
import common.export.ReportExporter;
import common.export.ReportRowMapper;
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
import java.awt.geom.RoundRectangle2D;
import java.io.File;
import java.time.LocalDate;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JFileChooser;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.SwingConstants;
import javax.swing.SwingUtilities;
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;
import javax.swing.table.TableCellRenderer;
import javax.swing.table.TableColumn;
import model.manager.LaporanResult;
import net.miginfocom.swing.MigLayout;

public class LaporanPenjualanPanel extends BaseManagerPanel {

    private static final String[] REPORT_OPTIONS = {
            "Laporan Rincian Transaksi Penjualan",
            "Laporan Rekapitulasi Omzet Harian",
            "Laporan Penjualan per Menu & Kategori",
            "Laporan Performa Kasir & Metode Bayar"
    };

    private static final String[] REPORT_KEYS = { "transaksi", "harian", "menu", "kasir" };

    private final ReportExporter csvExporter;
    private final ReportExporter pdfExporter;
    private LaporanResult currentReport;

    private JComboBox<String> cmbJenisLaporan;
    private DatePickerField dpStartDate;
    private DatePickerField dpEndDate;
    private JLabel lblReportHeading;
    private DefaultTableModel tableModel;
    private JTable tblReport;
    private JScrollPane reportTableScroll;

    private JPanel headerPanel;
    private JPanel headerLeftPanel;
    private JPanel exportButtonsPanel;
    private JButton btnExportCsv;
    private JButton btnExportPdf;
    private RoundedPanel filterBarPanel;
    private JPanel dateGroupPanel;
    private JLabel lblTanggalDari;
    private JLabel lblSeparator;
    private JButton btnTerapkan;

    public LaporanPenjualanPanel() {
        this(new ManagerController());
    }

    public LaporanPenjualanPanel(ManagerController controller) {
        this(controller, new CsvReportExporter(), new PdfReportExporter());
    }

    public LaporanPenjualanPanel(
            ManagerController controller,
            ReportExporter csvExporter,
            ReportExporter pdfExporter) {
        super(controller);
        this.csvExporter = Objects.requireNonNull(csvExporter, "csvExporter tidak boleh null");
        this.pdfExporter = Objects.requireNonNull(pdfExporter, "pdfExporter tidak boleh null");

        setBackground(ThemeConfig.BG_CANVAS);
        setLayout(new MigLayout("wrap 1, insets 0, gapy 12, fill", "[0:0, grow, fill]", "[]10[]12[grow, fill]"));

        initHeader();
        initFilterBar();
        initPreviewCard();
        applyResponsiveBreakpoint(ResponsiveBreakpoints.DESKTOP_STANDARD_MAX);
        reloadReport();
    }

    private void initHeader() {
        headerPanel = new JPanel();
        headerPanel.setOpaque(false);

        headerLeftPanel = new JPanel(new MigLayout("wrap 1, insets 0, gap 2, fillx", "[0:0, grow, fill]"));
        headerLeftPanel.setOpaque(false);

        lblTitle = new JLabel("Laporan Penjualan");
        lblTitle.setFont(ThemeConfig.FONT_TITLE);
        lblTitle.setForeground(ThemeConfig.TEXT_PRIMARY);

        JLabel lblSub = new JLabel(
                "Pilih 4 jenis laporan analitik Kopi Kenangan dan ekspor ke format PDF atau CSV (Excel).");
        lblSub.setFont(ThemeConfig.FONT_SUBTITLE);
        lblSub.setForeground(ThemeConfig.TEXT_SECONDARY);

        headerLeftPanel.add(lblTitle, "growx, w 0:pref:");
        headerLeftPanel.add(lblSub, "growx, w 0:pref:");

        exportButtonsPanel = new JPanel();
        exportButtonsPanel.setOpaque(false);

        btnExportCsv = ThemeConfig.createOutlineButton("Ekspor CSV (Excel)", 10);
        btnExportCsv.addActionListener(e -> exportReport(csvExporter, "CSV"));

        btnExportPdf = ThemeConfig.createPrimaryCobaltButton("Cetak / Simpan PDF", 10);
        btnExportPdf.addActionListener(e -> exportReport(pdfExporter, "PDF"));

        add(headerPanel, "growx");
    }

    private void initFilterBar() {
        filterBarPanel = new RoundedPanel(12, ThemeConfig.SURFACE, ThemeConfig.BORDER_SOFT, 1.0f);

        cmbJenisLaporan = new JComboBox<>(REPORT_OPTIONS);
        cmbJenisLaporan.addActionListener(e -> reloadReport());

        dateGroupPanel = new JPanel();
        dateGroupPanel.setOpaque(false);

        lblTanggalDari = new JLabel("Tanggal:");
        lblTanggalDari.setFont(ThemeConfig.FONT_BODY_BOLD);
        lblTanggalDari.setForeground(ThemeConfig.TEXT_SECONDARY);

        dpStartDate = new DatePickerField(LocalDate.now().withDayOfMonth(1));
        dpStartDate.addDateChangeListener(this::reloadReport);

        lblSeparator = new JLabel("-");
        lblSeparator.setFont(ThemeConfig.FONT_BODY_BOLD);
        lblSeparator.setForeground(ThemeConfig.TEXT_SECONDARY);

        dpEndDate = new DatePickerField(LocalDate.now());
        dpEndDate.addDateChangeListener(this::reloadReport);

        btnTerapkan = ThemeConfig.createTerracottaButton("Terapkan", 8);
        btnTerapkan.addActionListener(e -> reloadReport());

        add(filterBarPanel, "growx");
    }

    private void initPreviewCard() {
        RoundedPanel card = new RoundedPanel(14, ThemeConfig.SURFACE, ThemeConfig.BORDER_SOFT, 1.0f);
        card.setLayout(new BorderLayout(0, 10));
        card.setBorder(new EmptyBorder(14, 16, 14, 16));

        lblReportHeading = new JLabel("Pratinjau Laporan");
        lblReportHeading.setFont(ThemeConfig.FONT_SECTION);
        lblReportHeading.setForeground(ThemeConfig.TEXT_PRIMARY);
        card.add(lblReportHeading, BorderLayout.NORTH);

        tableModel = new DefaultTableModel() {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
        tblReport = new JTable(tableModel);
        tblReport.setRowHeight(42);
        tblReport.setFillsViewportHeight(true);
        tblReport.getTableHeader().setReorderingAllowed(false);
        centerTableHeader(tblReport);

        reportTableScroll = new JScrollPane(
                tblReport,
                JScrollPane.VERTICAL_SCROLLBAR_AS_NEEDED,
                JScrollPane.HORIZONTAL_SCROLLBAR_AS_NEEDED);
        reportTableScroll.setBorder(null);
        reportTableScroll.setMinimumSize(new Dimension(0, 220));
        reportTableScroll.getVerticalScrollBar().setUnitIncrement(16);
        reportTableScroll.getHorizontalScrollBar().setUnitIncrement(16);
        card.add(reportTableScroll, BorderLayout.CENTER);
        add(card, "grow, hmin 260");
    }

    @Override
    public void refreshData() {
        reloadReport();
    }

    public void reloadReport() {
        int idx = Math.max(0, cmbJenisLaporan.getSelectedIndex());
        String key = REPORT_KEYS[idx];
        controller.loadLaporan(
                key,
                dpStartDate.getApiDateString(),
                dpEndDate.getApiDateString(),
                this::updateReportPreview,
                err -> JOptionPane.showMessageDialog(
                        SwingUtilities.getWindowAncestor(this),
                        err,
                        "Gagal Memuat Laporan",
                        JOptionPane.WARNING_MESSAGE));
    }

    public void reloadReportSilently() {
        int idx = Math.max(0, cmbJenisLaporan.getSelectedIndex());
        String key = REPORT_KEYS[idx];
        controller.loadLaporan(
                key,
                dpStartDate.getApiDateString(),
                dpEndDate.getApiDateString(),
                this::updateReportPreview,
                err -> {
                });
    }

    private void updateReportPreview(LaporanResult result) {
        this.currentReport = result;
        lblReportHeading.setText(result.getJudul() + " (" + result.getPeriode() + ")");
        renderTable(result);
    }

    private void renderTable(LaporanResult report) {
        List<String> cols = report.getColumns();
        tableModel.setDataVector(new Object[0][0], cols.toArray());

        for (JsonObject row : report.getRows()) {
            List<Object> values = ReportRowMapper.extractOrderedValues(report.getJenis(), row);
            tableModel.addRow(values.toArray());
        }

        configureReportTableColumns();
    }

    private void configureReportTableColumns() {
        int colCount = tblReport.getColumnCount();
        if (colCount <= 0) {
            return;
        }
        DefaultTableCellRenderer centerRenderer = createAlignedRenderer(SwingConstants.CENTER);
        StatusBadgeRenderer statusRenderer = new StatusBadgeRenderer();

        for (int i = 0; i < colCount; i++) {
            TableColumn col = tblReport.getColumnModel().getColumn(i);
            String colName = tblReport.getColumnName(i).toLowerCase(Locale.ROOT);
            if (colName.contains("status")) {
                col.setCellRenderer(statusRenderer);
                col.setMinWidth(115);
                col.setPreferredWidth(130);
            } else if (colName.contains("kode")) {
                col.setCellRenderer(centerRenderer);
                col.setMinWidth(110);
                col.setPreferredWidth(130);
            } else if (colName.contains("tanggal") || colName.contains("waktu")) {
                col.setCellRenderer(centerRenderer);
                col.setMinWidth(130);
                col.setPreferredWidth(150);
            } else if (colName.contains("metode")) {
                col.setCellRenderer(centerRenderer);
                col.setMinWidth(100);
                col.setPreferredWidth(120);
            } else if (colName.contains("total")
                    || colName.contains("harga")
                    || colName.contains("omzet")
                    || colName.contains("pendapatan")
                    || colName.contains("tunai")
                    || colName.contains("qris")
                    || colName.contains("rata")) {
                col.setCellRenderer(centerRenderer);
                col.setMinWidth(125);
                col.setPreferredWidth(145);
            } else if (colName.contains("jumlah")
                    || colName.contains("qty")
                    || colName.contains("item")
                    || colName.contains("cup")) {
                col.setCellRenderer(centerRenderer);
                col.setMinWidth(90);
                col.setPreferredWidth(110);
            } else if (colName.contains("nama")
                    || colName.contains("pelanggan")
                    || colName.contains("kasir")) {
                col.setCellRenderer(centerRenderer);
                col.setMinWidth(145);
                col.setPreferredWidth(185);
            } else {
                col.setCellRenderer(centerRenderer);
                col.setMinWidth(110);
                col.setPreferredWidth(135);
            }
        }
        tblReport.revalidate();
        tblReport.repaint();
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

    private void exportReport(ReportExporter exporter, String formatLabel) {
        if (currentReport == null || currentReport.getRows().isEmpty()) {
            JOptionPane.showMessageDialog(this, "Tidak ada data laporan untuk diekspor.", "Data Kosong",
                    JOptionPane.INFORMATION_MESSAGE);
            return;
        }
        String ext = exporter.getFileExtension();
        JFileChooser chooser = new JFileChooser();
        chooser.setSelectedFile(new File(currentReport.getJenis().toLowerCase() + "." + ext));
        if (chooser.showSaveDialog(this) != JFileChooser.APPROVE_OPTION) {
            return;
        }
        File target = chooser.getSelectedFile();
        if (!target.getName().toLowerCase().endsWith("." + ext)) {
            target = new File(target.getParentFile(), target.getName() + "." + ext);
        }
        try {
            exporter.export(target, currentReport);
            JOptionPane.showMessageDialog(
                    this,
                    "Laporan " + formatLabel + " berhasil disimpan ke:\n" + target.getAbsolutePath(),
                    "Ekspor " + formatLabel + " Sukses",
                    JOptionPane.INFORMATION_MESSAGE);
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(
                    this,
                    "Gagal menyimpan " + formatLabel + ": " + ex.getMessage(),
                    "Error",
                    JOptionPane.ERROR_MESSAGE);
        }
    }

    @Override
    protected void onBreakpointChanged(BreakpointCategory category, int windowWidth) {
        headerPanel.removeAll();
        exportButtonsPanel.removeAll();
        filterBarPanel.removeAll();
        dateGroupPanel.removeAll();

        if (isDesktopWide(category)) {
            exportButtonsPanel.setLayout(new MigLayout("insets 0, gap 8"));
            exportButtonsPanel.add(btnExportCsv, "height 38!");
            exportButtonsPanel.add(btnExportPdf, "height 38!");

            headerPanel.setLayout(new MigLayout("insets 0, gap 12, fillx", "[0:0, grow, fill][]", "[]"));
            headerPanel.add(headerLeftPanel, "growx");
            headerPanel.add(exportButtonsPanel);

            lblTanggalDari.setText("Tanggal:");
            dateGroupPanel.setLayout(new MigLayout("insets 0, gap 6, aligny center", "[][138!][][138!]", "[]"));
            dateGroupPanel.add(lblTanggalDari);
            dateGroupPanel.add(dpStartDate, "height 36!");
            dateGroupPanel.add(lblSeparator);
            dateGroupPanel.add(dpEndDate, "height 36!");

            filterBarPanel.setLayout(new MigLayout("insets 10 14 10 14, gap 10, fillx", "[0:0, grow, fill][][]", "[]"));
            filterBarPanel.add(cmbJenisLaporan, "growx, height 36!, w 0:pref:");
            filterBarPanel.add(dateGroupPanel);
            filterBarPanel.add(btnTerapkan, "height 36!");

            tblReport.setAutoResizeMode(JTable.AUTO_RESIZE_ALL_COLUMNS);
        } else if (!isCompact(category)) {
            exportButtonsPanel.setLayout(new MigLayout("insets 0, gap 8"));
            exportButtonsPanel.add(btnExportCsv, "height 36!");
            exportButtonsPanel.add(btnExportPdf, "height 36!");

            headerPanel.setLayout(new MigLayout("wrap 1, insets 0, gapy 8, fillx", "[0:0, grow, fill]"));
            headerPanel.add(headerLeftPanel, "growx");
            headerPanel.add(exportButtonsPanel, "alignx left");

            lblTanggalDari.setText("Tanggal:");
            dateGroupPanel.setLayout(new MigLayout("insets 0, gap 8, fillx", "[][0:0, grow, fill][][0:0, grow, fill][]", "[]"));
            dateGroupPanel.add(lblTanggalDari);
            dateGroupPanel.add(dpStartDate, "growx, height 36!");
            dateGroupPanel.add(lblSeparator);
            dateGroupPanel.add(dpEndDate, "growx, height 36!");
            dateGroupPanel.add(btnTerapkan, "height 36!");

            filterBarPanel.setLayout(new MigLayout("wrap 1, insets 10 14 10 14, gapy 8, fillx", "[0:0, grow, fill]"));
            filterBarPanel.add(cmbJenisLaporan, "growx, height 36!, w 0:pref:");
            filterBarPanel.add(dateGroupPanel, "growx");

            tblReport.setAutoResizeMode(JTable.AUTO_RESIZE_OFF);
        } else {
            exportButtonsPanel.setLayout(new MigLayout("insets 0, gap 8, fillx", "[0:0, grow, fill][0:0, grow, fill]"));
            exportButtonsPanel.add(btnExportCsv, "growx, height 36!");
            exportButtonsPanel.add(btnExportPdf, "growx, height 36!");

            headerPanel.setLayout(new MigLayout("wrap 1, insets 0, gapy 8, fillx", "[0:0, grow, fill]"));
            headerPanel.add(headerLeftPanel, "growx");
            headerPanel.add(exportButtonsPanel, "growx");

            lblTanggalDari.setText("Dari:");
            dateGroupPanel.setLayout(new MigLayout("wrap 2, insets 0, gap 6, fillx", "[56!][0:0, grow, fill]"));
            dateGroupPanel.add(lblTanggalDari);
            dateGroupPanel.add(dpStartDate, "growx, height 36!");
            dateGroupPanel.add(new JLabel("Sampai:") {
                {
                    setFont(ThemeConfig.FONT_BODY_BOLD);
                    setForeground(ThemeConfig.TEXT_SECONDARY);
                }
            });
            dateGroupPanel.add(dpEndDate, "growx, height 36!");

            filterBarPanel.setLayout(new MigLayout("wrap 1, insets 10 12 10 12, gapy 8, fillx", "[0:0, grow, fill]"));
            filterBarPanel.add(cmbJenisLaporan, "growx, height 36!, w 0:pref:");
            filterBarPanel.add(dateGroupPanel, "growx");
            filterBarPanel.add(btnTerapkan, "growx, height 36!");

            tblReport.setAutoResizeMode(JTable.AUTO_RESIZE_OFF);
        }

        configureReportTableColumns();
        exportButtonsPanel.revalidate();
        headerPanel.revalidate();
        dateGroupPanel.revalidate();
        filterBarPanel.revalidate();
    }

    /**
     * Renderer pill/badge semantik untuk kolom Status pada tabel Laporan Penjualan.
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
            String raw = value != null ? value.toString().trim() : "";
            String display = raw.isEmpty() ? "-" : raw;
            String normalized = raw.toUpperCase(Locale.ROOT);

            Color fg;
            Color bg;
            if (normalized.contains("SELESAI")
                    || normalized.contains("COMPLETED")
                    || normalized.contains("PAID")
                    || normalized.contains("LUNAS")
                    || normalized.contains("BERHASIL")) {
                fg = ThemeConfig.SUCCESS;
                bg = ThemeConfig.SUCCESS_SOFT;
            } else if (normalized.contains("DIPROSES")
                    || normalized.contains("PROCESSING")
                    || normalized.contains("BREWING")
                    || normalized.contains("SEDANG DISIAPKAN")
                    || normalized.contains("SIAP DIAMBIL")) {
                fg = ThemeConfig.ACCENT_COBALT;
                bg = ThemeConfig.ACCENT_COBALT_SOFT;
            } else if (normalized.contains("MENUNGGU")
                    || normalized.contains("PENDING")
                    || normalized.contains("ANTRIAN")
                    || normalized.contains("QUEUE")) {
                fg = ThemeConfig.WARNING;
                bg = ThemeConfig.WARNING_SOFT;
            } else if (normalized.contains("DIBATALKAN")
                    || normalized.contains("CANCELLED")
                    || normalized.contains("CANCELED")
                    || normalized.contains("BATAL")
                    || normalized.contains("FAILED")
                    || normalized.contains("GAGAL")
                    || normalized.contains("REFUND")) {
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
