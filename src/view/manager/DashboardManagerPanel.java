package view.manager;

import common.theme.RoundedPanel;
import common.theme.ThemeConfig;
import controller.manager.ManagerController;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.geom.RoundRectangle2D;
import java.util.Collections;
import java.util.List;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.SwingUtilities;
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableModel;
import model.manager.RingkasanOmzet;
import net.miginfocom.swing.MigLayout;

public class DashboardManagerPanel extends JPanel {

    private final ManagerController controller = new ManagerController();

    private JLabel lblTitle;
    private JLabel lblOmzetVal;
    private JLabel lblOmzetNote;
    private JLabel lblTrxVal;
    private JLabel lblTrxNote;
    private JLabel lblBestVal;
    private JLabel lblBestNote;
    private JLabel lblAvgVal;
    private JLabel lblAvgNote;

    private HourlyChartPanel chartPanel;
    private DefaultTableModel recentTableModel;

    public DashboardManagerPanel() {
        setBackground(ThemeConfig.BG_CANVAS);
        setLayout(new MigLayout("wrap 1, insets 20 24 20 24, gapy 16, fill", "[grow, fill]", "[]12[]14[grow, fill]"));

        initHeader();
        initKpiGrid();
        initBottomSection();
        reloadData();
    }

    private void initHeader() {
        JPanel header = new JPanel(new BorderLayout(12, 0));
        header.setOpaque(false);

        JPanel left = new JPanel(new MigLayout("wrap 1, insets 0, gap 2"));
        left.setOpaque(false);

        lblTitle = new JLabel("Dashboard Manager");
        lblTitle.setFont(ThemeConfig.FONT_TITLE);
        lblTitle.setForeground(ThemeConfig.TEXT_PRIMARY);

        JLabel lblSub = new JLabel("Ringkasan performa penjualan Kopi Kenangan, tren per jam, dan transaksi terkini secara real-time.");
        lblSub.setFont(ThemeConfig.FONT_SUBTITLE);
        lblSub.setForeground(ThemeConfig.TEXT_SECONDARY);

        left.add(lblTitle);
        left.add(lblSub);
        header.add(left, BorderLayout.WEST);
        add(header, "growx");
    }

    private void initKpiGrid() {
        JPanel grid = new JPanel(new MigLayout("insets 0, gap 14, fillx", "[grow, fill][grow, fill][grow, fill][grow, fill]"));
        grid.setOpaque(false);

        lblOmzetVal = new JLabel("Rp 0");
        lblOmzetNote = new JLabel("Memuat data...");
        grid.add(createKpiCard("Total Omzet", lblOmzetVal, lblOmzetNote, ThemeConfig.SECONDARY_TERRA));

        lblTrxVal = new JLabel("0 Nota");
        lblTrxNote = new JLabel("Transaksi valid");
        grid.add(createKpiCard("Jumlah Transaksi", lblTrxVal, lblTrxNote, ThemeConfig.ACCENT_COBALT));

        lblBestVal = new JLabel("-");
        lblBestNote = new JLabel("0 cup terjual");
        grid.add(createKpiCard("Menu Terlaris", lblBestVal, lblBestNote, ThemeConfig.SUCCESS));

        lblAvgVal = new JLabel("Rp 0");
        lblAvgNote = new JLabel("Rata-rata nilai nota");
        grid.add(createKpiCard("Average Order Value", lblAvgVal, lblAvgNote, ThemeConfig.WARNING));

        add(grid, "growx");
    }

    private JPanel createKpiCard(String title, JLabel valLabel, JLabel noteLabel, Color accent) {
        RoundedPanel card = new RoundedPanel(12, ThemeConfig.SURFACE, ThemeConfig.BORDER_SOFT, 1.0f);
        card.setLayout(new MigLayout("wrap 1, insets 16, gap 4"));

        JLabel lTitle = new JLabel(title);
        lTitle.setFont(ThemeConfig.FONT_META_BOLD);
        lTitle.setForeground(ThemeConfig.TEXT_SECONDARY);

        valLabel.setFont(ThemeConfig.fontBold(19));
        valLabel.setForeground(accent);

        noteLabel.setFont(ThemeConfig.FONT_META);
        noteLabel.setForeground(ThemeConfig.TEXT_SECONDARY);

        card.add(lTitle);
        card.add(valLabel);
        card.add(noteLabel);
        return card;
    }

