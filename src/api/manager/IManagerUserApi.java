package api.manager;

import java.util.List;
import model.manager.KaryawanAccount;

/**
 * Kontrak API tersegregasi khusus untuk operasi CRUD Kelola Pengguna pada Modul Manager (ISP).
 */
public interface IManagerUserApi {

    List<KaryawanAccount> fetchUsers(String role, String keyword) throws Exception;

    KaryawanAccount createUser(KaryawanAccount account) throws Exception;

    KaryawanAccount updateUser(String id, KaryawanAccount account) throws Exception;

    void deleteUser(String id) throws Exception;
}
