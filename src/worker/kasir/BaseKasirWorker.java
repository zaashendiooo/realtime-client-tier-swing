package worker.kasir;

import common.api.ApiClient;
import java.util.function.Consumer;
import javax.swing.SwingWorker;

public abstract class BaseKasirWorker<T> extends SwingWorker<T, Void> {
    private final Consumer<String> onError;
    private final String errorPrefix;

    protected BaseKasirWorker(String errorPrefix) {
        this(errorPrefix, null);
    }

    protected BaseKasirWorker(String errorPrefix, Consumer<String> onError) {
        this.errorPrefix = errorPrefix != null ? errorPrefix : "Operasi gagal";
        this.onError = onError;
    }

    protected abstract T executeBackgroundTask() throws Exception;

    protected abstract void onTaskSuccess(T result);

    @Override
    protected final T doInBackground() throws Exception {
        return executeBackgroundTask();
    }

    @Override
    protected final void done() {
        if (isCancelled()) {
            return;
        }
        try {
            T result = get();
            onTaskSuccess(result);
        } catch (Exception ex) {
            ex.printStackTrace();
            onTaskError(ex);
        }
    }

    protected void onTaskError(Exception ex) {
        if (onError != null) {
            onError.accept(ApiClient.formatWorkerError(errorPrefix, ex));
        }
    }
}
