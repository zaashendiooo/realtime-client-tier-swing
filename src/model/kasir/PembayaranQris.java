package model.kasir;

public class PembayaranQris extends BasePembayaran {
    public PembayaranQris() {
        super("QRIS");
    }

    @Override
    public void validasi(long totalBayar, long uangDiterima) {
        if (totalBayar < 0L) {
            throw new IllegalArgumentException("Total pembayaran tidak valid.");
        }
    }

    @Override
    public long hitungUangDiterima(long totalBayar, long uangDiterima) {
        return sanitizeNominal(totalBayar);
    }

    @Override
    public long hitungKembalian(long totalBayar, long uangDiterima) {
        return 0L;
    }
}
