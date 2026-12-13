package view.manager;

import com.google.gson.JsonObject;
import common.component.DatePickerField;
import common.export.CsvReportExporter;
import common.export.PdfReportExporter;
import common.export.ReportExporter;
import common.export.ReportRowMapper;
import common.theme.RoundedPanel;
import common.theme.ThemeConfig;
import controller.manager.ManagerController;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.FlowLayout;
import java.io.File;
import java.time.LocalDate;
import java.util.List;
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
import model.manager.LaporanResult;
import net.miginfocom.swing.MigLayout;

public class LaporanPenjualanPanel extends BaseManagerPanel {

    private static final String[] REPORT_OPTIONS = {
            "1. Laporan Rincian Transaksi Penjualan",
            "2. Laporan Rekapitulasi Omzet Harian",
            "3. Laporan Penjualan per Menu & Kategori",
            "4. Laporan Performa Kasir & Metode Bayar"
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
        setLayout(new MigLayout("wrap 1, insets 20 24 20 24, gapy 14, fill", "[grow, fill]", "[]10[]12[grow, fill]"));

        initHeader();
        initFilterBar();
        initPreviewCard();
        reloadReport();
    }

    private void initHeader() {
        JPanel header = new JPanel(new BorderLayout(12, 0));
        header.setOpaque(false);

        JPanel left = new JPanel(new MigLayout("wrap 1, insets 0, gap 2"));
        left.setOpaque(false);

        lblTitle = new JLabel("Laporan Penjualan");
        lblTitle.setFont(ThemeConfig.FONT_TITLE);
        lblTitle.setForeground(ThemeConfig.TEXT_PRIMARY);

        JLabel lblSub = new JLabel(
                "Pilih 4 jenis laporan analitik Kopi Kenangan dan ekspor ke format PDF atau CSV (Excel).");
        lblSub.setFont(ThemeConfig.FONT_SUBTITLE);
        lblSub.setForeground(ThemeConfig.TEXT_SECONDARY);

        left.add(lblTitle);
        left.add(lblSub);

        JPanel exportButtons = new JPanel(new MigLayout("insets 0, gap 8"));
        exportButtons.setOpaque(false);

        JButton btnExportCsv = ThemeConfig.createOutlineButton("Ekspor CSV (Excel)", 10);
        btnExportCsv.addActionListener(e -> exportReport(csvExporter, "CSV"));

        JButton btnExportPdf = ThemeConfig.createPrimaryCobaltButton("Cetak / Simpan PDF", 10);
        btnExportPdf.addActionListener(e -> exportReport(pdfExporter, "PDF"));

        exportButtons.add(btnExportCsv, "height 38!");
        exportButtons.add(btnExportPdf, "height 38!");

        header.add(left, BorderLayout.WEST);
        header.add(exportButtons, BorderLayout.EAST);
        add(header, "growx");
    }

    private void initFilterBar() {
        RoundedPanel bar = new RoundedPanel(12, ThemeConfig.SURFACE, ThemeConfig.BORDER_SOFT, 1.0f);
        bar.setLayout(new MigLayout("insets 10 14 10 14, gap 12, fillx", "[grow, fill][]", "[]"));

        cmbJenisLaporan = new JComboBox<>(REPORT_OPTIONS);
        cmbJenisLaporan.addActionListener(e -> reloadReport());

        JPanel dateGroup = new JPanel(new FlowLayout(FlowLayout.RIGHT, 6, 0));
        dateGroup.setOpaque(false);

        JLabel lblTanggal = new JLabel("Tanggal:");
        lblTanggal.setFont(ThemeConfig.FONT_BODY_BOLD);
        lblTanggal.setForeground(ThemeConfig.TEXT_SECONDARY);

        dpStartDate = new DatePickerField(LocalDate.now().withDayOfMonth(1));
        dpStartDate.addDateChangeListener(this::reloadReport);

        JLabel lblSeparator = new JLabel("-");
        lblSeparator.setFont(ThemeConfig.FONT_BODY_BOLD);
        lblSeparator.setForeground(ThemeConfig.TEXT_SECONDARY);

        dpEndDate = new DatePickerField(LocalDate.now());
        dpEndDate.addDateChangeListener(this::reloadReport);

        dateGroup.add(lblTanggal);
        dateGroup.add(dpStartDate);
        dateGroup.add(lblSeparator);
        dateGroup.add(dpEndDate);

        bar.add(cmbJenisLaporan, "height 36!");
        bar.add(dateGroup);
        add(bar, "growx");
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
        tblReport.setFillsViewportHeight(true);

        JScrollPane scroll = new JScrollPane(tblReport);
        scroll.setBorder(null);
        card.add(scroll, BorderLayout.CENTER);
        add(card, "grow");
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

        applyTransactionStatusRenderer();
    }

    private void applyTransactionStatusRenderer() {
        int statusCol = -1;
        for (int i = 0; i < tblReport.getColumnCount(); i++) {
            String colName = tblReport.getColumnName(i).toLowerCase();
            if (colName.contains("status")) {
                statusCol = i;
                break;
            }
        }
        if (statusCol < 0) {
            return;
        }

        tblReport.getColumnModel().getColumn(statusCol).setCellRenderer(new DefaultTableCellRenderer() {
            @Override
            public Component getTableCellRendererComponent(
                    JTable tbl, Object value, boolean isSelected, boolean hasFocus, int row, int column) {
                Component c = super.getTableCellRendererComponent(tbl, value, isSelected, hasFocus, row, column);
                String st = value == null ? "" : value.toString().trim().toUpperCase();
                setHorizontalAlignment(SwingConstants.CENTER);

                if (!isSelected) {
                    if (st.contains("SELESAI") || st.contains("LUNAS") || st.contains("BERHASIL")) {
                        c.setBackground(new Color(220, 252, 231));
                        c.setForeground(new Color(22, 101, 52));
                    } else if (st.contains("BATAL") || st.contains("GAGAL") || st.contains("REFUND")) {
                        c.setBackground(new Color(254, 226, 226));
                        c.setForeground(new Color(153, 27, 27));
                    } else {
                        c.setBackground(new Color(254, 249, 195));
                        c.setForeground(new Color(133, 77, 14));
                    }
                }
                return c;
            }
        });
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
    public void applyResponsiveBreakpoint(int windowWidth) {
        applyStandardResponsiveLayout(windowWidth);
    }
}
