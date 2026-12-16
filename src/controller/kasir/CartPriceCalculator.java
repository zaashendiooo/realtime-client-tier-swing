package controller.kasir;

import common.config.AppConfig;
import java.util.List;
import model.kasir.CartItem;

public class CartPriceCalculator {
    public int hitungTotalQty(List<CartItem> items) {
        if (items == null || items.isEmpty()) {
            return 0;
        }
        int count = 0;
        for (CartItem item : items) {
            if (item != null) {
                count += item.getQty();
            }
        }
        return count;
    }

    public long hitungSubtotal(List<CartItem> items) {
        if (items == null || items.isEmpty()) {
            return 0L;
        }
        long sum = 0L;
        for (CartItem item : items) {
            if (item != null) {
                sum += item.getSubtotal();
            }
        }
        return sum;
    }

    public long hitungPajakPb1(long subtotal) {
        return Math.round(Math.max(0L, subtotal) * AppConfig.PAJAK_PB1_RATE);
    }

    public long hitungTotalBayar(long subtotal, long pajak) {
        return Math.max(0L, subtotal) + Math.max(0L, pajak);
    }

    public long hitungTotalBayar(List<CartItem> items) {
        long subtotal = hitungSubtotal(items);
        long pajak = hitungPajakPb1(subtotal);
        return hitungTotalBayar(subtotal, pajak);
    }
}
