package api.kasir;

import java.time.LocalDate;
import java.util.List;
import model.kasir.MetodePembayaran;
import model.kasir.Transaksi;
import model.kasir.TransaksiPageResponse;

public interface IKasirTransaksiApi {
    List<MetodePembayaran> fetchMetodePembayaran();

    TransaksiPageResponse fetchTransaksiPage(int page, int limit) throws Exception;

    TransaksiPageResponse fetchTransaksiPage(
            int page,
            int limit,
            String noNota,
            String metode,
            LocalDate dari,
            LocalDate sampai) throws Exception;

    List<Transaksi> fetchAllTransaksi() throws Exception;

    Transaksi saveTransaksi(Transaksi transaksi) throws Exception;
}