    private void initBottomSection() {
        JPanel split = new JPanel(new MigLayout("insets 0, gap 16, fill", "[48%, grow, fill][52%, grow, fill]", "[grow, fill]"));
        split.setOpaque(false);

        // Kiri: Grafik Omzet Per Jam
        RoundedPanel chartCard = new RoundedPanel(14, ThemeConfig.SURFACE, ThemeConfig.BORDER_SOFT, 1.0f);
        chartCard.setLayout(new BorderLayout(0, 10));
        chartCard.setBorder(new EmptyBorder(16, 18, 16, 18));

        JLabel lblChartTitle = new JLabel("Distribusi Penjualan per Jam");
        lblChartTitle.setFont(ThemeConfig.FONT_SECTION);
        lblChartTitle.setForeground(ThemeConfig.TEXT_PRIMARY);
        chartCard.add(lblChartTitle, BorderLayout.NORTH);

        chartPanel = new HourlyChartPanel();
        chartCard.add(chartPanel, BorderLayout.CENTER);

        // Kanan: Transaksi Terbaru
        RoundedPanel tableCard = new RoundedPanel(14, ThemeConfig.SURFACE, ThemeConfig.BORDER_SOFT, 1.0f);
        tableCard.setLayout(new BorderLayout(0, 10));
        tableCard.setBorder(new EmptyBorder(16, 18, 16, 18));

        JLabel lblRecentTitle = new JLabel("Aktivitas Transaksi Terakhir");
        lblRecentTitle.setFont(ThemeConfig.FONT_SECTION);
        lblRecentTitle.setForeground(ThemeConfig.TEXT_PRIMARY);
        tableCard.add(lblRecentTitle, BorderLayout.NORTH);

        recentTableModel = new DefaultTableModel(
                new String[]{"Kode Nota", "Pelanggan", "Metode", "Total", "Status"}, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
        JTable tblRecent = new JTable(recentTableModel);
        tblRecent.setFillsViewportHeight(true);
        JScrollPane scroll = new JScrollPane(tblRecent);
        scroll.setBorder(null);
        tableCard.add(scroll, BorderLayout.CENTER);

        split.add(chartCard, "grow");
        split.add(tableCard, "grow");
        add(split, "grow");
    }

    public void reloadData() {
        controller.loadRingkasan(
                data -> {
                    lblOmzetVal.setText(ThemeConfig.formatRupiah(data.getTotalOmzetHariIni()));
                    lblOmzetNote.setText("Tersinkronisasi dengan database");
                    lblTrxVal.setText(data.getTotalTransaksi() + " Nota");
                    lblTrxNote.setText("Status pesanan aktif & selesai");
                    lblBestVal.setText(data.getMenuTerlaris() != null ? data.getMenuTerlaris() : "-");
                    lblBestNote.setText(data.getMenuTerlarisQty() + " cup/item terjual");
                    lblAvgVal.setText(ThemeConfig.formatRupiah(data.getRataRataOrder()));
                    lblAvgNote.setText("Per transaksi berhasil");

                    chartPanel.setData(data.getHourlySales());

                    recentTableModel.setRowCount(0);
                    if (data.getRecentTransactions() != null) {
                        for (RingkasanOmzet.RecentTx tx : data.getRecentTransactions()) {
                            recentTableModel.addRow(new Object[]{
                                tx.getKodeTransaksi(),
                                tx.getNamaPelanggan(),
                                tx.getMetodePembayaran(),
                                ThemeConfig.formatRupiah(tx.getTotalHarga()),
                                tx.getStatusPesanan().toUpperCase()
                            });
                        }
                    }
                },
                err -> JOptionPane.showMessageDialog(
                        SwingUtilities.getWindowAncestor(this),
                        err,
                        "Gagal Memuat Dashboard",
                        JOptionPane.WARNING_MESSAGE));
    }

    public void applyResponsiveBreakpoint(int windowWidth) {
        lblTitle.setFont(windowWidth < 850 ? ThemeConfig.FONT_TITLE_COMPACT : ThemeConfig.FONT_TITLE);
        setBorder(windowWidth < 850 ? new EmptyBorder(14, 16, 14, 16) : new EmptyBorder(20, 24, 20, 24));
    }

    private static final class HourlyChartPanel extends JPanel {
        private List<RingkasanOmzet.HourlyStat> stats = Collections.emptyList();

        private HourlyChartPanel() {
            setOpaque(false);
            setPreferredSize(new Dimension(240, 220));
        }

        private void setData(List<RingkasanOmzet.HourlyStat> stats) {
            this.stats = stats != null ? stats : Collections.emptyList();
            repaint();
        }

        @Override
        protected void paintComponent(Graphics g) {
            super.paintComponent(g);
            Graphics2D g2 = (Graphics2D) g.create();
            try {
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);

                int w = getWidth();
                int h = getHeight();
                if (stats.isEmpty()) {
                    g2.setFont(ThemeConfig.FONT_BODY);
                    g2.setColor(ThemeConfig.TEXT_SECONDARY);
                    String msg = "Belum ada data transaksi untuk grafik per jam.";
                    FontMetrics fm = g2.getFontMetrics();
                    g2.drawString(msg, (w - fm.stringWidth(msg)) / 2, h / 2);
                    return;
                }

                long maxOmzet = 1L;
                for (RingkasanOmzet.HourlyStat s : stats) {
                    if (s.getOmzet() > maxOmzet) {
                        maxOmzet = s.getOmzet();
                    }
                }

                int padLeft = 16;
                int padRight = 16;
                int padTop = 26;
                int padBottom = 30;
                int chartW = Math.max(40, w - padLeft - padRight);
                int chartH = Math.max(40, h - padTop - padBottom);

                int count = stats.size();
                int slotW = chartW / count;
                int barW = Math.min(44, Math.max(16, slotW - 14));

                for (int i = 0; i < count; i++) {
                    RingkasanOmzet.HourlyStat s = stats.get(i);
                    int barH = (int) Math.round((s.getOmzet() / (double) maxOmzet) * chartH);
                    int x = padLeft + i * slotW + (slotW - barW) / 2;
                    int y = padTop + (chartH - barH);

                    g2.setColor(ThemeConfig.SECONDARY_TERRA);
                    g2.fill(new RoundRectangle2D.Double(x, y, barW, Math.max(4, barH), 8, 8));

                    g2.setFont(ThemeConfig.FONT_META_BOLD);
                    g2.setColor(ThemeConfig.TEXT_PRIMARY);
                    String valLabel = (s.getOmzet() / 1000) + "k";
                    FontMetrics fm = g2.getFontMetrics();
                    g2.drawString(valLabel, x + (barW - fm.stringWidth(valLabel)) / 2, y - 5);

                    g2.setFont(ThemeConfig.FONT_META);
                    g2.setColor(ThemeConfig.TEXT_SECONDARY);
                    String timeLabel = s.getLabelJam();
                    g2.drawString(timeLabel, x + (barW - fm.stringWidth(timeLabel)) / 2, padTop + chartH + 18);
                }
            } finally {
                g2.dispose();
            }
        }
    }



