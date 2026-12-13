package api.manager;

import java.util.List;
import model.kasir.MenuItem;

/**
 * Kontrak API tersegregasi khusus untuk operasi CRUD Master Menu pada Modul Manager (ISP).
 */
public interface IManagerMenuApi {

    List<MenuItem> fetchMenus(String kategori, String keyword) throws Exception;

    MenuItem createMenu(MenuItem item) throws Exception;

    MenuItem updateMenu(String id, MenuItem item) throws Exception;

    void deleteMenu(String id) throws Exception;
}
