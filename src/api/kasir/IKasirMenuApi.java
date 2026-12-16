package api.kasir;

import java.util.List;
import model.kasir.CartItem;
import model.kasir.Kategori;
import model.kasir.MenuItem;

public interface IKasirMenuApi {
    List<Kategori> fetchAllKategori();

    List<MenuItem> fetchAllMenu() throws Exception;

    void deductStock(List<CartItem> items);
}
