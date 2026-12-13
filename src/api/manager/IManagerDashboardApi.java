package api.manager;

import model.manager.RingkasanOmzet;

/**
 * Kontrak API tersegregasi khusus untuk pengambilan data ringkasan dashboard Manager (ISP).
 */
public interface IManagerDashboardApi {

    RingkasanOmzet fetchRingkasanOmzet() throws Exception;
}
