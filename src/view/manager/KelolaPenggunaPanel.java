package view.manager;

import common.theme.RoundedPanel;
import common.theme.ThemeConfig;
import java.awt.BorderLayout;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.border.EmptyBorder;
import net.miginfocom.swing.MigLayout;

/**
 * Placeholder panel Kelola Pengguna (CRUD User & Role) untuk diisi oleh Rekan Tim B (Modul Manager).
 */
public class KelolaPenggunaPanel extends JPanel {

    private JLabel lblTitle;

    public KelolaPenggunaPanel() {
        setBackground(ThemeConfig.BG_CANVAS);
        setLayout(new MigLayout("wrap 1, insets 20 24 20 24, gapy 16, fill", "[grow, fill]", "[]8[]12[grow, fill]"));

        initHeader();
        initDevBanner();
        initContentCard();
    }

    private void initHeader() {
        JPanel header = new JPanel(new MigLayout("wrap 1, insets 0, gap 2"));
        header.setOpaque(false);

        lblTitle = new JLabel("Kelola Pengguna");
        lblTitle.setFont(ThemeConfig.FONT_TITLE);
        lblTitle.setForeground(ThemeConfig.TEXT_PRIMARY);

        JLabel lblSub = new JLabel("Manajemen akun Kasir, Barista, dan Manager beserta hak akses RBAC.");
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
                "<html>Gunakan model <b>User</b> dan enum <b>Role</b> untuk CRUD akun pegawai ke endpoint <b>/users</b>.</html>");
        lblHint.setFont(ThemeConfig.FONT_META);
        lblHint.setForeground(ThemeConfig.TEXT_PRIMARY);

        banner.add(lblBadge, BorderLayout.NORTH);
        banner.add(lblHint, BorderLayout.CENTER);
        add(banner, "growx");
    }

    private void initContentCard() {
        RoundedPanel card = new RoundedPanel(14, ThemeConfig.SURFACE, ThemeConfig.BORDER_SOFT, 1.0f);
        card.setLayout(new MigLayout("wrap 1, insets 24, align center center", "[center]"));
        JLabel lbl = new JLabel("Tabel Daftar Pengguna (Kasir / Barista / Manager) & form aktivasi akun akan ditempatkan di sini.");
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
