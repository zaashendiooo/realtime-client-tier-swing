package model.kasir;

public final class PembayaranFactory {
    private static final PembayaranRegistry DEFAULT_REGISTRY = PembayaranRegistry.createDefault();

    private PembayaranFactory() {
    }

    public static PembayaranStrategy create(String metodePembayaran) {
        return DEFAULT_REGISTRY.resolve(metodePembayaran);
    }

    public static PembayaranStrategy create(MetodePembayaran metode) {
        return create(metode != null ? metode.getNamaMetode() : null);
    }
}
