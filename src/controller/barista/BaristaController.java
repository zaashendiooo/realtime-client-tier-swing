package controller.barista;

import api.barista.BaristaApiClient;
import java.util.List;
import java.util.function.Consumer;
import model.barista.AntreanOrder;
import worker.barista.LoadAntreanWorker;

/**
 * Skeleton controller Modul Barista untuk diisi oleh rekan tim A.
 */
public class BaristaController {

    private final BaristaApiClient apiClient = new BaristaApiClient();

    public void loadAntrean(Consumer<List<AntreanOrder>> onLoaded) {
        new LoadAntreanWorker(apiClient, onLoaded).execute();
    }
}
