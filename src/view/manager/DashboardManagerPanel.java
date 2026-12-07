package view.manager;

import common.theme.RoundedPanel;
import common.theme.ThemeConfig;
import java.awt.BorderLayout;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.border.EmptyBorder;
import net.miginfocom.swing.MigLayout;

/**
 * Placeholder panel Dashboard Manager untuk diisi oleh Rekan Tim B (Modul Manager).
 */
public class DashboardManagerPanel extends JPanel {

    private JLabel lblTitle;

    public DashboardManagerPanel() {
        setBackground(ThemeConfig.BG_CANVAS);
        setLayout(new MigLayout("wrap 1, insets 20 24 20 24, gapy 16, fill", "[grow, fill]", "[]8[]12[]12[grow, fill]"));

        initHeader();
        initDevBanner();
        initKpiPreview();
        initChartPlaceholder();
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

        JLabel lblBadge = new JLabel("Area Kerja Modul Manager — Siap diisi oleh anggota tim");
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
        grid.add(createKpiCard("Omzet Hari Ini", "Rp --.---", "Menunggu sinkronisasi API"));
        grid.add(createKpiCard("Total Transaksi", "-- nota", "Kasir & Barista terhubung"));
        grid.add(createKpiCard("Menu Terlaris", "Kopi Kenangan Mantan", "Estimasi outlet 01"));
        add(grid, "growx");
    }

    private JPanel createKpiCard(String title, String val, String note) {
        RoundedPanel card = new RoundedPanel(12, ThemeConfig.SURFACE, ThemeConfig.BORDER_SOFT, 1.0f);
        card.setLayout(new MigLayout("wrap 1, insets 16, gap 4"));
        JLabel l1 = new JLabel(title);
        l1.setFont(ThemeConfig.FONT_META_BOLD);
        l1.setForeground(ThemeConfig.TEXT_SECONDARY);
        JLabel l2 = new JLabel(val);
        l2.setFont(ThemeConfig.fontBold(20));
        l2.setForeground(ThemeConfig.SECONDARY_TERRA);
        JLabel l3 = new JLabel(note);
        l3.setFont(ThemeConfig.FONT_META);
        l3.setForeground(ThemeConfig.TEXT_SECONDARY);
        card.add(l1);
        card.add(l2);
        card.add(l3);
        return card;
    }

    private void initChartPlaceholder() {
        RoundedPanel card = new RoundedPanel(14, ThemeConfig.SURFACE, ThemeConfig.BORDER_SOFT, 1.0f);
        card.setLayout(new MigLayout("wrap 1, insets 24, align center center", "[center]"));
        JLabel lbl = new JLabel("Grafik tren penjualan per jam & feed aktivitas real-time akan ditampilkan di sini.");
        lbl.setFont(ThemeConfig.FONT_BODY);
        lbl.setForeground(ThemeConfig.TEXT_SECONDARY);
        card.add(lbl);
        add(card, "grow");
    }

    public void applyResponsiveBreakpoint(int windowWidth) {
        lblTitle.setFont(windowWidth < 850 ? ThemeConfig.FONT_TITLE_COMPACT : ThemeConfig.FONT_TITLE);
        setBorder(windowWidth < 850 ? new EmptyBorder(14, 16, 14, 16) : new EmptyBorder(20, 24, 20, 24));
    }
}
