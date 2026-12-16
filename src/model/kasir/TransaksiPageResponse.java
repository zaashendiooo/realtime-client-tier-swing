package model.kasir;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class TransaksiPageResponse extends BaseKasirEntity {
    private List<Transaksi> items = new ArrayList<>();
    private long totalItems;
    private int currentPage;
    private int totalPages;
    private int pageSize;

    public TransaksiPageResponse() {
        super();
    }

    public TransaksiPageResponse(
            List<Transaksi> items,
            long totalItems,
            int currentPage,
            int totalPages,
            int pageSize) {
        super();
        setItems(items);
        setTotalItems(totalItems);
        setCurrentPage(currentPage);
        setTotalPages(totalPages);
        setPageSize(pageSize);
    }

    public List<Transaksi> getItems() {
        return items != null ? Collections.unmodifiableList(items) : Collections.emptyList();
    }

    public void setItems(List<Transaksi> items) {
        this.items = items != null ? new ArrayList<>(items) : new ArrayList<>();
    }

    public long getTotalItems() {
        return totalItems;
    }

    public void setTotalItems(long totalItems) {
        this.totalItems = Math.max(0L, totalItems);
    }

    public int getCurrentPage() {
        return currentPage;
    }

    public void setCurrentPage(int currentPage) {
        this.currentPage = Math.max(1, currentPage);
    }

    public int getTotalPages() {
        return totalPages;
    }

    public void setTotalPages(int totalPages) {
        this.totalPages = Math.max(1, totalPages);
    }

    public int getPageSize() {
        return pageSize;
    }

    public void setPageSize(int pageSize) {
        this.pageSize = Math.max(1, pageSize);
    }

    @Override
    public String getEntityIdentifier() {
        return currentPage + "/" + totalPages;
    }

    @Override
    public String getRingkasanInfo() {
        return "Halaman " + currentPage + "/" + totalPages + " (" + totalItems + " transaksi)";
    }

    @Override
    public boolean isValid() {
        return currentPage >= 1 && totalPages >= 1 && totalItems >= 0L;
    }
}
