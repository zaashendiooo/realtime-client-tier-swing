package api.manager;

import common.api.ApiClient;
import common.config.AppConfig;
import model.manager.RingkasanOmzet;

/**
 * Skeleton API Client untuk rekan tim Modul Manager (/manager/dashboard).
 */
public class ManagerApiClient {

    public RingkasanOmzet fetchRingkasanOmzet() throws Exception {
        if (!AppConfig.USE_MOCK_DATA) {
            String json = ApiClient.get("/manager/dashboard");
            RingkasanOmzet remote = ApiClient.getGson().fromJson(json, RingkasanOmzet.class);
            if (remote != null) {
                return remote;
            }
        }
        return new RingkasanOmzet(205700L, 4, "Kopi Kenangan Mantan", 12.5);
    }
}
