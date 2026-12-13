package view.manager;

import common.layout.ResponsiveBreakpoints;
import common.layout.ResponsiveBreakpoints.BreakpointCategory;
import common.theme.RoundedPanel;
import common.theme.ThemeConfig;
import controller.manager.ManagerController;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GridBagLayout;
import java.awt.RenderingHints;
import java.awt.geom.RoundRectangle2D;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.SwingConstants;
import javax.swing.SwingUtilities;
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;
import javax.swing.table.TableCellRenderer;
import javax.swing.table.TableColumn;
import model.manager.RingkasanOmzet;
import net.miginfocom.swing.MigLayout;

public class DashboardManagerPanel extends BaseManagerPanel {

    private JLabel lblOmzetVal;
    private JLabel lblOmzetNote;
    private JLabel lblTrxVal;
    private JLabel lblTrxNote;
    private JLabel lblBestVal;
    private JLabel lblBestNote;
    private JLabel lblAvgVal;
    private JLabel lblAvgNote;

    private ScrollableContentPanel contentBody;
    private JPanel kpiGridPanel;
    private JPanel bottomSplitPanel;
    private RoundedPanel chartCard;
    private RoundedPanel tableCard;
    private HourlyChartPanel chartPanel;
    private DefaultTableModel recentTableModel;
    private JTable tblRecent;
    private JScrollPane recentTableScroll;

    public DashboardManagerPanel() {
        this(new ManagerController());
    }

    public DashboardManagerPanel(ManagerController controller) {
        super(controller);
        setBackground(ThemeConfig.BG_CANVAS);
        setLayout(new BorderLayout());

        contentBody = new ScrollableContentPanel();
        contentBody.setLayout(new MigLayout("wrap 1, insets 0, gapy 14, fill", "[0:0, grow, fill]", "[]10[]12[grow, fill]"));

        initHeader();
        initKpiGrid();
        initBottomSection();

        JScrollPane bodyScroll = new JScrollPane(
                contentBody,
                JScrollPane.VERTICAL_SCROLLBAR_AS_NEEDED,
                JScrollPane.HORIZONTAL_SCROLLBAR_NEVER);
        bodyScroll.setBorder(null);
        bodyScroll.setOpaque(false);
        bodyScroll.getViewport().setOpaque(true);
        bodyScroll.getViewport().setBackground(ThemeConfig.BG_CANVAS);
        bodyScroll.getVerticalScrollBar().setUnitIncrement(16);
        add(bodyScroll, BorderLayout.CENTER);

        applyResponsiveBreakpoint(ResponsiveBreakpoints.DESKTOP_STANDARD_MAX);
        reloadData();
    }

    private void initHeader() {
        JPanel header = new JPanel(new BorderLayout(12, 0));
        header.setOpaque(false);

        JPanel left = new JPanel(new MigLayout("wrap 1, insets 0, gap 2, fillx", "[0:0, grow, fill]"));
        left.setOpaque(false);

        lblTitle = new JLabel("Dashboard Manager");
        lblTitle.setFont(ThemeConfig.FONT_TITLE);
        lblTitle.setForeground(ThemeConfig.TEXT_PRIMARY);

        JLabel lblSub = new JLabel("Ringkasan performa penjualan Kopi Kenangan, tren per jam, dan transaksi terkini secara real-time.");
        lblSub.setFont(ThemeConfig.FONT_SUBTITLE);
        lblSub.setForeground(ThemeConfig.TEXT_SECONDARY);

        left.add(lblTitle, "growx, w 0:pref:");
        left.add(lblSub, "growx, w 0:pref:");
        header.add(left, BorderLayout.CENTER);
        contentBody.add(header, "growx");
    }

