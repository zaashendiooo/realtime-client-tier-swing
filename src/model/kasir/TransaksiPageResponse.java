package model.kasir;

import java.util.ArrayList;
import java.util.List;

/**
 * DTO hasil server-side pagination riwayat transaksi dari Application-Tier PHP.
 */
public class TransaksiPageResponse {

    private List<Transaksi> items = new ArrayList<>();
    private long totalItems;
    private int currentPage;
    private int totalPages;
    private int pageSize;

    public TransaksiPageResponse() {
    }

    public TransaksiPageResponse(
            List<Transaksi> items,
            long totalItems,
            int currentPage,
            int totalPages,
            int pageSize) {
        this.items = items != null ? new ArrayList<>(items) : new ArrayList<>();
        this.totalItems = totalItems;
        this.currentPage = currentPage;
        this.totalPages = totalPages;
        this.pageSize = pageSize;
    }

    public List<Transaksi> getItems() {
        if (items == null) {
            items = new ArrayList<>();
        }
        return items;
    }

    public void setItems(List<Transaksi> items) {
        this.items = items != null ? items : new ArrayList<>();
    }

    public long getTotalItems() {
        return totalItems;
    }

    public void setTotalItems(long totalItems) {
        this.totalItems = totalItems;
    }

    public int getCurrentPage() {
        return currentPage;
    }

    public void setCurrentPage(int currentPage) {
        this.currentPage = currentPage;
    }

    public int getTotalPages() {
        return totalPages;
    }

    public void setTotalPages(int totalPages) {
        this.totalPages = totalPages;
    }

    public int getPageSize() {
        return pageSize;
    }

    public void setPageSize(int pageSize) {
        this.pageSize = pageSize;
    }
}
