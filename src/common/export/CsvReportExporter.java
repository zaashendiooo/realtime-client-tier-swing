package common.export;

import com.google.gson.JsonObject;
import java.io.File;
import java.io.FileOutputStream;
import java.io.OutputStreamWriter;
import java.io.PrintWriter;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import model.manager.LaporanResult;

/**
 * Implementasi {@link ReportExporter} untuk mengekspor laporan ke format CSV (Excel-friendly dengan pemisah titik koma).
 */
public class CsvReportExporter implements ReportExporter {

    @Override
    public String getFileExtension() {
        return "csv";
    }

    @Override
    public void export(File targetFile, LaporanResult report) throws Exception {
        if (targetFile == null) {
            throw new IllegalArgumentException("Berkas tujuan CSV tidak boleh null.");
        }
        if (report == null) {
            throw new IllegalArgumentException("Data laporan tidak boleh null.");
        }

        try (PrintWriter out = new PrintWriter(
                new OutputStreamWriter(new FileOutputStream(targetFile), StandardCharsets.UTF_8))) {
            out.println("sep=;");
            out.println(String.join(";", report.getColumns()));
            for (JsonObject row : report.getRows()) {
                List<Object> vals = ReportRowMapper.extractOrderedValues(report.getJenis(), row);
                List<String> clean = new ArrayList<>(vals.size());
                for (Object v : vals) {
                    clean.add(String.valueOf(v).replace(";", ","));
                }
                out.println(String.join(";", clean));
            }
        }
    }
}
