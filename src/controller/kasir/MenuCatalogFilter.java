package controller.kasir;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.function.ToIntFunction;
import model.kasir.MenuItem;

public class MenuCatalogFilter {
    public List<MenuItem> filterAndSort(
            List<MenuItem> sourceMenus,
            String activeCategory,
            String searchKeyword,
            ToIntFunction<MenuItem> stockProvider) {
        if (sourceMenus == null || sourceMenus.isEmpty()) {
            return Collections.emptyList();
        }
        String category = activeCategory != null ? activeCategory : "Semua";
        String q = searchKeyword != null ? searchKeyword.trim().toLowerCase() : "";
        ToIntFunction<MenuItem> safeStockProvider = stockProvider != null ? stockProvider : MenuItem::getStok;

        List<MenuItem> result = new ArrayList<>();
        for (MenuItem item : sourceMenus) {
            if (item == null) {
                continue;
            }
            boolean matchCategory = "Semua".equalsIgnoreCase(category)
                    || category.equalsIgnoreCase(item.getKategori());
            boolean matchQuery = q.isEmpty()
                    || (item.getNamaMenu() != null && item.getNamaMenu().toLowerCase().contains(q))
                    || (item.getKodeMenu() != null && item.getKodeMenu().toLowerCase().contains(q));
            if (matchCategory && matchQuery) {
                result.add(item);
            }
        }
        result.sort(Comparator.comparingInt(item -> safeStockProvider.applyAsInt(item) > 0 ? 0 : 1));
        return Collections.unmodifiableList(result);
    }
}
