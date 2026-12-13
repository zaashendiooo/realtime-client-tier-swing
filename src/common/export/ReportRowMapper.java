package common.export;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import common.theme.ThemeConfig;
import java.util.ArrayList;
import java.util.List;

/**
 * Pemeta baris JSON {@code LaporanResult} menjadi urutan nilai kolom sesuai jenis laporan.
 * Dipakai bersama oleh {@code LaporanPenjualanPanel}, {@link CsvReportExporter}, dan {@link PdfReportExporter}
 * agar tidak terjadi duplikasi logika pemetaan kolom.
 */
public final class ReportRowMapper {

    private ReportRowMapper() {
    }

    public static List<Object> extractOrderedValues(String jenis, JsonObject row) {
        List<Object> list = new ArrayList<>();
        String safeJenis = jenis != null ? jenis : "LAPORAN_TRANSAKSI";
        switch (safeJenis) {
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

    private static String str(JsonObject obj, String key) {
        if (obj == null || !obj.has(key) || obj.get(key).isJsonNull()) {
            return "-";
        }
        JsonElement el = obj.get(key);
        return el.isJsonPrimitive() ? el.getAsString() : el.toString();
    }

    private static int numInt(JsonObject obj, String key) {
        try {
            return (int) Math.round(Double.parseDouble(str(obj, key)));
        } catch (Exception e) {
            return 0;
        }
    }

    private static long numLong(JsonObject obj, String key) {
        try {
            return Math.round(Double.parseDouble(str(obj, key)));
        } catch (Exception e) {
            return 0L;
        }
    }
}