    private void initKpiGrid() {
        kpiGridPanel = new JPanel(new MigLayout("wrap 4, insets 0, gap 14, fillx", "[0:0, grow, fill][0:0, grow, fill][0:0, grow, fill][0:0, grow, fill]"));
        kpiGridPanel.setOpaque(false);

        lblOmzetVal = new JLabel("Rp 0");
        lblOmzetNote = new JLabel("Memuat data...");
        kpiGridPanel.add(createKpiCard("Total Omzet", lblOmzetVal, lblOmzetNote, ThemeConfig.SECONDARY_TERRA));

        lblTrxVal = new JLabel("0 Nota");
        lblTrxNote = new JLabel("Transaksi valid");
        kpiGridPanel.add(createKpiCard("Jumlah Transaksi", lblTrxVal, lblTrxNote, ThemeConfig.ACCENT_COBALT));

        lblBestVal = new JLabel("-");
        lblBestNote = new JLabel("0 cup terjual");
        kpiGridPanel.add(createKpiCard("Menu Terlaris", lblBestVal, lblBestNote, ThemeConfig.SUCCESS));

        lblAvgVal = new JLabel("Rp 0");
        lblAvgNote = new JLabel("Rata-rata nilai nota");
        kpiGridPanel.add(createKpiCard("Average Order Value", lblAvgVal, lblAvgNote, ThemeConfig.WARNING));

        contentBody.add(kpiGridPanel, "growx");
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
        bottomSplitPanel = new JPanel(new MigLayout("insets 0, gap 16, fill", "[48%, grow, fill][52%, grow, fill]", "[280::, grow, fill]"));
        bottomSplitPanel.setOpaque(false);

        // Kiri: Grafik Omzet Per Jam
        chartCard = new RoundedPanel(14, ThemeConfig.SURFACE, ThemeConfig.BORDER_SOFT, 1.0f);
        chartCard.setLayout(new BorderLayout(0, 10));
        chartCard.setBorder(new EmptyBorder(16, 18, 16, 18));

        JLabel lblChartTitle = new JLabel("Distribusi Penjualan per Jam");
        lblChartTitle.setFont(ThemeConfig.FONT_SECTION);
        lblChartTitle.setForeground(ThemeConfig.TEXT_PRIMARY);
        chartCard.add(lblChartTitle, BorderLayout.NORTH);

        chartPanel = new HourlyChartPanel();
        chartCard.add(chartPanel, BorderLayout.CENTER);

        // Kanan: Transaksi Terbaru
        tableCard = new RoundedPanel(14, ThemeConfig.SURFACE, ThemeConfig.BORDER_SOFT, 1.0f);
        tableCard.setLayout(new BorderLayout(0, 10));
        tableCard.setBorder(new EmptyBorder(16, 18, 16, 18));
        tableCard.setMinimumSize(new Dimension(0, 280));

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
        tblRecent = new JTable(recentTableModel);
        tblRecent.setRowHeight(42);
        tblRecent.setFillsViewportHeight(true);
        tblRecent.getTableHeader().setReorderingAllowed(false);
        configureRecentTableColumns();

        recentTableScroll = new JScrollPane(
                tblRecent,
                JScrollPane.VERTICAL_SCROLLBAR_AS_NEEDED,
                JScrollPane.HORIZONTAL_SCROLLBAR_AS_NEEDED);
        recentTableScroll.setBorder(null);
        recentTableScroll.setMinimumSize(new Dimension(0, 220));
        recentTableScroll.getVerticalScrollBar().setUnitIncrement(16);
        recentTableScroll.getHorizontalScrollBar().setUnitIncrement(16);
        tableCard.add(recentTableScroll, BorderLayout.CENTER);

        bottomSplitPanel.add(chartCard, "grow");
        bottomSplitPanel.add(tableCard, "grow");
        contentBody.add(bottomSplitPanel, "grow");
    }

    private void configureRecentTableColumns() {
        if (tblRecent == null || tblRecent.getColumnModel().getColumnCount() < 5) {
            return;
        }
        configureColumn(tblRecent.getColumnModel().getColumn(0), 115, 130, createAlignedRenderer(SwingConstants.CENTER));
        configureColumn(tblRecent.getColumnModel().getColumn(1), 130, 160, createAlignedRenderer(SwingConstants.LEFT));
        configureColumn(tblRecent.getColumnModel().getColumn(2), 85, 100, createAlignedRenderer(SwingConstants.CENTER));
        configureColumn(tblRecent.getColumnModel().getColumn(3), 110, 125, createAlignedRenderer(SwingConstants.RIGHT));
        configureColumn(tblRecent.getColumnModel().getColumn(4), 110, 125, new StatusBadgeRenderer());
    }

