package model.kasir;

public class PembayaranTunai extends BasePembayaran {
    public PembayaranTunai() {
        super("Tunai");
    }

    @Override
    public void validasi(long totalBayar, long uangDiterima) {
        if (totalBayar < 0L) {
            throw new IllegalArgumentException("Total pembayaran tidak valid.");
        }
        if (uangDiterima < sanitizeNominal(totalBayar)) {
            throw new IllegalArgumentException("Uang diterima kurang dari total pembayaran.");
        }
    }

    @Override
    public long hitungUangDiterima(long totalBayar, long uangDiterima) {
        return sanitizeNominal(uangDiterima);
    }

    @Override
    public long hitungKembalian(long totalBayar, long uangDiterima) {
        return Math.max(0L, uangDiterima - sanitizeNominal(totalBayar));
    }

    @Override
    public boolean requiresCashInput() {
        return true;
    }
}
