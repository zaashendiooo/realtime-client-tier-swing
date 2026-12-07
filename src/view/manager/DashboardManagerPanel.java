package view.manager;

import common.theme.RoundedPanel;
import common.theme.ThemeConfig;
import java.awt.BorderLayout;
import java.util.ArrayList;
import java.util.List;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.border.EmptyBorder;
import model.kasir.Transaksi;
import net.miginfocom.swing.MigLayout;

/**
 * Panel Dashboard Manager (Modul Manager).
 * Menampilkan ringkasan KPI serta feed aktivitas real-time yang diterima melalui WebSocket.
 */
public class DashboardManagerPanel extends JPanel {

    private static final int MAX_FEED_ITEMS = 25;

    private JLabel lblTitle;
    private JLabel lblLiveTxCount;
    private JLabel lblLiveOmzet;
    private JPanel feedListPanel;

    private int realtimeTxCount = 0;
    private long realtimeOmzetTotal = 0L;
    private final List<String[]> activityEntries = new ArrayList<>();

    public DashboardManagerPanel() {
        setBackground(ThemeConfig.BG_CANVAS);
        setLayout(new MigLayout("wrap 1, insets 20 24 20 24, gapy 16, fill", "[grow, fill]", "[]8[]12[]12[grow, fill]"));

        initHeader();
        initDevBanner();
        initKpiPreview();
        initRealtimeFeedPanel();
    }

    private void initHeader() {
        JPanel header = new JPanel(new MigLayout("wrap 1, insets 0, gap 2"));
        header.setOpaque(false);

        lblTitle = new JLabel("Dashboard Manager");
        lblTitle.setFont(ThemeConfig.FONT_TITLE);
        lblTitle.setForeground(ThemeConfig.TEXT_PRIMARY);

        JLabel lblSub = new JLabel("Pantau ringkasan omzet outlet, jumlah pesanan, dan aktivitas real-time.");
        lblSub.setFont(ThemeConfig.FONT_SUBTITLE);
        lblSub.setForeground(ThemeConfig.TEXT_SECONDARY);

        header.add(lblTitle);
        header.add(lblSub);
        add(header);
    }

    private void initDevBanner() {
        RoundedPanel banner = new RoundedPanel(12, ThemeConfig.ACCENT_COBALT_SOFT, ThemeConfig.BORDER_SOFT, 1.0f);
        banner.setLayout(new BorderLayout(12, 4));
        banner.setBorder(new EmptyBorder(14, 16, 14, 16));

        JLabel lblBadge = new JLabel("Area Kerja Modul Manager — Terhubung WebSocket Live");
        lblBadge.setFont(ThemeConfig.FONT_BODY_BOLD);
        lblBadge.setForeground(ThemeConfig.ACCENT_COBALT);

        JLabel lblHint = new JLabel(
                "<html>Gunakan <b>ManagerController</b>, <b>LoadDashboardWorker</b>, <b>ManagerApiClient</b>, "
                        + "dan model <b>RingkasanOmzet</b> untuk menghubungkan grafik & statistik omzet real-time.</html>");
        lblHint.setFont(ThemeConfig.FONT_META);
        lblHint.setForeground(ThemeConfig.TEXT_PRIMARY);

        banner.add(lblBadge, BorderLayout.NORTH);
        banner.add(lblHint, BorderLayout.CENTER);
        add(banner, "growx");
    }

    private void initKpiPreview() {
        JPanel grid = new JPanel(new MigLayout("insets 0, gap 14, fillx", "[grow, fill][grow, fill][grow, fill]"));
        grid.setOpaque(false);

        lblLiveOmzet = new JLabel("Rp 0 (Sesi Live)");
        lblLiveTxCount = new JLabel("0 event");

        grid.add(createKpiCard("Omzet Sesi Live", lblLiveOmzet, "Bertambah otomatis via WebSocket"), "growx");
        grid.add(createKpiCard("Transaksi Live Masuk", lblLiveTxCount, "Kasir & Barista terhubung"), "growx");
        grid.add(createKpiCard("Menu Andalan", new JLabel("Kopi Kenangan Mantan"), "Outlet 01 Indramayu"), "growx");
        add(grid, "growx");
    }

    private JPanel createKpiCard(String title, JLabel valueLabel, String note) {
        RoundedPanel card = new RoundedPanel(12, ThemeConfig.SURFACE, ThemeConfig.BORDER_SOFT, 1.0f);
        card.setLayout(new MigLayout("wrap 1, insets 16, gap 4"));
        JLabel l1 = new JLabel(title);
        l1.setFont(ThemeConfig.FONT_META_BOLD);
        l1.setForeground(ThemeConfig.TEXT_SECONDARY);
        valueLabel.setFont(ThemeConfig.fontBold(19));
        valueLabel.setForeground(ThemeConfig.SECONDARY_TERRA);
        JLabel l3 = new JLabel(note);
        l3.setFont(ThemeConfig.FONT_META);
        l3.setForeground(ThemeConfig.TEXT_SECONDARY);
        card.add(l1);
        card.add(valueLabel);
        card.add(l3);
        return card;
    }

