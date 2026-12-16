package api.kasir;

import java.util.List;
import model.kasir.Kategori;
import model.kasir.MenuItem;

public interface MenuReader {
    List<MenuItem> fetchAllMenu() throws Exception;

    List<Kategori> fetchAllKategori();
}
