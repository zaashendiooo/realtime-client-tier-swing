package view.manager;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import common.component.DatePickerField;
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
import java.util.ArrayList;
import java.util.List;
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

public class LaporanPenjualanPanel extends JPanel {

    private static final String[] REPORT_OPTIONS = {
            "1. Laporan Rincian Transaksi Penjualan",
            "2. Laporan Rekapitulasi Omzet Harian",
            "3. Laporan Penjualan per Menu & Kategori",
            "4. Laporan Performa Kasir & Metode Bayar"
    };

    private static final String[] REPORT_KEYS = { "transaksi", "harian", "menu", "kasir" };

    private final ManagerController controller = new ManagerController();
    private LaporanResult currentReport;

    private JLabel lblTitle;
    private JComboBox<String> cmbJenisLaporan;
    private DatePickerField dpStartDate;
    private DatePickerField dpEndDate;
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

        JLabel lblSub = new JLabel(
                "Pilih 4 jenis laporan analitik Kopi Kenangan dan ekspor ke format PDF atau CSV (Excel).");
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

    private void initFilterBar() {
        RoundedPanel bar = new RoundedPanel(12, ThemeConfig.SURFACE, ThemeConfig.BORDER_SOFT, 1.0f);
        bar.setLayout(new MigLayout("insets 10 14 10 14, gap 12, fillx", "[grow, fill][]", "[]"));

        cmbJenisLaporan = new JComboBox<>(REPORT_OPTIONS);
        cmbJenisLaporan.addActionListener(e -> reloadReport());

        JPanel dateGroup = new JPanel(new java.awt.FlowLayout(java.awt.FlowLayout.RIGHT, 6, 0));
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

    public void reloadReport() {
        int idx = Math.max(0, cmbJenisLaporan.getSelectedIndex());
        String key = REPORT_KEYS[idx];
        controller.loadLaporan(
                key,
                dpStartDate.getApiDateString(),
                dpEndDate.getApiDateString(),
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
                dpStartDate.getApiDateString(),
                dpEndDate.getApiDateString(),
                result -> {
                    this.currentReport = result;
                    lblReportHeading.setText(result.getJudul() + " (" + result.getPeriode() + ")");
                    renderTable(result);
                },
                err -> {
                });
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
            JOptionPane.showMessageDialog(this, "Tidak ada data laporan untuk diekspor.", "Data Kosong",
                    JOptionPane.INFORMATION_MESSAGE);
            return;
        }
        JFileChooser chooser = new JFileChooser();
        chooser.setSelectedFile(new File(currentReport.getJenis().toLowerCase() + ".csv"));
        if (chooser.showSaveDialog(this) != JFileChooser.APPROVE_OPTION) {
            return;
        }
        File target = chooser.getSelectedFile();
        try (PrintWriter out = new PrintWriter(
                new OutputStreamWriter(new FileOutputStream(target), StandardCharsets.UTF_8))) {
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
            JOptionPane.showMessageDialog(this, "Laporan CSV berhasil disimpan ke:\n" + target.getAbsolutePath(),
                    "Ekspor CSV Sukses", JOptionPane.INFORMATION_MESSAGE);
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(this, "Gagal menyimpan CSV: " + ex.getMessage(), "Error",
                    JOptionPane.ERROR_MESSAGE);
        }
    }

    private void printToPdf() {
        if (currentReport == null || currentReport.getRows().isEmpty()) {
            JOptionPane.showMessageDialog(this, "Tidak ada data laporan untuk disimpan.", "Data Kosong",
                    JOptionPane.INFORMATION_MESSAGE);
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
            JOptionPane.showMessageDialog(this, "Laporan PDF berhasil disimpan ke:\n" + target.getAbsolutePath(),
                    "Simpan PDF Sukses", JOptionPane.INFORMATION_MESSAGE);
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(this, "Gagal menyimpan PDF: " + ex.getMessage(), "Error",
                    JOptionPane.ERROR_MESSAGE);
        }
    }