    private void initRealtimeFeedPanel() {
        RoundedPanel card = new RoundedPanel(14, ThemeConfig.SURFACE, ThemeConfig.BORDER_SOFT, 1.0f);
        card.setLayout(new MigLayout("wrap 1, insets 16, gapy 8, fill", "[grow, fill]", "[]6[grow, fill]"));

        JLabel lblFeedTitle = new JLabel("Feed Aktivitas Real-Time (WebSocket ws://localhost:3000)");
        lblFeedTitle.setFont(ThemeConfig.FONT_SECTION);
        lblFeedTitle.setForeground(ThemeConfig.TEXT_PRIMARY);
        card.add(lblFeedTitle, "growx");

        feedListPanel = new JPanel(new MigLayout("wrap 1, insets 4, gapy 6, fillx", "[grow, fill]"));
        feedListPanel.setBackground(ThemeConfig.SURFACE);
        JScrollPane scroll = new JScrollPane(feedListPanel);
        scroll.setBorder(null);
        scroll.getViewport().setBackground(ThemeConfig.SURFACE);
        scroll.getVerticalScrollBar().setUnitIncrement(12);
        card.add(scroll, "grow");

        add(card, "grow");
        renderFeed();
    }

    /**
     * Menerima event broadcast WebSocket dan memperbarui feed aktivitas Manager.
     */
    public void onRealtimeEvent(String eventName, Transaksi trx, String timestamp) {
        String ev = (eventName != null && !eventName.isBlank()) ? eventName : "EVENT";
        String timePart = extractShortTime(timestamp);

        if ("TRANSAKSI_BARU".equalsIgnoreCase(ev) && trx != null) {
            realtimeTxCount++;
            realtimeOmzetTotal += Math.max(0L, trx.getTotalBayar());
            lblLiveTxCount.setText(realtimeTxCount + " transaksi");
            lblLiveOmzet.setText(ThemeConfig.formatRupiah(realtimeOmzetTotal));
        }

        String summary;
        if (trx != null && trx.getNoNota() != null && !trx.getNoNota().isBlank()) {
            summary = trx.getNoNota() + " • " + trx.getMetodePembayaran()
                    + " • " + ThemeConfig.formatRupiah(trx.getTotalBayar())
                    + " (" + (trx.getStatus() != null ? trx.getStatus() : "-") + ")";
        } else {
            summary = "Pembaruan sinkronisasi data dari server aplikasi.";
        }

        activityEntries.add(0, new String[]{ev, summary, timePart});
        while (activityEntries.size() > MAX_FEED_ITEMS) {
            activityEntries.remove(activityEntries.size() - 1);
        }
        renderFeed();
    }

    private void renderFeed() {
        feedListPanel.removeAll();
        if (activityEntries.isEmpty()) {
            JPanel emptyBox = new JPanel(new MigLayout("wrap 1, insets 24, align center center", "[center]"));
            emptyBox.setOpaque(false);
            JLabel lbl = new JLabel("Grafik tren penjualan per jam & feed aktivitas real-time akan muncul otomatis saat ada transaksi baru.");
            lbl.setFont(ThemeConfig.FONT_BODY);
            lbl.setForeground(ThemeConfig.TEXT_SECONDARY);
            emptyBox.add(lbl);
            feedListPanel.add(emptyBox, "growx");
        } else {
            for (String[] entry : activityEntries) {
                RoundedPanel row = new RoundedPanel(8, ThemeConfig.BG_CANVAS, ThemeConfig.BORDER_SOFT, 1f);
                row.setLayout(new BorderLayout(12, 0));
                row.setBorder(new EmptyBorder(8, 12, 8, 12));

                JLabel lblEv = new JLabel(entry[0]);
                lblEv.setFont(ThemeConfig.FONT_META_BOLD);
                lblEv.setForeground(ThemeConfig.ACCENT_COBALT);

                JLabel lblSummary = new JLabel(entry[1]);
                lblSummary.setFont(ThemeConfig.FONT_BODY);
                lblSummary.setForeground(ThemeConfig.TEXT_PRIMARY);

                JLabel lblTime = new JLabel(entry[2]);
                lblTime.setFont(ThemeConfig.FONT_META);
                lblTime.setForeground(ThemeConfig.TEXT_SECONDARY);

                row.add(lblEv, BorderLayout.WEST);
                row.add(lblSummary, BorderLayout.CENTER);
                row.add(lblTime, BorderLayout.EAST);
                feedListPanel.add(row, "growx");
            }
        }
        feedListPanel.revalidate();
        feedListPanel.repaint();
    }

    private static String extractShortTime(String timestamp) {
        if (timestamp == null || timestamp.isBlank()) {
            return "";
        }
        int tIdx = timestamp.indexOf('T');
        if (tIdx >= 0 && timestamp.length() >= tIdx + 9) {
            return timestamp.substring(tIdx + 1, tIdx + 9) + " WIB";
        }
        return timestamp;
    }

    public void applyResponsiveBreakpoint(int windowWidth) {
        lblTitle.setFont(windowWidth < 850 ? ThemeConfig.FONT_TITLE_COMPACT : ThemeConfig.FONT_TITLE);
        setBorder(windowWidth < 850 ? new EmptyBorder(14, 16, 14, 16) : new EmptyBorder(20, 24, 20, 24));
    }
}
