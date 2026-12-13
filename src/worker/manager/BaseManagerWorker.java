package worker.manager;

import common.api.ApiClient;
import java.util.function.Consumer;
import javax.swing.SwingWorker;

/**
 * Kelas dasar abstrak untuk seluruh {@link SwingWorker} pada Modul Manager.
 * Menyediakan penanganan callback {@code onSuccess} dan {@code onError} secara seragam.
 *
 * @param <T> Tipe hasil operasi asinkron.
 */
public abstract class BaseManagerWorker<T> extends SwingWorker<T, Void> {

    private final Consumer<T> onSuccess;
    private final Consumer<String> onError;
    private final String errorPrefix;

    protected BaseManagerWorker(Consumer<T> onSuccess, Consumer<String> onError, String errorPrefix) {
        this.onSuccess = onSuccess;
        this.onError = onError;
        this.errorPrefix = errorPrefix;
    }

    @Override
    protected void done() {
        try {
            T result = get();
            if (onSuccess != null) {
                onSuccess.accept(result);
            }
        } catch (Exception ex) {
            if (onError != null) {
                onError.accept(ApiClient.formatWorkerError(errorPrefix, ex));
            }
        }
    }
}