    private void writeSimplePdf(File target, LaporanResult report) throws Exception {
        // A4 Landscape: 842 x 595 pt (lebar jauh lebih lega untuk tabel 6-8 kolom)
        final int pageWidth = 842;
        final int pageHeight = 595;
        final int marginX = 36;
        final int usableWidth = pageWidth - (marginX * 2); // 770 pt

        List<String> cols = report.getColumns();
        int colCount = cols.size();
        float[] colRatios = getColumnRatios(report.getJenis(), colCount);

        // Konversi rasio ke lebar poin & jumlah karakter maksimum per kolom (Courier
        // 8.5pt -> ~5.1pt/char)
        float fontSize = 8.5f;
        float charWidth = fontSize * 0.6f;
        int[] colWidthsPt = new int[colCount];
        int[] colMaxChars = new int[colCount];
        int sumPt = 0;
        for (int i = 0; i < colCount; i++) {
            colWidthsPt[i] = (i == colCount - 1)
                    ? (usableWidth - sumPt)
                    : Math.round(usableWidth * colRatios[i]);
            sumPt += colWidthsPt[i];
            colMaxChars[i] = Math.max(4, (int) ((colWidthsPt[i] - 10) / charWidth));
        }

        List<List<String>> rowsData = new ArrayList<>();
        for (JsonObject row : report.getRows()) {
            List<Object> vals = extractOrderedValues(report.getJenis(), row);
            List<String> strRow = new ArrayList<>();
            for (Object v : vals) {
                strRow.add(sanitizePdfText(String.valueOf(v)));
            }
            rowsData.add(strRow);
        }

        // Bagi baris data ke beberapa halaman secara dinamis
        final int headerBlockHeight = 76;
        final int tableHeaderHeight = 24;
        final int rowHeight = 20;
        final int bottomMargin = 42;

        List<String> pageStreams = new ArrayList<>();
        int rowIndex = 0;
        int totalRows = rowsData.size();
        int pageNum = 1;

        while (rowIndex < totalRows || pageNum == 1) {
            StringBuilder cs = new StringBuilder();
            int yTop = pageHeight - 36;

            // --- Judul & Metadata Laporan ---
            cs.append("0.15 0.12 0.10 rg\n");
            cs.append("BT /F2 13 Tf ").append(marginX).append(" ").append(yTop - 12).append(" Td (")
                    .append(escapePdfLiteral("ComPOS Kopi Kenangan - " + sanitizePdfText(report.getJudul())))
                    .append(") Tj ET\n");

            cs.append("0.40 0.36 0.33 rg\n");
            cs.append("BT /F1 9 Tf ").append(marginX).append(" ").append(yTop - 28).append(" Td (")
                    .append(escapePdfLiteral("Periode: " + sanitizePdfText(report.getPeriode())
                            + "   |   Total Data: " + totalRows + " baris"))
                    .append(") Tj ET\n");

            int tableTopY = yTop - 44;

            // --- Header Tabel (Background Cokelat Tua + Teks Putih Bold) ---
            cs.append("0.36 0.22 0.16 rg\n");
            cs.append(marginX).append(" ").append(tableTopY - tableHeaderHeight).append(" ")
                    .append(usableWidth).append(" ").append(tableHeaderHeight).append(" re f\n");

            int curX = marginX;
            cs.append("1 1 1 rg\n");
            for (int c = 0; c < colCount; c++) {
                String headerText = fitCellText(sanitizePdfText(cols.get(c)), colMaxChars[c]);
                boolean rightAlign = isNumericColumn(cols.get(c));
                int textX = rightAlign
                        ? (curX + colWidthsPt[c] - 5 - Math.round(headerText.length() * charWidth))
                        : (curX + 5);
                cs.append("BT /F2 ").append(fontSize).append(" Tf ")
                        .append(textX).append(" ").append(tableTopY - 15).append(" Td (")
                        .append(escapePdfLiteral(headerText)).append(") Tj ET\n");
                curX += colWidthsPt[c];
            }

            // --- Isi Baris Tabel ---
            int curY = tableTopY - tableHeaderHeight;
            int rowsOnThisPage = 0;

            while (rowIndex < totalRows && (curY - rowHeight) >= bottomMargin) {
                List<String> r = rowsData.get(rowIndex);

                // Zebra striping baris genap
                if (rowsOnThisPage % 2 == 1) {
                    cs.append("0.97 0.96 0.94 rg\n");
                    cs.append(marginX).append(" ").append(curY - rowHeight).append(" ")
                            .append(usableWidth).append(" ").append(rowHeight).append(" re f\n");
                }

                // Garis horizontal bawah baris
                cs.append("0.85 0.82 0.79 RG 0.5 w\n");
                cs.append(marginX).append(" ").append(curY - rowHeight).append(" m ")
                        .append(marginX + usableWidth).append(" ").append(curY - rowHeight).append(" l S\n");

                // Teks tiap sel
                curX = marginX;
                cs.append("0.12 0.12 0.12 rg\n");
                for (int c = 0; c < colCount; c++) {
                    String rawVal = c < r.size() ? r.get(c) : "-";
                    String cellText = fitCellText(rawVal, colMaxChars[c]);
                    boolean rightAlign = isNumericColumn(cols.get(c));
                    int textX = rightAlign
                            ? (curX + colWidthsPt[c] - 5 - Math.round(cellText.length() * charWidth))
                            : (curX + 5);
                    cs.append("BT /F1 ").append(fontSize).append(" Tf ")
                            .append(textX).append(" ").append(curY - 13).append(" Td (")
                            .append(escapePdfLiteral(cellText)).append(") Tj ET\n");
                    curX += colWidthsPt[c];
                }

                curY -= rowHeight;
                rowIndex++;
                rowsOnThisPage++;
            }

            // --- Border Luar & Garis Vertikal Kolom ---
            int tableBottomY = curY;
            cs.append("0.70 0.66 0.62 RG 0.75 w\n");
            cs.append(marginX).append(" ").append(tableBottomY).append(" ")
                    .append(usableWidth).append(" ").append(tableTopY - tableBottomY).append(" re S\n");

            curX = marginX;
            for (int c = 0; c < colCount - 1; c++) {
                curX += colWidthsPt[c];
                cs.append(curX).append(" ").append(tableTopY).append(" m ")
                        .append(curX).append(" ").append(tableBottomY).append(" l S\n");
            }

            // --- Footer Nomor Halaman ---
            cs.append("0.45 0.45 0.45 rg\n");
            cs.append("BT /F1 8 Tf ").append(marginX).append(" 22 Td (")
                    .append(escapePdfLiteral("Dicetak dari ComPOS Manager  |  Halaman " + pageNum))
                    .append(") Tj ET\n");

            pageStreams.add(cs.toString());
            pageNum++;
            if (totalRows == 0) {
                break;
            }
        }

        // --- Rakit Struktur Objek PDF Multi-Halaman ---
        int numPages = pageStreams.size();
        // Objek:
        // 1: Catalog
        // 2: Pages
        // 3: Font Regular (/F1 Courier)
        // 4: Font Bold (/F2 Courier-Bold)
        // 5 .. 4+numPages: Page objects
        // 5+numPages .. 4+2*numPages: Content stream objects
        int totalObjs = 4 + (numPages * 2);
        String[] objs = new String[totalObjs + 1];

        StringBuilder kidsRef = new StringBuilder();
        for (int p = 0; p < numPages; p++) {
            kidsRef.append(5 + p).append(" 0 R ");
        }

        objs[1] = "1 0 obj\n<< /Type /Catalog /Pages 2 0 R >>\nendobj\n";
        objs[2] = "2 0 obj\n<< /Type /Pages /Kids [" + kidsRef.toString().trim() + "] /Count " + numPages
                + " >>\nendobj\n";
        objs[3] = "3 0 obj\n<< /Type /Font /Subtype /Type1 /BaseFont /Courier >>\nendobj\n";
        objs[4] = "4 0 obj\n<< /Type /Font /Subtype /Type1 /BaseFont /Courier-Bold >>\nendobj\n";

        for (int p = 0; p < numPages; p++) {
            int pageObjId = 5 + p;
            int contentObjId = 5 + numPages + p;
            byte[] streamBytes = pageStreams.get(p).getBytes(StandardCharsets.ISO_8859_1);

            objs[pageObjId] = pageObjId + " 0 obj\n<< /Type /Page /Parent 2 0 R /MediaBox [0 0 "
                    + pageWidth + " " + pageHeight + "] /Resources << /Font << /F1 3 0 R /F2 4 0 R >> >> /Contents "
                    + contentObjId + " 0 R >>\nendobj\n";

            objs[contentObjId] = contentObjId + " 0 obj\n<< /Length " + streamBytes.length + " >>\nstream\n"
                    + new String(streamBytes, StandardCharsets.ISO_8859_1)
                    + "endstream\nendobj\n";
        }

        StringBuilder pdf = new StringBuilder("%PDF-1.4\n");
        int[] offsets = new int[totalObjs + 1];
        for (int i = 1; i <= totalObjs; i++) {
            offsets[i] = pdf.length();
            pdf.append(objs[i]);
        }

        int xrefPos = pdf.length();
        pdf.append("xref\n0 ").append(totalObjs + 1).append("\n");
        pdf.append("0000000000 65535 f \n");
        for (int i = 1; i <= totalObjs; i++) {
            pdf.append(String.format("%010d 00000 n \n", offsets[i]));
        }
        pdf.append("trailer\n<< /Size ").append(totalObjs + 1).append(" /Root 1 0 R >>\nstartxref\n")
                .append(xrefPos).append("\n%%EOF");

        try (FileOutputStream fos = new FileOutputStream(target)) {
            fos.write(pdf.toString().getBytes(StandardCharsets.ISO_8859_1));
        }
    }

