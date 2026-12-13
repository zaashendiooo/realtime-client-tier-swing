package api.manager;

import model.manager.LaporanResult;

/**
 * Kontrak API tersegregasi khusus untuk pengambilan laporan penjualan Manager (ISP).
 */
public interface IManagerReportApi {

    LaporanResult fetchLaporan(String jenis, String startDate, String endDate) throws Exception;
}
