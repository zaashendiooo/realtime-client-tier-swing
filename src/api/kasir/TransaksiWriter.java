package api.kasir;

import model.kasir.Transaksi;

public interface TransaksiWriter {
    Transaksi saveTransaksi(Transaksi transaksi) throws Exception;

    default String peekNextInvoiceNumber() {
        return TransaksiApiClient.peekNextNoNota();
    }

    default String nextInvoiceNumber() {
        return TransaksiApiClient.generateNextNoNota();
    }
}
