package view.barista;

import common.theme.RoundedPanel;
import common.theme.ThemeConfig;
import java.awt.BorderLayout;
import java.awt.FlowLayout;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.border.EmptyBorder;
import net.miginfocom.swing.MigLayout;

/**
 * Placeholder panel Antrean Barista untuk diisi oleh Rekan Tim A (Modul Barista).
 */
public class AntreanBaristaPanel extends JPanel {

    private JLabel lblTitle;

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

        JLabel lblBadge = new JLabel("Area Kerja Modul Barista — Siap diisi oleh anggota tim");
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

        cols.add(createQueueColumn("Menunggu Diproses", ThemeConfig.WARNING, "Belum ada tiket baru"), "grow");
        cols.add(createQueueColumn("Sedang Diracik", ThemeConfig.ACCENT_COBALT, "Siap menerima status Diproses"), "grow");
        cols.add(createQueueColumn("Siap Diambil", ThemeConfig.SUCCESS, "Notifikasi pickup untuk Kasir"), "grow");

        add(cols, "grow");
    }

    private JPanel createQueueColumn(String title, java.awt.Color accent, String emptyHint) {
        RoundedPanel col = new RoundedPanel(14, ThemeConfig.SURFACE, ThemeConfig.BORDER_SOFT, 1.0f);
        col.setLayout(new MigLayout("wrap 1, insets 16, gapy 10, fill", "[grow, fill]", "[]8[grow, fill]"));

        JPanel head = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        head.setOpaque(false);
        RoundedPanel dot = new RoundedPanel(999, accent, null, 0f);
        dot.setPreferredSize(new java.awt.Dimension(10, 10));
        JLabel lblCol = new JLabel(title);
        lblCol.setFont(ThemeConfig.FONT_SECTION);
        lblCol.setForeground(ThemeConfig.TEXT_PRIMARY);
        head.add(dot);
        head.add(lblCol);

        RoundedPanel body = new RoundedPanel(10, ThemeConfig.BG_CANVAS, ThemeConfig.BORDER_SOFT, 1f);
        body.setLayout(new MigLayout("wrap 1, insets 16, align center center", "[center]"));
        JLabel lblHint = new JLabel(emptyHint);
        lblHint.setFont(ThemeConfig.FONT_META);
        lblHint.setForeground(ThemeConfig.TEXT_SECONDARY);
        body.add(lblHint);

        col.add(head, "growx");
        col.add(body, "grow");
        return col;
    }

    public void applyResponsiveBreakpoint(int windowWidth) {
        lblTitle.setFont(windowWidth < 850 ? ThemeConfig.FONT_TITLE_COMPACT : ThemeConfig.FONT_TITLE);
        setBorder(windowWidth < 850 ? new EmptyBorder(14, 16, 14, 16) : new EmptyBorder(20, 24, 20, 24));
    }
}