    public void reloadDataSilently() {
        controller.loadRingkasan(
                data -> {
                    lblOmzetVal.setText(ThemeConfig.formatRupiah(data.getTotalOmzetHariIni()));
                    lblOmzetNote.setText("Tersinkronisasi dengan database");
                    lblTrxVal.setText(data.getTotalTransaksi() + " Nota");
                    lblTrxNote.setText("Status pesanan aktif & selesai");
                    lblBestVal.setText(data.getMenuTerlaris() != null ? data.getMenuTerlaris() : "-");
                    lblBestNote.setText(data.getMenuTerlarisQty() + " cup/item terjual");
                    lblAvgVal.setText(ThemeConfig.formatRupiah(data.getRataRataOrder()));
                    lblAvgNote.setText("Per transaksi berhasil");

                    chartPanel.setData(data.getHourlySales());

                    recentTableModel.setRowCount(0);
                    if (data.getRecentTransactions() != null) {
                        for (RingkasanOmzet.RecentTx tx : data.getRecentTransactions()) {
                            recentTableModel.addRow(new Object[]{
                                tx.getKodeTransaksi(),
                                tx.getNamaPelanggan(),
                                tx.getMetodePembayaran(),
                                ThemeConfig.formatRupiah(tx.getTotalHarga()),
                                tx.getStatusPesanan().toUpperCase()
                            });
                        }
                    }
                },
                err -> System.err.println("Silent manager dashboard sync failed: " + err));
    }

    public void onRealtimeEvent(String eventName, model.kasir.Transaksi trx, String timestamp) {
        javax.swing.SwingUtilities.invokeLater(this::reloadDataSilently);
    }
}
