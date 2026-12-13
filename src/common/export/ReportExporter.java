package common.export;

import java.io.File;
import model.manager.LaporanResult;

/**
 * Kontrak ekspor laporan penjualan ke berbagai format berkas (CSV, PDF, dll).
 * Mendukung Single Responsibility Principle (SRP) dan Open/Closed Principle (OCP).
 */
public interface ReportExporter {

    /**
     * Mengekspor data laporan ke berkas tujuan.
     */
    void export(File targetFile, LaporanResult report) throws Exception;

    /**
     * Mengembalikan ekstensi berkas tanpa titik (misal: "csv", "pdf").
     */
    String getFileExtension();
}
