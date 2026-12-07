package view.manager;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import common.theme.RoundedPanel;
import common.theme.ThemeConfig;
import controller.manager.ManagerController;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.io.File;
import java.io.FileOutputStream;
import java.io.OutputStreamWriter;
import java.io.PrintWriter;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Date;
import java.util.List;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JFileChooser;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JSpinner;
import javax.swing.JTable;
import javax.swing.SpinnerDateModel;
import javax.swing.SwingConstants;
import javax.swing.SwingUtilities;
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;
import model.manager.LaporanResult;
import net.miginfocom.swing.MigLayout;

public class LaporanPenjualanPanel extends JPanel {

    private static final String[] REPORT_OPTIONS = {
        "1. Laporan Rincian Transaksi Penjualan",
        "2. Laporan Rekapitulasi Omzet Harian",
        "3. Laporan Penjualan per Menu & Kategori",
        "4. Laporan Performa Kasir & Metode Bayar"
    };

    private static final String[] REPORT_KEYS = {"transaksi", "harian", "menu", "kasir"};

    private final ManagerController controller = new ManagerController();
    private LaporanResult currentReport;

    private JLabel lblTitle;
    private JComboBox<String> cmbJenisLaporan;
    private JSpinner spnStartDate;
    private JSpinner spnEndDate;
    private JLabel lblReportHeading;
    private DefaultTableModel tableModel;
    private JTable tblReport;

    public LaporanPenjualanPanel() {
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

        JLabel lblSub = new JLabel("Pilih 4 jenis laporan analitik Kopi Kenangan dan ekspor ke format PDF atau CSV (Excel).");
        lblSub.setFont(ThemeConfig.FONT_SUBTITLE);
        lblSub.setForeground(ThemeConfig.TEXT_SECONDARY);

        left.add(lblTitle);
        left.add(lblSub);

        JPanel exportButtons = new JPanel(new MigLayout("insets 0, gap 8"));
        exportButtons.setOpaque(false);

        JButton btnExportCsv = ThemeConfig.createOutlineButton("Ekspor CSV (Excel)", 10);
        btnExportCsv.addActionListener(e -> exportToCsv());

        JButton btnExportPdf = ThemeConfig.createPrimaryCobaltButton("Cetak / Simpan PDF", 10);
        btnExportPdf.addActionListener(e -> printToPdf());

        exportButtons.add(btnExportCsv, "height 38!");
        exportButtons.add(btnExportPdf, "height 38!");

        header.add(left, BorderLayout.WEST);
        header.add(exportButtons, BorderLayout.EAST);
        add(header, "growx");
    }

    private JSpinner createDateSpinner(LocalDate initialDate) {
        Date init = Date.from(initialDate.atStartOfDay(ZoneId.systemDefault()).toInstant());
        SpinnerDateModel model = new SpinnerDateModel(init, null, null, Calendar.DAY_OF_MONTH);
        JSpinner spinner = new JSpinner(model);
        spinner.setEditor(new JSpinner.DateEditor(spinner, "yyyy-MM-dd"));
        spinner.addChangeListener(e -> reloadReport());
        return spinner;
    }

    private String getStartDateValue() {
        Date d = (Date) spnStartDate.getValue();
        return d.toInstant().atZone(ZoneId.systemDefault()).toLocalDate().toString();
    }

    private String getEndDateValue() {
        Date d = (Date) spnEndDate.getValue();
        return d.toInstant().atZone(ZoneId.systemDefault()).toLocalDate().toString();
    }

