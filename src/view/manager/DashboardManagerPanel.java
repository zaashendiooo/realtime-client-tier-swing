package view.manager;

import common.layout.ResponsiveBreakpoints;
import common.layout.ResponsiveBreakpoints.BreakpointCategory;
import common.theme.RoundedPanel;
import common.theme.ThemeConfig;
import controller.manager.ManagerController;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GridBagLayout;
import java.awt.Point;
import java.awt.Rectangle;
import java.awt.RenderingHints;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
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
import javax.swing.ToolTipManager;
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
    private DailySalesChartPanel chartPanel;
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

        JLabel lblSub = new JLabel("Ringkasan performa penjualan Kopi Kenangan hari ini, tren 7 hari terakhir, dan transaksi terkini secara real-time.");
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
        lblOmzetNote = new JLabel("Memuat data hari ini...");
        kpiGridPanel.add(createKpiCard("Total Omzet", lblOmzetVal, lblOmzetNote, ThemeConfig.SECONDARY_TERRA));

        lblTrxVal = new JLabel("0 Nota");
        lblTrxNote = new JLabel("Transaksi valid hari ini");
        kpiGridPanel.add(createKpiCard("Jumlah Transaksi", lblTrxVal, lblTrxNote, ThemeConfig.ACCENT_COBALT));

        lblBestVal = new JLabel("-");
        lblBestNote = new JLabel("0 cup/item terjual hari ini");
        kpiGridPanel.add(createKpiCard("Menu Terlaris", lblBestVal, lblBestNote, ThemeConfig.SUCCESS));

        lblAvgVal = new JLabel("Rp 0");
        lblAvgNote = new JLabel("Rata-rata belanja per transaksi hari ini");
        kpiGridPanel.add(createKpiCard("Rata-rata Nilai Pesanan", lblAvgVal, lblAvgNote, ThemeConfig.WARNING));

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

        // Kiri: Grafik Tren Penjualan 7 Hari Terakhir
        chartCard = new RoundedPanel(14, ThemeConfig.SURFACE, ThemeConfig.BORDER_SOFT, 1.0f);
        chartCard.setLayout(new BorderLayout(0, 10));
        chartCard.setBorder(new EmptyBorder(16, 18, 16, 18));

        JPanel chartHeader = new JPanel(new MigLayout("wrap 1, insets 0, gap 2, fillx", "[0:0, grow, fill]"));
        chartHeader.setOpaque(false);

        JLabel lblChartTitle = new JLabel("Tren Penjualan 7 Hari Terakhir");
        lblChartTitle.setFont(ThemeConfig.FONT_SECTION);
        lblChartTitle.setForeground(ThemeConfig.TEXT_PRIMARY);

        JLabel lblChartSub = new JLabel("Setiap 1 batang merepresentasikan total penjualan 1 hari");
        lblChartSub.setFont(ThemeConfig.FONT_META);
        lblChartSub.setForeground(ThemeConfig.TEXT_SECONDARY);

        chartHeader.add(lblChartTitle, "growx, w 0:pref:");
        chartHeader.add(lblChartSub, "growx, w 0:pref:");
        chartCard.add(chartHeader, BorderLayout.NORTH);

        chartPanel = new DailySalesChartPanel();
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
        centerTableHeader(tblRecent);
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
        configureColumn(tblRecent.getColumnModel().getColumn(1), 130, 160, createAlignedRenderer(SwingConstants.CENTER));
        configureColumn(tblRecent.getColumnModel().getColumn(2), 85, 100, createAlignedRenderer(SwingConstants.CENTER));
        configureColumn(tblRecent.getColumnModel().getColumn(3), 110, 125, createAlignedRenderer(SwingConstants.CENTER));
        configureColumn(tblRecent.getColumnModel().getColumn(4), 110, 125, new StatusBadgeRenderer());
    }

    private static void configureColumn(TableColumn col, int minWidth, int preferredWidth, TableCellRenderer renderer) {
        col.setMinWidth(minWidth);
        col.setPreferredWidth(preferredWidth);
        col.setCellRenderer(renderer);
    }

    private static void centerTableHeader(JTable table) {
        if (table == null || table.getTableHeader() == null) {
            return;
        }
        TableCellRenderer defaultRenderer = table.getTableHeader().getDefaultRenderer();
        table.getTableHeader().setDefaultRenderer((tbl, value, isSelected, hasFocus, row, column) -> {
            Component c = defaultRenderer.getTableCellRendererComponent(tbl, value, isSelected, hasFocus, row, column);
            if (c instanceof JLabel label) {
                label.setHorizontalAlignment(SwingConstants.CENTER);
            }
            return c;
        });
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
        lblOmzetNote.setText("Total pendapatan penjualan hari ini");
        lblTrxVal.setText(data.getTotalTransaksi() + " Nota");
        lblTrxNote.setText("Pesanan aktif & selesai hari ini");
        lblBestVal.setText(data.getMenuTerlaris() != null ? data.getMenuTerlaris() : "-");
        lblBestNote.setText(data.getMenuTerlarisQty() + " cup/item terjual hari ini");
        lblAvgVal.setText(ThemeConfig.formatRupiah(data.getRataRataOrder()));
        lblAvgNote.setText("Rata-rata belanja per transaksi hari ini");

        chartPanel.setData(data.getEffectiveDailySales());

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
            bottomSplitPanel.setLayout(new MigLayout("wrap 1, insets 0, gapy 12, fillx", "[0:0, grow, fill]", "[270:270:, fill][300::, fill]"));
            tblRecent.setAutoResizeMode(JTable.AUTO_RESIZE_OFF);
        } else {
            contentBody.setTrackViewportHeight(false);
            contentBody.setLayout(new MigLayout("wrap 1, insets 0, gapy 10, fillx", "[0:0, grow, fill]"));
            kpiGridPanel.setLayout(new MigLayout("wrap 1, insets 0, gapy 10, fillx", "[0:0, grow, fill]"));
            bottomSplitPanel.setLayout(new MigLayout("wrap 1, insets 0, gapy 12, fillx", "[0:0, grow, fill]", "[260:260:, fill][300::, fill]"));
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

    private static final class DailySalesChartPanel extends JPanel {
        private List<RingkasanOmzet.DailyStat> stats = Collections.emptyList();
        private Rectangle[] slotBounds = new Rectangle[0];
        private int hoveredIndex = -1;

        private DailySalesChartPanel() {
            setOpaque(false);
            setPreferredSize(new Dimension(260, 230));
            ToolTipManager.sharedInstance().registerComponent(this);

            MouseAdapter hoverHandler = new MouseAdapter() {
                @Override
                public void mouseMoved(MouseEvent e) {
                    int nextHover = findSlotIndex(e.getPoint());
                    if (nextHover != hoveredIndex) {
                        hoveredIndex = nextHover;
                        setCursor(hoveredIndex >= 0
                                ? Cursor.getPredefinedCursor(Cursor.HAND_CURSOR)
                                : Cursor.getDefaultCursor());
                        repaint();
                    }
                }

                @Override
                public void mouseExited(MouseEvent e) {
                    if (hoveredIndex != -1) {
                        hoveredIndex = -1;
                        setCursor(Cursor.getDefaultCursor());
                        repaint();
                    }
                }
            };
            addMouseMotionListener(hoverHandler);
            addMouseListener(hoverHandler);
        }

        private void setData(List<RingkasanOmzet.DailyStat> stats) {
            this.stats = stats != null ? stats : Collections.emptyList();
            this.hoveredIndex = -1;
            this.slotBounds = new Rectangle[this.stats.size()];
            repaint();
        }

        private int findSlotIndex(Point pt) {
            if (pt == null || slotBounds == null) {
                return -1;
            }
            for (int i = 0; i < slotBounds.length; i++) {
                Rectangle rect = slotBounds[i];
                if (rect != null && rect.contains(pt)) {
                    return i;
                }
            }
            return -1;
        }

        @Override
        public String getToolTipText(MouseEvent e) {
            int idx = findSlotIndex(e.getPoint());
            if (idx < 0 || idx >= stats.size()) {
                return null;
            }
            RingkasanOmzet.DailyStat s = stats.get(idx);
            String dateHeader = escapeHtml(s.getTooltipDateHeader());
            String omzetText = escapeHtml(ThemeConfig.formatRupiah(s.getOmzet()));
            return "<html><div style='padding:3px 4px;'>"
                    + "<b>" + dateHeader + "</b><br>"
                    + "Total Penjualan: <b>" + omzetText + "</b><br>"
                    + "Jumlah Transaksi: " + s.getJumlahTransaksi() + " transaksi"
                    + "</div></html>";
        }

        private static String escapeHtml(String raw) {
            if (raw == null) {
                return "";
            }
            return raw.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;");
        }

        private static String formatCompactRupiah(long omzet) {
            if (omzet <= 0) {
                return "0";
            }
            if (omzet >= 1_000_000L) {
                double jt = omzet / 1_000_000.0;
                if (jt >= 10 || Math.abs(jt - Math.rint(jt)) < 0.05) {
                    return Math.round(jt) + "jt";
                }
                return String.format(Locale.forLanguageTag("id-ID"), "%.1fjt", jt);
            }
            if (omzet >= 1_000L) {
                return Math.round(omzet / 1_000.0) + "rb";
            }
            return String.valueOf(omzet);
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
                    slotBounds = new Rectangle[0];
                    g2.setFont(ThemeConfig.FONT_BODY);
                    g2.setColor(ThemeConfig.TEXT_SECONDARY);
                    String msg = "Belum ada data penjualan 7 hari terakhir.";
                    FontMetrics fm = g2.getFontMetrics();
                    g2.drawString(msg, Math.max(8, (w - fm.stringWidth(msg)) / 2), h / 2);
                    return;
                }

                long maxOmzet = 1L;
                for (RingkasanOmzet.DailyStat s : stats) {
                    if (s.getOmzet() > maxOmzet) {
                        maxOmzet = s.getOmzet();
                    }
                }

                int padLeft = 12;
                int padRight = 12;
                int padTop = 26;
                int padBottom = 42;
                int chartW = Math.max(40, w - padLeft - padRight);
                int chartH = Math.max(40, h - padTop - padBottom);
                int baselineY = padTop + chartH;

                // Garis bantu horizontal halus & garis dasar
                g2.setColor(new Color(ThemeConfig.BORDER_SOFT.getRed(), ThemeConfig.BORDER_SOFT.getGreen(),
                        ThemeConfig.BORDER_SOFT.getBlue(), 120));
                g2.drawLine(padLeft, padTop + chartH / 3, padLeft + chartW, padTop + chartH / 3);
                g2.drawLine(padLeft, padTop + (2 * chartH) / 3, padLeft + chartW, padTop + (2 * chartH) / 3);
                g2.setColor(ThemeConfig.BORDER_SOFT);
                g2.drawLine(padLeft, baselineY, padLeft + chartW, baselineY);

                int count = stats.size();
                int slotW = Math.max(1, chartW / count);
                int barW = Math.min(44, Math.max(14, slotW - 14));

                int xAxisFontSize = slotW >= 62 ? 11 : (slotW >= 48 ? 10 : 9);
                Font dayFont = ThemeConfig.fontBold(xAxisFontSize);
                Font dateFont = ThemeConfig.fontPlain(xAxisFontSize);
                Font valFont = ThemeConfig.fontBold(slotW >= 52 ? 11 : 10);

                if (slotBounds.length != count) {
                    slotBounds = new Rectangle[count];
                }

                for (int i = 0; i < count; i++) {
                    RingkasanOmzet.DailyStat s = stats.get(i);
                    int slotX = padLeft + i * slotW;
                    slotBounds[i] = new Rectangle(slotX, padTop - 8, slotW, chartH + padBottom);

                    if (i == hoveredIndex) {
                        g2.setColor(ThemeConfig.PRIMARY_SAND_HOVER);
                        g2.fill(new RoundRectangle2D.Double(slotX + 2, padTop - 4, Math.max(8, slotW - 4), chartH + 4, 10, 10));
                    }

                    int barH = s.getOmzet() <= 0
                            ? 4
                            : Math.max(6, (int) Math.round((s.getOmzet() / (double) maxOmzet) * chartH));
                    int x = slotX + (slotW - barW) / 2;
                    int y = baselineY - barH;

                    if (s.getOmzet() <= 0) {
                        g2.setColor(ThemeConfig.PRIMARY_SAND_TINT);
                    } else if (i == hoveredIndex) {
                        g2.setColor(ThemeConfig.SECONDARY_TERRA_DARK);
                    } else {
                        g2.setColor(ThemeConfig.SECONDARY_TERRA);
                    }
                    g2.fill(new RoundRectangle2D.Double(x, y, barW, barH, 8, 8));

                    // Label nominal ringkas di atas batang
                    g2.setFont(valFont);
                    g2.setColor(ThemeConfig.TEXT_PRIMARY);
                    FontMetrics valFm = g2.getFontMetrics();
                    String valLabel = formatCompactRupiah(s.getOmzet());
                    int valW = valFm.stringWidth(valLabel);
                    if (valW <= slotW - 2) {
                        int valX = Math.max(2, Math.min(w - valW - 2, x + (barW - valW) / 2));
                        g2.drawString(valLabel, valX, Math.max(12, y - 5));
                    }

                    // Label 2 baris di bawah batang: Nama Hari (atas) & Tanggal (bawah)
                    int slotCenterX = slotX + slotW / 2;
                    g2.setFont(dayFont);
                    g2.setColor(ThemeConfig.TEXT_PRIMARY);
                    FontMetrics dayFm = g2.getFontMetrics();
                    String dayLabel = s.getDayShortLabel();
                    int dayW = dayFm.stringWidth(dayLabel);
                    int dayX = Math.max(2, Math.min(w - dayW - 2, slotCenterX - dayW / 2));
                    g2.drawString(dayLabel, dayX, baselineY + 15);

                    String dateLabel = s.getDateShortLabel();
                    if (!dateLabel.isEmpty()) {
                        g2.setFont(dateFont);
                        g2.setColor(ThemeConfig.TEXT_SECONDARY);
                        FontMetrics dateFm = g2.getFontMetrics();
                        int dateW = dateFm.stringWidth(dateLabel);
                        int dateX = Math.max(2, Math.min(w - dateW - 2, slotCenterX - dateW / 2));
                        g2.drawString(dateLabel, dateX, baselineY + 30);
                    }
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
                setHorizontalAlignment(SwingConstants.CENTER);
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
