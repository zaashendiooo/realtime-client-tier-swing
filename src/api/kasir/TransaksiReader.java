package api.kasir;

import java.time.LocalDate;
import java.util.List;
import model.kasir.MetodePembayaran;
import model.kasir.Transaksi;
import model.kasir.TransaksiPageResponse;

public interface TransaksiReader {
    List<Transaksi> fetchAllTransaksi() throws Exception;

    TransaksiPageResponse fetchTransaksiPage(int page, int limit) throws Exception;

    TransaksiPageResponse fetchTransaksiPage(
            int page,
            int limit,
            String noNota,
            String metode,
            LocalDate dari,
            LocalDate sampai) throws Exception;

    List<MetodePembayaran> fetchMetodePembayaran();
}
