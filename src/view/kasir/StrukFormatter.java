package view.kasir;

import common.config.AppConfig;
import common.theme.ThemeConfig;
import java.util.Objects;
import model.kasir.DetailTransaksi;
import model.kasir.Transaksi;

public class StrukFormatter {
    private static final int DEFAULT_WIDTH = 42;

    private final int receiptWidth;

    public StrukFormatter() {
        this(DEFAULT_WIDTH);
    }

    public StrukFormatter(int receiptWidth) {
        this.receiptWidth = Math.max(24, receiptWidth);
    }

    public int getReceiptWidth() {
        return receiptWidth;
    }

    public String format(Transaksi transaksi) {
        Objects.requireNonNull(transaksi, "transaksi tidak boleh null");
        String line = "=".repeat(receiptWidth);
        String dash = "-".repeat(receiptWidth);
        StringBuilder sb = new StringBuilder();

        sb.append(centerText("ComPOS - KOPI KENANGAN", receiptWidth)).append('\n');
        sb.append(centerText(AppConfig.OUTLET_INFO, receiptWidth)).append('\n');
        sb.append(centerText(AppConfig.OUTLET_ADDRESS, receiptWidth)).append('\n');
        if (AppConfig.OUTLET_PHONE != null && !AppConfig.OUTLET_PHONE.isBlank()) {
            sb.append(centerText(AppConfig.OUTLET_PHONE, receiptWidth)).append('\n');
        }
        sb.append(line).append('\n');
        sb.append(String.format("%-11s: %s%n", "No. Nota", transaksi.getNoNota()));
        sb.append(String.format("%-11s: %s WIB%n", "Waktu", transaksi.getWaktuFormatted()));
        sb.append(String.format("%-11s: %s%n", "Kasir", transaksi.getNamaKasir()));
        sb.append(String.format("%-11s: %s%n", "Customer", transaksi.getNamaPelanggan()));
        sb.append(String.format("%-11s: %s%n", "Metode", transaksi.getMetodePembayaran()));
        sb.append(dash).append('\n');

        for (DetailTransaksi d : transaksi.getDetailItems()) {
            sb.append(d.getNamaMenu()).append('\n');
            if (d.getRingkasanVarian() != null && !d.getRingkasanVarian().isBlank()) {
                sb.append("  ").append(d.getRingkasanVarian()).append('\n');
            }
            if (d.getCatatan() != null && !d.getCatatan().isBlank()) {
                sb.append("  Catatan: ").append(d.getCatatan()).append('\n');
            }
            String leftQty = String.format("  %dx @ %s", d.getQty(), ThemeConfig.formatRupiah(d.getHargaSatuan()));
            String rightSub = ThemeConfig.formatRupiah(d.getSubtotal());
            sb.append(padColumns(leftQty, rightSub, receiptWidth)).append('\n');
        }

        sb.append(dash).append('\n');
        sb.append(padColumns("TOTAL BAYAR", ThemeConfig.formatRupiah(transaksi.getTotalBayar()), receiptWidth)).append('\n');
        sb.append(padColumns("Bayar (" + transaksi.getMetodePembayaran() + ")",
                ThemeConfig.formatRupiah(transaksi.getUangDiterima()), receiptWidth)).append('\n');
        sb.append(padColumns("Kembalian", ThemeConfig.formatRupiah(transaksi.getKembalian()), receiptWidth)).append('\n');
        sb.append(line).append('\n');
        sb.append(centerText("Status: " + transaksi.getStatus(), receiptWidth)).append('\n');
        sb.append(centerText("Terima kasih & selamat menikmati!", receiptWidth)).append('\n');
        return sb.toString();
    }

    public String padColumns(String left, String right, int width) {
        String safeLeft = left != null ? left : "";
        String safeRight = right != null ? right : "";
        int spaces = Math.max(1, width - safeLeft.length() - safeRight.length());
        return safeLeft + " ".repeat(spaces) + safeRight;
    }

    public String centerText(String text, int width) {
        if (text == null) {
            return "";
        }
        if (text.length() >= width) {
            return text;
        }
        int leftPad = (width - text.length()) / 2;
        return " ".repeat(leftPad) + text;
    }
}
