package view.barista;

import common.theme.RoundedPanel;
import common.theme.ThemeConfig;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.border.EmptyBorder;
import model.kasir.DetailTransaksi;
import model.kasir.Transaksi;
import net.miginfocom.swing.MigLayout;

/**
 * Panel Antrean Barista (Modul Barista).
 * Menampilkan wireframe 3 kolom antrean sekaligus menerima pembaruan tiket pesanan
 * real-time via WebSocket tanpa konflik struktur dengan kode tim Barista.
 */
public class AntreanBaristaPanel extends JPanel {

    private JLabel lblTitle;
    private JPanel waitingListPanel;
    private JPanel brewingListPanel;
    private JPanel readyListPanel;

    private final Map<String, Transaksi> liveOrders = new LinkedHashMap<>();

    public AntreanBaristaPanel() {
        setBackground(ThemeConfig.BG_CANVAS);
        setLayout(new MigLayout("wrap 1, insets 20 24 20 24, gapy 16, fill", "[grow, fill]", "[]8[]12[grow, fill]"));

        initHeader();
        initDevBanner();
        initWireframeCards();
    }

    private void initHeader() {
        JPanel header = new JPanel(new MigLayout("wrap 1, insets 0, gap 2"));
        header.setOpaque(false);

        lblTitle = new JLabel("Antrean Barista");
        lblTitle.setFont(ThemeConfig.FONT_TITLE);
        lblTitle.setForeground(ThemeConfig.TEXT_PRIMARY);

        JLabel lblSub = new JLabel("Board antrean pesanan minuman real-time dari Terminal Kasir melalui WebSocket.");
        lblSub.setFont(ThemeConfig.FONT_SUBTITLE);
        lblSub.setForeground(ThemeConfig.TEXT_SECONDARY);

        header.add(lblTitle);
        header.add(lblSub);
        add(header);
    }

    private void initDevBanner() {
        RoundedPanel banner = new RoundedPanel(12, ThemeConfig.PRIMARY_SAND_TINT, ThemeConfig.PRIMARY_SAND, 1.0f);
        banner.setLayout(new BorderLayout(12, 4));
        banner.setBorder(new EmptyBorder(14, 16, 14, 16));

        JLabel lblBadge = new JLabel("Area Kerja Modul Barista — Terhubung WebSocket Live");
        lblBadge.setFont(ThemeConfig.FONT_BODY_BOLD);
        lblBadge.setForeground(ThemeConfig.SECONDARY_TERRA);

        JLabel lblHint = new JLabel(
                "<html>Hubungkan panel ini dengan <b>BaristaController</b>, <b>LoadAntreanWorker</b>, "
                        + "<b>BaristaApiClient</b>, serta listener <b>WebSocketClientHandler</b> untuk update antrean real-time.</html>");
        lblHint.setFont(ThemeConfig.FONT_META);
        lblHint.setForeground(ThemeConfig.TEXT_PRIMARY);

        banner.add(lblBadge, BorderLayout.NORTH);
        banner.add(lblHint, BorderLayout.CENTER);
        add(banner, "growx");
    }

    private void initWireframeCards() {
        JPanel cols = new JPanel(new MigLayout("insets 0, gap 16, fill", "[grow, fill][grow, fill][grow, fill]", "[grow, fill]"));
        cols.setOpaque(false);

        waitingListPanel = new JPanel(new MigLayout("wrap 1, insets 8, gapy 8, fillx", "[grow, fill]"));
        brewingListPanel = new JPanel(new MigLayout("wrap 1, insets 8, gapy 8, fillx", "[grow, fill]"));
        readyListPanel = new JPanel(new MigLayout("wrap 1, insets 8, gapy 8, fillx", "[grow, fill]"));

        cols.add(createQueueColumn("Menunggu Diproses", ThemeConfig.WARNING, waitingListPanel), "grow");
        cols.add(createQueueColumn("Sedang Diracik", ThemeConfig.ACCENT_COBALT, brewingListPanel), "grow");
        cols.add(createQueueColumn("Siap Diambil", ThemeConfig.SUCCESS, readyListPanel), "grow");

        add(cols, "grow");
        renderQueueColumns();
    }

    private JPanel createQueueColumn(String title, Color accent, JPanel listContainer) {
        RoundedPanel col = new RoundedPanel(14, ThemeConfig.SURFACE, ThemeConfig.BORDER_SOFT, 1.0f);
        col.setLayout(new MigLayout("wrap 1, insets 16, gapy 10, fill", "[grow, fill]", "[]8[grow, fill]"));

        JPanel head = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        head.setOpaque(false);
        RoundedPanel dot = new RoundedPanel(999, accent, null, 0f);
        dot.setPreferredSize(new Dimension(10, 10));
        JLabel lblCol = new JLabel(title);
        lblCol.setFont(ThemeConfig.FONT_SECTION);
        lblCol.setForeground(ThemeConfig.TEXT_PRIMARY);
        head.add(dot);
        head.add(lblCol);

        listContainer.setBackground(ThemeConfig.BG_CANVAS);
        listContainer.setOpaque(true);

        RoundedPanel body = new RoundedPanel(10, ThemeConfig.BG_CANVAS, ThemeConfig.BORDER_SOFT, 1f);
        body.setLayout(new BorderLayout());
        JScrollPane scroll = new JScrollPane(listContainer);
        scroll.setBorder(null);
        scroll.getViewport().setBackground(ThemeConfig.BG_CANVAS);
        scroll.getVerticalScrollBar().setUnitIncrement(12);
        body.add(scroll, BorderLayout.CENTER);

        col.add(head, "growx");
        col.add(body, "grow");
        return col;
    }

