package worker.manager;

import api.manager.IManagerUserApi;
import java.util.List;
import java.util.Objects;
import java.util.function.Consumer;
import model.manager.KaryawanAccount;

/**
 * SwingWorker asinkron untuk memuat daftar pengguna/karyawan Manager.
 * Bergantung pada abstraksi {@link IManagerUserApi} (DIP & ISP).
 */
public class LoadUsersWorker extends BaseManagerWorker<List<KaryawanAccount>> {

    private final IManagerUserApi userApi;
    private final String role;
    private final String keyword;

    public LoadUsersWorker(
            IManagerUserApi userApi,
            String role,
            String keyword,
            Consumer<List<KaryawanAccount>> onSuccess,
            Consumer<String> onError) {
        super(onSuccess, onError, "Gagal memuat data pengguna");
        this.userApi = Objects.requireNonNull(userApi, "userApi tidak boleh null");
        this.role = role;
        this.keyword = keyword;
    }

    @Override
    protected List<KaryawanAccount> doInBackground() throws Exception {
        return userApi.fetchUsers(role, keyword);
    }
}
