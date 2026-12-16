package model.kasir;

public interface PembayaranStrategy {
    String getNamaMetode();

    void validasi(long totalBayar, long uangDiterima);

    boolean isNominalValid(long totalBayar, long uangDiterima);

    long hitungUangDiterima(long totalBayar, long uangDiterima);

    long hitungKembalian(long totalBayar, long uangDiterima);

    default boolean requiresCashInput() {
        return false;
    }
}
