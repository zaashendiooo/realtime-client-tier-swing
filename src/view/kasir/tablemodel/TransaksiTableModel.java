package view.kasir.tablemodel;

import common.theme.ThemeConfig;
import java.util.ArrayList;
import java.util.List;
import javax.swing.table.AbstractTableModel;
import model.kasir.Transaksi;

/**
 * AbstractTableModel untuk menampilkan daftar riwayat transaksi (8 kolom) di JTable.
 */
public class TransaksiTableModel extends AbstractTableModel {

    private static final String[] COLUMNS = {
            "Nomor Nota", "Waktu (WIB)", "Customer", "Kasir", "Metode", "Status", "Total", "Aksi"
    };

    private final List<Transaksi> rows = new ArrayList<>();

    public void setRows(List<Transaksi> data) {
        rows.clear();
        if (data != null) {
            rows.addAll(data);
        }
        fireTableDataChanged();
    }

    public Transaksi getTransaksiAt(int rowIndex) {
        if (rowIndex >= 0 && rowIndex < rows.size()) {
            return rows.get(rowIndex);
        }
        return null;
    }

    public boolean updateStatusByNoNota(String noNota, String newStatus) {
        if (noNota == null || noNota.isBlank() || newStatus == null || newStatus.isBlank()) {
            return false;
        }
        for (int i = 0; i < rows.size(); i++) {
            Transaksi trx = rows.get(i);
            if (noNota.equalsIgnoreCase(trx.getNoNota())) {
                trx.setStatus(newStatus);
                fireTableCellUpdated(i, 5);
                return true;
            }
        }
        return false;
    }

    @Override
    public int getRowCount() {
        return rows.size();
    }

    @Override
    public int getColumnCount() {
        return COLUMNS.length;
    }

    @Override
    public String getColumnName(int column) {
        return COLUMNS[column];
    }

    @Override
    public Object getValueAt(int rowIndex, int columnIndex) {
        Transaksi trx = rows.get(rowIndex);
        switch (columnIndex) {
            case 0:
                return trx.getNoNota();
            case 1:
                return trx.getWaktuFormatted();
            case 2:
                return trx.getNamaPelanggan();
            case 3:
                return trx.getNamaKasir();
            case 4:
                return trx.getMetodePembayaran();
            case 5:
                return trx.getStatus();
            case 6:
                return ThemeConfig.formatRupiah(trx.getTotalBayar());
            case 7:
                return "Struk";
            default:
                return "";
        }
    }

    @Override
    public boolean isCellEditable(int rowIndex, int columnIndex) {
        return false;
    }
}