    /**
     * Menerima event broadcast WebSocket dari server (TRANSAKSI_BARU, TRANSAKSI_DIPERBARUI, TRANSAKSI_DIHAPUS).
     */
    public void onRealtimeEvent(String eventName, Transaksi trx, String timestamp) {
        if (trx == null || trx.getNoNota() == null || trx.getNoNota().isBlank()) {
            return;
        }
        String ev = eventName != null ? eventName : "";
        if ("TRANSAKSI_DIHAPUS".equalsIgnoreCase(ev) || "Dibatalkan".equalsIgnoreCase(trx.getStatus())) {
            liveOrders.remove(trx.getNoNota());
        } else if ("TRANSAKSI_BARU".equalsIgnoreCase(ev) || "TRANSAKSI_DIPERBARUI".equalsIgnoreCase(ev)) {
            if ("Selesai".equalsIgnoreCase(trx.getStatus())) {
                liveOrders.remove(trx.getNoNota());
            } else {
                liveOrders.put(trx.getNoNota(), trx);
            }
        }
        renderQueueColumns();
    }

    private void renderQueueColumns() {
        List<Transaksi> waiting = new ArrayList<>();
        List<Transaksi> brewing = new ArrayList<>();
        List<Transaksi> ready = new ArrayList<>();

        List<Transaksi> ordered = new ArrayList<>(liveOrders.values());
        for (int i = ordered.size() - 1; i >= 0; i--) {
            Transaksi t = ordered.get(i);
            String st = t.getStatus() != null ? t.getStatus().trim() : "Diproses";
            if ("Siap Diambil".equalsIgnoreCase(st)) {
                ready.add(t);
            } else if ("Sedang Diracik".equalsIgnoreCase(st)) {
                brewing.add(t);
            } else {
                waiting.add(t);
            }
        }

        populateColumn(waitingListPanel, waiting, "Belum ada tiket baru", ThemeConfig.WARNING);
        populateColumn(brewingListPanel, brewing, "Siap menerima status Sedang Diracik", ThemeConfig.ACCENT_COBALT);
        populateColumn(readyListPanel, ready, "Notifikasi pickup untuk Kasir", ThemeConfig.SUCCESS);
    }

    private void populateColumn(JPanel panel, List<Transaksi> items, String emptyHint, Color accent) {
        panel.removeAll();
        if (items.isEmpty()) {
            JPanel emptyWrap = new JPanel(new MigLayout("wrap 1, insets 20, align center center", "[center]"));
            emptyWrap.setOpaque(false);
            JLabel lblHint = new JLabel(emptyHint);
            lblHint.setFont(ThemeConfig.FONT_META);
            lblHint.setForeground(ThemeConfig.TEXT_SECONDARY);
            emptyWrap.add(lblHint);
            panel.add(emptyWrap, "growx");
        } else {
            for (Transaksi trx : items) {
                panel.add(createTicketCard(trx, accent), "growx");
            }
        }
        panel.revalidate();
        panel.repaint();
    }

    private JPanel createTicketCard(Transaksi trx, Color accent) {
        RoundedPanel card = new RoundedPanel(10, ThemeConfig.SURFACE, ThemeConfig.BORDER_SOFT, 1.0f);
        card.setLayout(new MigLayout("wrap 1, insets 10, gapy 4, fillx", "[grow, fill]"));

        JPanel topRow = new JPanel(new BorderLayout(8, 0));
        topRow.setOpaque(false);
        JLabel lblNota = new JLabel(trx.getNoNota());
        lblNota.setFont(ThemeConfig.FONT_BODY_BOLD);
        lblNota.setForeground(ThemeConfig.SECONDARY_TERRA);

        JLabel lblStatus = new JLabel(trx.getStatus() != null ? trx.getStatus() : "Diproses");
        lblStatus.setFont(ThemeConfig.FONT_META_BOLD);
        lblStatus.setForeground(accent);
        topRow.add(lblNota, BorderLayout.WEST);
        topRow.add(lblStatus, BorderLayout.EAST);

        card.add(topRow, "growx");

        List<DetailTransaksi> details = trx.getDetailItems();
        if (details != null && !details.isEmpty()) {
            for (DetailTransaksi d : details) {
                String lineText = "• " + d.getQty() + "x " + d.getNamaMenu() + " (" + d.getRingkasanVarian() + ")";
                JLabel lblItem = new JLabel(lineText);
                lblItem.setFont(ThemeConfig.FONT_META);
                lblItem.setForeground(ThemeConfig.TEXT_PRIMARY);
                card.add(lblItem, "growx");
            }
        } else {
            JLabel lblFallback = new JLabel("Pesanan masuk • " + ThemeConfig.formatRupiah(trx.getTotalBayar()));
            lblFallback.setFont(ThemeConfig.FONT_META);
            lblFallback.setForeground(ThemeConfig.TEXT_PRIMARY);
            card.add(lblFallback, "growx");
        }

        JLabel lblMeta = new JLabel(trx.getNamaPelanggan() + " • " + trx.getMetodePembayaran() + " • " + ThemeConfig.formatRupiah(trx.getTotalBayar()));
        lblMeta.setFont(ThemeConfig.FONT_META);
        lblMeta.setForeground(ThemeConfig.TEXT_SECONDARY);
        card.add(lblMeta, "gapy 2");

        return card;
    }

    public void applyResponsiveBreakpoint(int windowWidth) {
        lblTitle.setFont(windowWidth < 850 ? ThemeConfig.FONT_TITLE_COMPACT : ThemeConfig.FONT_TITLE);
        setBorder(windowWidth < 850 ? new EmptyBorder(14, 16, 14, 16) : new EmptyBorder(20, 24, 20, 24));
    }
}
