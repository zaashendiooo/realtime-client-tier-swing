package common.export;

import com.google.gson.JsonObject;
import java.io.File;
import java.io.FileOutputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import model.manager.LaporanResult;

/**
 * Implementasi {@link ReportExporter} untuk merender laporan penjualan ke format PDF 1.4
 * berukuran A4 Landscape multi-halaman.
 */
public class PdfReportExporter implements ReportExporter {

    @Override
    public String getFileExtension() {
        return "pdf";
    }

    @Override
    public void export(File targetFile, LaporanResult report) throws Exception {
        if (targetFile == null) {
            throw new IllegalArgumentException("Berkas tujuan PDF tidak boleh null.");
        }
        if (report == null) {
            throw new IllegalArgumentException("Data laporan tidak boleh null.");
        }

        // A4 Landscape: 842 x 595 pt (lebar jauh lebih lega untuk tabel 6-8 kolom)
        final int pageWidth = 842;
        final int pageHeight = 595;
        final int marginX = 36;
        final int usableWidth = pageWidth - (marginX * 2); // 770 pt

        List<String> cols = report.getColumns();
        int colCount = cols.size();
        float[] colRatios = getColumnRatios(report.getJenis(), colCount);

        // Konversi rasio ke lebar poin & jumlah karakter maksimum per kolom (Courier 8.5pt -> ~5.1pt/char)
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
            List<Object> vals = ReportRowMapper.extractOrderedValues(report.getJenis(), row);
            List<String> strRow = new ArrayList<>(vals.size());
            for (Object v : vals) {
                strRow.add(sanitizePdfText(String.valueOf(v)));
            }
            rowsData.add(strRow);
        }

        // Bagi baris data ke beberapa halaman secara dinamis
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

        try (FileOutputStream fos = new FileOutputStream(targetFile)) {
            fos.write(pdf.toString().getBytes(StandardCharsets.ISO_8859_1));
        }
    }

    private float[] getColumnRatios(String jenis, int colCount) {
        switch (jenis) {
            case "LAPORAN_HARIAN":
                return new float[] { 0.16f, 0.12f, 0.14f, 0.19f, 0.19f, 0.20f };
            case "LAPORAN_MENU":
                return new float[] { 0.13f, 0.28f, 0.14f, 0.11f, 0.16f, 0.18f };
            case "LAPORAN_KASIR_METODE":
                return new float[] { 0.24f, 0.15f, 0.15f, 0.12f, 0.14f, 0.20f };
            default:
                if (colCount == 8) {
                    return new float[] { 0.15f, 0.16f, 0.14f, 0.15f, 0.09f, 0.06f, 0.14f, 0.11f };
                }
                float[] even = new float[Math.max(1, colCount)];
                for (int i = 0; i < even.length; i++) {
                    even[i] = 1.0f / even.length;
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
}