    private static void configureColumn(TableColumn col, int minWidth, int preferredWidth, TableCellRenderer renderer) {
        col.setMinWidth(minWidth);
        col.setPreferredWidth(preferredWidth);
        col.setCellRenderer(renderer);
    }

    private static DefaultTableCellRenderer createAlignedRenderer(int horizontalAlignment) {
        DefaultTableCellRenderer renderer = new DefaultTableCellRenderer() {
            @Override
            public Component getTableCellRendererComponent(
                    JTable table, Object value, boolean isSelected, boolean hasFocus, int row, int column) {
                Component c = super.getTableCellRendererComponent(table, value, isSelected, hasFocus, row, column);
                setBorder(new EmptyBorder(0, 10, 0, 10));
                return c;
            }
        };
        renderer.setHorizontalAlignment(horizontalAlignment);
        return renderer;
    }

    @Override
    public void refreshData() {
        reloadData();
    }

    public void reloadData() {
        controller.loadRingkasan(
                this::renderDashboardData,
                err -> JOptionPane.showMessageDialog(
                        SwingUtilities.getWindowAncestor(this),
                        err,
                        "Gagal Memuat Dashboard",
                        JOptionPane.WARNING_MESSAGE));
    }

    public void reloadDataSilently() {
        controller.loadRingkasan(
                this::renderDashboardData,
                err -> System.err.println("Silent manager dashboard sync failed: " + err));
    }

    private void renderDashboardData(RingkasanOmzet data) {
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
        for (RingkasanOmzet.RecentTx tx : data.getRecentTransactions()) {
            String status = tx.getStatusPesanan() != null ? tx.getStatusPesanan().toUpperCase() : "-";
            recentTableModel.addRow(new Object[]{
                tx.getKodeTransaksi(),
                tx.getNamaPelanggan(),
                tx.getMetodePembayaran(),
                ThemeConfig.formatRupiah(tx.getTotalHarga()),
                status
            });
        }
    }

    @Override
    protected void onBreakpointChanged(BreakpointCategory category, int windowWidth) {
        if (isDesktopWide(category)) {
            contentBody.setTrackViewportHeight(true);
            contentBody.setLayout(new MigLayout("wrap 1, insets 0, gapy 14, fill", "[0:0, grow, fill]", "[]10[]12[grow, fill]"));
            kpiGridPanel.setLayout(new MigLayout("wrap 4, insets 0, gap 14, fillx", "[0:0, grow, fill][0:0, grow, fill][0:0, grow, fill][0:0, grow, fill]"));
            bottomSplitPanel.setLayout(new MigLayout("insets 0, gap 16, fill", "[48%, grow, fill][52%, grow, fill]", "[280::, grow, fill]"));
            tblRecent.setAutoResizeMode(JTable.AUTO_RESIZE_ALL_COLUMNS);
        } else if (category == BreakpointCategory.INTERMEDIATE) {
            contentBody.setTrackViewportHeight(true);
            contentBody.setLayout(new MigLayout("wrap 1, insets 0, gapy 12, fill", "[0:0, grow, fill]", "[]8[]10[grow, fill]"));
            kpiGridPanel.setLayout(new MigLayout("wrap 2, insets 0, gap 12, fillx", "[0:0, grow, fill][0:0, grow, fill]"));
            bottomSplitPanel.setLayout(new MigLayout("insets 0, gap 12, fill", "[46%, grow, fill][54%, grow, fill]", "[280::, grow, fill]"));
            tblRecent.setAutoResizeMode(JTable.AUTO_RESIZE_OFF);
        } else if (category == BreakpointCategory.SPLIT) {
            contentBody.setTrackViewportHeight(false);
            contentBody.setLayout(new MigLayout("wrap 1, insets 0, gapy 12, fillx", "[0:0, grow, fill]"));
            kpiGridPanel.setLayout(new MigLayout("wrap 2, insets 0, gap 10, fillx", "[0:0, grow, fill][0:0, grow, fill]"));
            bottomSplitPanel.setLayout(new MigLayout("wrap 1, insets 0, gapy 12, fillx", "[0:0, grow, fill]", "[240:240:, fill][300::, fill]"));
            tblRecent.setAutoResizeMode(JTable.AUTO_RESIZE_OFF);
        } else {
            contentBody.setTrackViewportHeight(false);
            contentBody.setLayout(new MigLayout("wrap 1, insets 0, gapy 10, fillx", "[0:0, grow, fill]"));
            kpiGridPanel.setLayout(new MigLayout("wrap 1, insets 0, gapy 10, fillx", "[0:0, grow, fill]"));
            bottomSplitPanel.setLayout(new MigLayout("wrap 1, insets 0, gapy 12, fillx", "[0:0, grow, fill]", "[230:230:, fill][300::, fill]"));
            tblRecent.setAutoResizeMode(JTable.AUTO_RESIZE_OFF);
        }

        configureRecentTableColumns();
        tblRecent.revalidate();
        tblRecent.repaint();
        kpiGridPanel.revalidate();
        bottomSplitPanel.revalidate();
        contentBody.revalidate();
    }

