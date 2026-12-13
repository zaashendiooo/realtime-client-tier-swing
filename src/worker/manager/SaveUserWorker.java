package worker.manager;

import api.manager.IManagerUserApi;
import java.util.Objects;
import java.util.function.Consumer;
import model.manager.KaryawanAccount;

/**
 * SwingWorker asinkron untuk menyimpan (tambah/ubah) akun pengguna Manager.
 * Bergantung pada abstraksi {@link IManagerUserApi} (DIP & ISP).
 */
public class SaveUserWorker extends BaseManagerWorker<KaryawanAccount> {

    private final IManagerUserApi userApi;
    private final KaryawanAccount account;
    private final boolean isEdit;

    public SaveUserWorker(
            IManagerUserApi userApi,
            KaryawanAccount account,
            boolean isEdit,
            Consumer<KaryawanAccount> onSuccess,
            Consumer<String> onError) {
        super(onSuccess, onError, "Gagal menyimpan data pengguna");
        this.userApi = Objects.requireNonNull(userApi, "userApi tidak boleh null");
        this.account = Objects.requireNonNull(account, "account tidak boleh null");
        this.isEdit = isEdit;
    }

    @Override
    protected KaryawanAccount doInBackground() throws Exception {
        return isEdit ? userApi.updateUser(account.getId(), account) : userApi.createUser(account);
    }
}