    private void initFilterBar() {
        RoundedPanel bar = new RoundedPanel(12, ThemeConfig.SURFACE, ThemeConfig.BORDER_SOFT, 1.0f);
        bar.setLayout(new MigLayout("insets 10 14 10 14, gap 10, fillx", "[grow, fill][135!][135!][]", "[]"));

        cmbJenisLaporan = new JComboBox<>(REPORT_OPTIONS);
        cmbJenisLaporan.addActionListener(e -> reloadReport());

        spnStartDate = createDateSpinner(LocalDate.of(2026, 1, 1));
        spnEndDate = createDateSpinner(LocalDate.now());

        JButton btnTampilkan = ThemeConfig.createTerracottaButton("Tampilkan Laporan", 8);
        btnTampilkan.addActionListener(e -> reloadReport());

        bar.add(cmbJenisLaporan, "height 36!");
        bar.add(spnStartDate, "height 36!");
        bar.add(spnEndDate, "height 36!");
        bar.add(btnTampilkan, "height 36!");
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

    public void reloadReport() {
        int idx = Math.max(0, cmbJenisLaporan.getSelectedIndex());
        String key = REPORT_KEYS[idx];
        controller.loadLaporan(
                key,
                getStartDateValue(),
                getEndDateValue(),
                result -> {
                    this.currentReport = result;
                    lblReportHeading.setText(result.getJudul() + " (" + result.getPeriode() + ")");
                    renderTable(result);
                },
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
                getStartDateValue(),
                getEndDateValue(),
                result -> {
                    this.currentReport = result;
                    lblReportHeading.setText(result.getJudul() + " (" + result.getPeriode() + ")");
                    renderTable(result);
                },
                err -> { });
    }

    private void renderTable(LaporanResult report) {
        List<String> cols = report.getColumns();
        tableModel.setDataVector(new Object[0][0], cols.toArray());

        for (JsonObject row : report.getRows()) {
            List<Object> values = extractOrderedValues(report.getJenis(), row);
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

    private List<Object> extractOrderedValues(String jenis, JsonObject row) {
        List<Object> list = new ArrayList<>();
        switch (jenis) {
            case "LAPORAN_HARIAN":
                list.add(str(row, "tanggal"));
                list.add(numInt(row, "jumlah_transaksi"));
                list.add(numInt(row, "total_item_terjual"));
                list.add(ThemeConfig.formatRupiah(numLong(row, "total_tunai")));
                list.add(ThemeConfig.formatRupiah(numLong(row, "total_qris")));
                list.add(ThemeConfig.formatRupiah(numLong(row, "total_omzet")));
                break;
            case "LAPORAN_MENU":
                list.add(str(row, "kode_menu"));
                list.add(str(row, "nama_menu"));
                list.add(str(row, "kategori"));
                list.add(numInt(row, "total_qty"));
                list.add(ThemeConfig.formatRupiah(numLong(row, "harga_rata_rata")));
                list.add(ThemeConfig.formatRupiah(numLong(row, "total_pendapatan")));
                break;
            case "LAPORAN_KASIR_METODE":
                list.add(str(row, "nama_kasir"));
                list.add(str(row, "username"));
                list.add(str(row, "metode_pembayaran"));
                list.add(numInt(row, "jumlah_transaksi"));
                list.add(numInt(row, "total_cup_terjual"));
                list.add(ThemeConfig.formatRupiah(numLong(row, "total_omzet")));
                break;
            default:
                list.add(str(row, "kode_transaksi"));
                list.add(str(row, "tanggal_transaksi"));
                list.add(str(row, "nama_pelanggan"));
                list.add(str(row, "nama_kasir"));
                list.add(str(row, "metode_pembayaran"));
                list.add(numInt(row, "total_item"));
                list.add(ThemeConfig.formatRupiah(numLong(row, "total_harga")));
                list.add(str(row, "status_pesanan").toUpperCase());
                break;
        }
        return list;
    }

    private void exportToCsv() {
        if (currentReport == null || currentReport.getRows().isEmpty()) {
            JOptionPane.showMessageDialog(this, "Tidak ada data laporan untuk diekspor.", "Data Kosong", JOptionPane.INFORMATION_MESSAGE);
            return;
        }
        JFileChooser chooser = new JFileChooser();
        chooser.setSelectedFile(new File(currentReport.getJenis().toLowerCase() + ".csv"));
        if (chooser.showSaveDialog(this) != JFileChooser.APPROVE_OPTION) {
            return;
        }
        File target = chooser.getSelectedFile();
        try (PrintWriter out = new PrintWriter(new OutputStreamWriter(new FileOutputStream(target), StandardCharsets.UTF_8))) {
            out.println("sep=;");
            out.println(String.join(";", currentReport.getColumns()));
            for (JsonObject row : currentReport.getRows()) {
                List<Object> vals = extractOrderedValues(currentReport.getJenis(), row);
                List<String> clean = new ArrayList<>();
                for (Object v : vals) {
                    clean.add(String.valueOf(v).replace(";", ","));
                }
                out.println(String.join(";", clean));
            }
            JOptionPane.showMessageDialog(this, "Laporan CSV berhasil disimpan ke:\n" + target.getAbsolutePath(), "Ekspor CSV Sukses", JOptionPane.INFORMATION_MESSAGE);
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(this, "Gagal menyimpan CSV: " + ex.getMessage(), "Error", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void printToPdf() {
        if (currentReport == null || currentReport.getRows().isEmpty()) {
            JOptionPane.showMessageDialog(this, "Tidak ada data laporan untuk disimpan.", "Data Kosong", JOptionPane.INFORMATION_MESSAGE);
            return;
        }
        JFileChooser chooser = new JFileChooser();
        chooser.setSelectedFile(new File(currentReport.getJenis().toLowerCase() + ".pdf"));
        if (chooser.showSaveDialog(this) != JFileChooser.APPROVE_OPTION) {
            return;
        }
        File target = chooser.getSelectedFile();
        if (!target.getName().toLowerCase().endsWith(".pdf")) {
            target = new File(target.getParentFile(), target.getName() + ".pdf");
        }
        try {
            writeSimplePdf(target, currentReport);
            JOptionPane.showMessageDialog(this, "Laporan PDF berhasil disimpan ke:\n" + target.getAbsolutePath(), "Simpan PDF Sukses", JOptionPane.INFORMATION_MESSAGE);
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(this, "Gagal menyimpan PDF: " + ex.getMessage(), "Error", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void writeSimplePdf(File target, LaporanResult report) throws Exception {
        List<String> lines = new ArrayList<>();
        lines.add("ComPOS Kopi Kenangan - " + sanitizePdfText(report.getJudul()));
        lines.add("Periode: " + sanitizePdfText(report.getPeriode()));
        lines.add("------------------------------------------------------------");
        lines.add(sanitizePdfText(String.join(" | ", report.getColumns())));
        lines.add("------------------------------------------------------------");

        for (JsonObject row : report.getRows()) {
            List<Object> vals = extractOrderedValues(report.getJenis(), row);
            List<String> clean = new ArrayList<>();
            for (Object v : vals) {
                clean.add(sanitizePdfText(String.valueOf(v)));
            }
            lines.add(String.join(" | ", clean));
        }

        StringBuilder contentStream = new StringBuilder();
        contentStream.append("BT\n/F1 10 Tf\n40 780 Td\n14 TL\n");
        for (int i = 0; i < lines.size(); i++) {
            String line = lines.get(i);
            if (line.length() > 95) {
                line = line.substring(0, 95);
            }
            contentStream.append("(").append(escapePdfLiteral(line)).append(") Tj\nT*\n");
            if ((i + 1) % 48 == 0 && i + 1 < lines.size()) {
                contentStream.append("ET\nBT\n/F1 10 Tf\n40 780 Td\n14 TL\n");
            }
        }
        contentStream.append("ET\n");

        byte[] streamBytes = contentStream.toString().getBytes(StandardCharsets.ISO_8859_1);
        String obj1 = "1 0 obj\n<< /Type /Catalog /Pages 2 0 R >>\nendobj\n";
        String obj2 = "2 0 obj\n<< /Type /Pages /Kids [3 0 R] /Count 1 >>\nendobj\n";
        String obj3 = "3 0 obj\n<< /Type /Page /Parent 2 0 R /MediaBox [0 0 595 842] /Resources << /Font << /F1 4 0 R >> >> /Contents 5 0 R >>\nendobj\n";
        String obj4 = "4 0 obj\n<< /Type /Font /Subtype /Type1 /BaseFont /Helvetica >>\nendobj\n";
        String obj5 = "5 0 obj\n<< /Length " + streamBytes.length + " >>\nstream\n"
                + new String(streamBytes, StandardCharsets.ISO_8859_1)
                + "endstream\nendobj\n";

        StringBuilder pdf = new StringBuilder("%PDF-1.4\n");
        int[] offsets = new int[6];
        String[] objs = { "", obj1, obj2, obj3, obj4, obj5 };
        for (int i = 1; i <= 5; i++) {
            offsets[i] = pdf.length();
            pdf.append(objs[i]);
        }
        int xrefPos = pdf.length();
        pdf.append("xref\n0 6\n0000000000 65535 f \n");
        for (int i = 1; i <= 5; i++) {
            pdf.append(String.format("%010d 00000 n \n", offsets[i]));
        }
        pdf.append("trailer\n<< /Size 6 /Root 1 0 R >>\nstartxref\n").append(xrefPos).append("\n%%EOF");

        try (FileOutputStream fos = new FileOutputStream(target)) {
            fos.write(pdf.toString().getBytes(StandardCharsets.ISO_8859_1));
        }
    }

    private String sanitizePdfText(String input) {
        if (input == null) {
            return "";
        }
        return input.replaceAll("[^\\x20-\\x7E]", " ");
    }

    private String escapePdfLiteral(String input) {
        return input.replace("\\", "\\\\")
                .replace("(", "\\(")
                .replace(")", "\\)");
    }

    private String str(JsonObject obj, String key) {
        if (obj == null || !obj.has(key) || obj.get(key).isJsonNull()) {
            return "-";
        }
        JsonElement el = obj.get(key);
        return el.isJsonPrimitive() ? el.getAsString() : el.toString();
    }

    private int numInt(JsonObject obj, String key) {
        try {
            return (int) Math.round(Double.parseDouble(str(obj, key)));
        } catch (Exception e) {
            return 0;
        }
    }

    private long numLong(JsonObject obj, String key) {
        try {
            return Math.round(Double.parseDouble(str(obj, key)));
        } catch (Exception e) {
            return 0L;
        }
    }

    public void applyResponsiveBreakpoint(int windowWidth) {
        lblTitle.setFont(windowWidth < 850 ? ThemeConfig.FONT_TITLE_COMPACT : ThemeConfig.FONT_TITLE);
        setBorder(windowWidth < 850 ? new EmptyBorder(14, 16, 14, 16) : new EmptyBorder(20, 24, 20, 24));
    }
}