    public void onRealtimeEvent(String eventName, model.kasir.Transaksi trx, String timestamp) {
        SwingUtilities.invokeLater(this::reloadDataSilently);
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

    /**
     * Renderer pill/badge semantik untuk kolom Status pada tabel transaksi terkini.
     */
    private static final class StatusBadgeRenderer extends JPanel implements TableCellRenderer {
        private final BadgeLabel badgeLabel;

        private StatusBadgeRenderer() {
            super(new GridBagLayout());
            setOpaque(true);
            badgeLabel = new BadgeLabel();
            add(badgeLabel);
        }

        @Override
        public Component getTableCellRendererComponent(
                JTable table, Object value, boolean isSelected, boolean hasFocus, int row, int column) {
            String raw = value != null ? value.toString().trim() : "";
            String display = raw.isEmpty() ? "-" : raw;
            String normalized = raw.toUpperCase(Locale.ROOT);

            Color fg;
            Color bg;
            switch (normalized) {
                case "SELESAI":
                case "COMPLETED":
                case "PAID":
                case "LUNAS":
                    fg = ThemeConfig.SUCCESS;
                    bg = ThemeConfig.SUCCESS_SOFT;
                    break;
                case "DIPROSES":
                case "PROCESSING":
                case "BREWING":
                case "SEDANG DISIAPKAN":
                case "SIAP DIAMBIL":
                    fg = ThemeConfig.ACCENT_COBALT;
                    bg = ThemeConfig.ACCENT_COBALT_SOFT;
                    break;
                case "MENUNGGU":
                case "PENDING":
                case "ANTRIAN":
                case "QUEUE":
                    fg = ThemeConfig.WARNING;
                    bg = ThemeConfig.WARNING_SOFT;
                    break;
                case "DIBATALKAN":
                case "CANCELLED":
                case "CANCELED":
                case "BATAL":
                case "FAILED":
                case "GAGAL":
                    fg = ThemeConfig.DANGER;
                    bg = ThemeConfig.DANGER_SOFT;
                    break;
                default:
                    fg = ThemeConfig.TEXT_SECONDARY;
                    bg = ThemeConfig.PRIMARY_SAND_TINT;
                    break;
            }

            setBackground(isSelected ? table.getSelectionBackground() : table.getBackground());
            badgeLabel.setText(display);
            badgeLabel.setForeground(fg);
            badgeLabel.setPillBackground(bg);
            return this;
        }

        private static final class BadgeLabel extends JLabel {
            private Color pillBackground = ThemeConfig.PRIMARY_SAND_TINT;

            private BadgeLabel() {
                setOpaque(false);
                setFont(ThemeConfig.FONT_META_BOLD);
                setBorder(new EmptyBorder(4, 10, 4, 10));
            }

            private void setPillBackground(Color pillBackground) {
                this.pillBackground = pillBackground;
            }

            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                try {
                    g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                    int w = getWidth();
                    int h = getHeight();
                    g2.setColor(pillBackground);
                    g2.fill(new RoundRectangle2D.Double(0, 0, w - 1.0, h - 1.0, h, h));
                } finally {
                    g2.dispose();
                }
                super.paintComponent(g);
            }
        }
    }
}
