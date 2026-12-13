package model.manager;

import com.google.gson.JsonObject;
import java.util.ArrayList;
import java.util.List;

/**
 * Model hasil laporan penjualan pada Modul Manager.
 * Mewarisi {@link BaseManagerEntity} dengan enkapsulasi koleksi kolom & baris.
 */
public class LaporanResult extends BaseManagerEntity {

    private String jenis;
    private String judul;
    private String periode;
    private List<String> columns = new ArrayList<>();
    private List<JsonObject> rows = new ArrayList<>();

    public LaporanResult() {
        super();
    }

    public String getJenis() {
        return jenis != null ? jenis : "LAPORAN_TRANSAKSI";
    }

    public void setJenis(String jenis) {
        this.jenis = (jenis == null || jenis.trim().isEmpty()) ? "LAPORAN_TRANSAKSI" : jenis.trim();
        if (this.id == null || this.id.isBlank()) {
            setId(this.jenis);
        }
    }

    public String getJudul() {
        return judul != null ? judul : "Laporan Penjualan";
    }

    public void setJudul(String judul) {
        this.judul = (judul == null || judul.trim().isEmpty()) ? "Laporan Penjualan" : judul.trim();
    }

    public String getPeriode() {
        return periode != null ? periode : "-";
    }

    public void setPeriode(String periode) {
        this.periode = (periode == null || periode.trim().isEmpty()) ? "-" : periode.trim();
    }

    public List<String> getColumns() {
        return columns != null ? columns : new ArrayList<>();
    }

    public void setColumns(List<String> columns) {
        this.columns = columns != null ? new ArrayList<>(columns) : new ArrayList<>();
    }

    public List<JsonObject> getRows() {
        return rows != null ? rows : new ArrayList<>();
    }

    public void setRows(List<JsonObject> rows) {
        this.rows = rows != null ? new ArrayList<>(rows) : new ArrayList<>();
    }

    @Override
    public String getRingkasanInfo() {
        return getJudul() + " (" + getPeriode() + ") - " + getRows().size() + " baris";
    }

    @Override
    public boolean isValid() {
        return !getColumns().isEmpty();
    }
}
