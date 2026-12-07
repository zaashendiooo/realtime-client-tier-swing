package api.barista;

import common.api.ApiClient;
import common.config.AppConfig;
import java.util.Arrays;
import java.util.List;
import model.barista.AntreanOrder;

/**
 * Skeleton API Client untuk rekan tim Modul Barista (/barista/antrean).
 */
public class BaristaApiClient {

    public List<AntreanOrder> fetchAntreanAktif() throws Exception {
        if (!AppConfig.USE_MOCK_DATA) {
            // Rekan tim dapat mengaktifkan pemanggilan endpoint PHP REST API di sini
            ApiClient.get("/barista/antrean");
        }
        return Arrays.asList(
                new AntreanOrder("TRX-20261207-004", "13:42 WIB", "1x Kopi Kenangan Mantan (Large)", "Diproses", "Neza Shendio"),
                new AntreanOrder("TRX-20261207-005", "13:45 WIB", "2x Matcha Latte (Less Sugar)", "Menunggu", "Neza Shendio"));
    }
}
