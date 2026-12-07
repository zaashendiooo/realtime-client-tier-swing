package model.manager;

import com.google.gson.JsonObject;
import java.util.ArrayList;
import java.util.List;

public class LaporanResult {
    private String jenis;
    private String judul;
    private String periode;
    private List<String> columns = new ArrayList<>();
    private List<JsonObject> rows = new ArrayList<>();

    public String getJenis() {
        return jenis != null ? jenis : "LAPORAN_TRANSAKSI";
    }

    public String getJudul() {
        return judul != null ? judul : "Laporan Penjualan";
    }

    public String getPeriode() {
        return periode != null ? periode : "-";
    }

    public List<String> getColumns() {
        return columns != null ? columns : new ArrayList<>();
    }

    public List<JsonObject> getRows() {
        return rows != null ? rows : new ArrayList<>();
    }
}
