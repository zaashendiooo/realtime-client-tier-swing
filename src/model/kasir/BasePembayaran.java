package model.kasir;

public abstract class BasePembayaran implements PembayaranStrategy {
    private final String namaMetode;

    protected BasePembayaran(String namaMetode) {
        this.namaMetode = (namaMetode != null && !namaMetode.trim().isEmpty())
                ? namaMetode.trim()
                : "Tunai";
    }

    @Override
    public String getNamaMetode() {
        return namaMetode;
    }

    protected long sanitizeNominal(long nominal) {
        return Math.max(0L, nominal);
    }

    @Override
    public boolean isNominalValid(long totalBayar, long uangDiterima) {
        try {
            validasi(totalBayar, uangDiterima);
            return true;
        } catch (IllegalArgumentException ex) {
            return false;
        }
    }
}
