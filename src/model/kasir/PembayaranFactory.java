package model.kasir;

public final class PembayaranFactory {
    private static final PembayaranStrategy TUNAI = new PembayaranTunai();
    private static final PembayaranStrategy QRIS = new PembayaranQris();

    private PembayaranFactory() {
    }

    public static PembayaranStrategy create(String metodePembayaran) {
        if (metodePembayaran != null && "QRIS".equalsIgnoreCase(metodePembayaran.trim())) {
            return QRIS;
        }
        return TUNAI;
    }

    public static PembayaranStrategy create(MetodePembayaran metode) {
        return create(metode != null ? metode.getNamaMetode() : null);
    }
}
