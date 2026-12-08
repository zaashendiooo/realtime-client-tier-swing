package model.barista;

import java.util.ArrayList;
import java.util.List;

/**
 * DTO respons endpoint GET /api/barista/antrean yang memuat antrean aktif,
 * pesanan selesai hari ini, dan ringkasan hitungan status.
 */
public class AntreanResponse {

    private List<AntreanOrder> activeOrders = new ArrayList<>();
    private List<AntreanOrder> completedOrders = new ArrayList<>();
    private Summary summary = new Summary();

    public AntreanResponse() {
    }

    public AntreanResponse(
            List<AntreanOrder> activeOrders,
            List<AntreanOrder> completedOrders,
            Summary summary) {
        this.activeOrders = activeOrders != null ? activeOrders : new ArrayList<>();
        this.completedOrders = completedOrders != null ? completedOrders : new ArrayList<>();
        this.summary = summary != null ? summary : new Summary();
    }

    public List<AntreanOrder> getActiveOrders() {
        return activeOrders != null ? activeOrders : new ArrayList<>();
    }

    public void setActiveOrders(List<AntreanOrder> activeOrders) {
        this.activeOrders = activeOrders != null ? activeOrders : new ArrayList<>();
    }

    public List<AntreanOrder> getCompletedOrders() {
        return completedOrders != null ? completedOrders : new ArrayList<>();
    }

    public void setCompletedOrders(List<AntreanOrder> completedOrders) {
        this.completedOrders = completedOrders != null ? completedOrders : new ArrayList<>();
    }

    public Summary getSummary() {
        return summary != null ? summary : new Summary();
    }

    public void setSummary(Summary summary) {
        this.summary = summary != null ? summary : new Summary();
    }

    public static class Summary {
        private int menunggu;
        private int diproses;
        private int siapDiambil;
        private int selesaiHariIni;
        private int totalAktif;

        public Summary() {
        }

        public int getMenunggu() {
            return menunggu;
        }

        public void setMenunggu(int menunggu) {
            this.menunggu = menunggu;
        }

        public int getDiproses() {
            return diproses;
        }

        public void setDiproses(int diproses) {
            this.diproses = diproses;
        }

        public int getSiapDiambil() {
            return siapDiambil;
        }

        public void setSiapDiambil(int siapDiambil) {
            this.siapDiambil = siapDiambil;
        }

        public int getSelesaiHariIni() {
            return selesaiHariIni;
        }

        public void setSelesaiHariIni(int selesaiHariIni) {
            this.selesaiHariIni = selesaiHariIni;
        }

        public int getTotalAktif() {
            return totalAktif;
        }

        public void setTotalAktif(int totalAktif) {
            this.totalAktif = totalAktif;
        }
    }
}
