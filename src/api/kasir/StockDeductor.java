package api.kasir;

import java.util.List;
import model.kasir.CartItem;

public interface StockDeductor {
    void deductStock(List<CartItem> items);
}