    private float[] getColumnRatios(String jenis, int colCount) {
        switch (jenis) {
            case "LAPORAN_HARIAN":
                // Tanggal | Jml Trx | Item Terjual | Tunai | QRIS | Total Omzet
                return new float[] { 0.16f, 0.12f, 0.14f, 0.19f, 0.19f, 0.20f };
            case "LAPORAN_MENU":
                // Kode Menu | Nama Menu | Kategori | Qty Terjual | Harga Rata-rata | Total Pendapatan
                return new float[] { 0.13f, 0.28f, 0.14f, 0.11f, 0.16f, 0.18f };
            case "LAPORAN_KASIR_METODE":
                // Nama Kasir | Username | Metode Bayar | Jml Trx | Total Cup | Total Omzet
                return new float[] { 0.24f, 0.15f, 0.15f, 0.12f, 0.14f, 0.20f };
            default:
                // LAPORAN_TRANSAKSI (8 kolom):
                // Kode Trx | Waktu | Pelanggan | Kasir | Metode | Item | Total | Status
                if (colCount == 8) {
                    return new float[] { 0.15f, 0.16f, 0.14f, 0.15f, 0.09f, 0.06f, 0.14f, 0.11f };
                }
                float[] even = new float[colCount];
                for (int i = 0; i < colCount; i++) {
                    even[i] = 1.0f / colCount;
                }
                return even;
        }
    }

    private boolean isNumericColumn(String headerName) {
        if (headerName == null) {
            return false;
        }
        String h = headerName.toLowerCase();
        return h.contains("rp") || h.contains("total") || h.contains("harga")
                || h.contains("omzet") || h.contains("pendapatan") || h.contains("tunai")
                || h.contains("qris") || h.contains("qty") || h.contains("jml")
                || h.contains("item") || h.contains("cup");
    }

    private String fitCellText(String text, int maxChars) {
        if (text == null) {
            return "";
        }
        String t = text.trim();
        if (t.length() <= maxChars) {
            return t;
        }
        if (maxChars <= 2) {
            return t.substring(0, maxChars);
        }
        return t.substring(0, maxChars - 2) + "..";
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