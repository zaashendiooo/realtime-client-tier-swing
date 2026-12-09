package view.kasir;

import com.formdev.flatlaf.FlatClientProperties;
import com.formdev.flatlaf.ui.FlatLineBorder;
import common.component.DatePickerField;
import common.config.AppConfig;
import common.layout.ResponsiveBreakpoints;
import common.theme.RoundedPanel;
import common.theme.ThemeConfig;
import controller.kasir.TransaksiController;
import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Insets;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.time.LocalDate;
import java.util.function.Consumer;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JProgressBar;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.ListSelectionModel;
import javax.swing.SwingConstants;
import javax.swing.SwingUtilities;
import javax.swing.Timer;
import javax.swing.border.EmptyBorder;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.TableColumn;
import model.kasir.Transaksi;
import net.miginfocom.swing.MigLayout;
import view.kasir.tablemodel.TransaksiTableModel;

/**
 * Panel Riwayat Transaksi Kasir (Sidebar: Transaksi).
 * Mendukung pencarian live Nota/Customer dengan debounce 320ms, DatePickerField
 * (referensi modul Manager), JTable 8 kolom, animasi loading + "● Ready",
 * serta tata letak responsif 6 threshold {@link ResponsiveBreakpoints}.
 */
public class RiwayatTransaksiPanel extends JPanel {

    private static final String[] SPINNER_FRAMES = {"◐", "◓", "◑", "◒"};
    private static final String[] DOT_FRAMES = {".", "..", "..."};
    private static final int LIVE_DEBOUNCE_MS = 320;

    private enum FilterLayoutMode {
        WIDE, MEDIUM, STACKED
    }

    private final TransaksiController controller;
    private final TransaksiTableModel tableModel;

    private JLabel lblTitle;
    private JLabel lblSubtitle;
    private RoundedPanel mainCard;
    private JPanel filterBar;
    private JPanel boxSearch;
    private JPanel boxMetode;
    private JPanel boxDari;
    private JPanel boxSampai;
    private JLabel spacerTerapkan;
    private JLabel spacerReset;
    private JPanel boxTerapkan;
    private JPanel boxReset;

    private JTextField txtNoNota;
    private JComboBox<String> cmbMetode;
    private DatePickerField dpDariTanggal;
    private DatePickerField dpSampaiTanggal;
    private JButton btnTerapkan;
    private JButton btnReset;

    private JTable tblTransaksi;
    private JPanel footerPanel;
    private JPanel statusPanel;
    private JPanel paginationPanel;
    private JProgressBar loadingProgressBar;
    private JLabel lblStatusAndTotal;
    private JButton btnPrev;
    private JLabel lblPageInfo;
    private JButton btnNext;
    private Consumer<Boolean> serverStatusListener;

    private FilterLayoutMode activeFilterMode = null;
    private Boolean activeStackedFooter = null;

    private Timer loadingAnimTimer;
    private Timer liveFilterTimer;
    private boolean isLoading = false;
    private boolean suppressLiveFilterEvents = false;
    private String baseLoadingMessage = "Sedang memuat data transaksi";
    private int animTick = 0;

    public RiwayatTransaksiPanel(TransaksiController controller) {
        this.controller = controller;
        this.tableModel = new TransaksiTableModel();

        setBackground(ThemeConfig.BG_CANVAS);
        setLayout(new MigLayout("wrap 1, insets 20 24 20 24, gapy 16, hidemode 3, fill", "[0:0, grow, fill]", "[]12[grow, fill]"));

        initTimers();
        initHeader();
        initMainCard();
        rebuildLayout(1280);
        if (AppConfig.USE_MOCK_DATA) {
            reloadData();
        }
    }

    public void setServerStatusListener(Consumer<Boolean> listener) {
        this.serverStatusListener = listener;
    }

    private void initTimers() {
        loadingAnimTimer = new Timer(130, e -> {
            if (!isLoading) {
                return;
            }
            String spinner = SPINNER_FRAMES[animTick % SPINNER_FRAMES.length];
            String dots = DOT_FRAMES[animTick % DOT_FRAMES.length];
            lblStatusAndTotal.setText(spinner + " " + baseLoadingMessage + dots);
            animTick++;
        });

        liveFilterTimer = new Timer(LIVE_DEBOUNCE_MS, e -> triggerLiveFilterReload());
        liveFilterTimer.setRepeats(false);
    }

    @Override
    public void removeNotify() {
        if (loadingAnimTimer != null && loadingAnimTimer.isRunning()) {
            loadingAnimTimer.stop();
        }
        if (liveFilterTimer != null && liveFilterTimer.isRunning()) {
            liveFilterTimer.stop();
        }
        super.removeNotify();
    }

    private void initHeader() {
        JPanel header = new JPanel(new MigLayout("wrap 1, insets 0, gap 2, hidemode 3, fillx", "[0:0, grow, fill]"));
        header.setOpaque(false);

        lblTitle = new JLabel("Riwayat Transaksi");
        lblTitle.setFont(ThemeConfig.FONT_TITLE);
        lblTitle.setForeground(ThemeConfig.TEXT_PRIMARY);

        lblSubtitle = new JLabel("Cari nomor nota atau nama customer secara real-time, filter tanggal, dan cetak ulang struk.");
        lblSubtitle.setFont(ThemeConfig.FONT_SUBTITLE);
        lblSubtitle.setForeground(ThemeConfig.TEXT_SECONDARY);

        header.add(lblTitle, "growx");
        header.add(lblSubtitle, "growx");
        add(header, "growx");
    }

    private void initMainCard() {
        mainCard = new RoundedPanel(14, ThemeConfig.SURFACE, ThemeConfig.BORDER_SOFT, 1.0f);
        mainCard.setLayout(new MigLayout("wrap 1, insets 18, gapy 14, fill", "[0:0, grow, fill]", "[]10[grow, fill]10[]"));

        // Komponen Baris Filter
        filterBar = new JPanel();
        filterBar.setOpaque(false);

        txtNoNota = new JTextField();
        txtNoNota.setPreferredSize(new Dimension(160, 38));
        txtNoNota.setMinimumSize(new Dimension(0, 38));
        txtNoNota.putClientProperty(FlatClientProperties.PLACEHOLDER_TEXT, "Cari no. nota atau nama customer...");
        txtNoNota.setBorder(new FlatLineBorder(new Insets(6, 10, 6, 10), ThemeConfig.BORDER_SOFT, 1.0f, 10));
        txtNoNota.getDocument().addDocumentListener(new DocumentListener() {
            @Override
            public void insertUpdate(DocumentEvent e) {
                onSearchChanged();
            }

            @Override
            public void removeUpdate(DocumentEvent e) {
                onSearchChanged();
            }

            @Override
            public void changedUpdate(DocumentEvent e) {
                onSearchChanged();
            }
        });

        cmbMetode = new JComboBox<>(new String[]{"Semua", "Tunai", "QRIS"});
        cmbMetode.setPreferredSize(new Dimension(130, 38));
        cmbMetode.setMinimumSize(new Dimension(0, 38));
        cmbMetode.addActionListener(e -> {
            if (suppressLiveFilterEvents) {
                return;
            }
            if (liveFilterTimer != null && liveFilterTimer.isRunning()) {
                liveFilterTimer.stop();
            }
            triggerLiveFilterReload();
        });

        dpDariTanggal = new DatePickerField(null, true);
        dpDariTanggal.setPreferredSize(new Dimension(145, 38));
        dpDariTanggal.setMinimumSize(new Dimension(0, 38));
        dpDariTanggal.addDateChangeListener(this::onDateRangeChanged);

        dpSampaiTanggal = new DatePickerField(null, true);
        dpSampaiTanggal.setPreferredSize(new Dimension(145, 38));
        dpSampaiTanggal.setMinimumSize(new Dimension(0, 38));
        dpSampaiTanggal.addDateChangeListener(this::onDateRangeChanged);

        btnTerapkan = ThemeConfig.createTerracottaButton("Terapkan", 10);
        btnTerapkan.setPreferredSize(new Dimension(100, 38));
        btnTerapkan.setMinimumSize(new Dimension(0, 38));
        btnTerapkan.addActionListener(e -> applyFilters());

        btnReset = ThemeConfig.createOutlineButton("Reset", 10);
        btnReset.setPreferredSize(new Dimension(90, 38));
        btnReset.setMinimumSize(new Dimension(0, 38));
        btnReset.addActionListener(e -> resetFilters());

        boxSearch = createFieldBox("Cari Nota / Customer", txtNoNota);
        boxMetode = createFieldBox("Metode", cmbMetode);
        boxDari = createFieldBox("Dari tanggal", dpDariTanggal);
        boxSampai = createFieldBox("Sampai tanggal", dpSampaiTanggal);

        spacerTerapkan = new JLabel(" ");
        spacerTerapkan.setFont(ThemeConfig.FONT_META_BOLD);
        boxTerapkan = wrapBottomAligned(btnTerapkan, spacerTerapkan);

        spacerReset = new JLabel(" ");
        spacerReset.setFont(ThemeConfig.FONT_META_BOLD);
        boxReset = wrapBottomAligned(btnReset, spacerReset);

        mainCard.add(filterBar, "growx");

        // Tabel Transaksi (8 Kolom)
        tblTransaksi = new JTable(tableModel);
        tblTransaksi.setFont(ThemeConfig.FONT_BODY);
        tblTransaksi.setRowHeight(42);
        tblTransaksi.setShowVerticalLines(false);
        tblTransaksi.setShowHorizontalLines(true);
        tblTransaksi.setGridColor(ThemeConfig.BORDER_SOFT);
        tblTransaksi.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        tblTransaksi.setSelectionBackground(ThemeConfig.PRIMARY_SAND_HOVER);
        tblTransaksi.setSelectionForeground(ThemeConfig.TEXT_PRIMARY);
        tblTransaksi.getTableHeader().setReorderingAllowed(false);
        tblTransaksi.getTableHeader().setPreferredSize(new Dimension(0, 38));
        tblTransaksi.getTableHeader().setBorder(BorderFactory.createMatteBorder(0, 0, 1, 0, ThemeConfig.BORDER_SOFT));

        configureColumnsAndRenderers();

        tblTransaksi.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                int row = tblTransaksi.rowAtPoint(e.getPoint());
                int col = tblTransaksi.columnAtPoint(e.getPoint());
                if (row >= 0 && (col == 7 || e.getClickCount() == 2)) {
                    Transaksi selected = tableModel.getTransaksiAt(row);
                    if (selected != null) {
                        new StrukDialog(SwingUtilities.getWindowAncestor(RiwayatTransaksiPanel.this), selected).setVisible(true);
                    }
                }
            }
        });
        tblTransaksi.addMouseMotionListener(new MouseAdapter() {
            @Override
            public void mouseMoved(MouseEvent e) {
                int col = tblTransaksi.columnAtPoint(e.getPoint());
                tblTransaksi.setCursor(col == 7
                        ? Cursor.getPredefinedCursor(Cursor.HAND_CURSOR)
                        : Cursor.getDefaultCursor());
            }
        });

        JScrollPane tableScroll = new JScrollPane(tblTransaksi);
        tableScroll.setBorder(BorderFactory.createLineBorder(ThemeConfig.BORDER_SOFT, 1));
        tableScroll.getViewport().setBackground(ThemeConfig.SURFACE);
        mainCard.add(tableScroll, "grow");

        // Footer Status Loading/Ready + Pagination
        footerPanel = new JPanel();
        footerPanel.setOpaque(false);

        statusPanel = new JPanel(new MigLayout("insets 0, gapx 10, hidemode 3, aligny center", "[][]", "[34!, center]"));
        statusPanel.setOpaque(false);

        loadingProgressBar = new JProgressBar();
        loadingProgressBar.setIndeterminate(false);
        loadingProgressBar.setPreferredSize(new Dimension(90, 6));
        loadingProgressBar.setMinimumSize(new Dimension(90, 6));
        loadingProgressBar.setMaximumSize(new Dimension(90, 6));
        loadingProgressBar.setForeground(ThemeConfig.ACCENT_COBALT);
        loadingProgressBar.setBackground(ThemeConfig.ACCENT_COBALT_SOFT);
        loadingProgressBar.setBorderPainted(false);
        loadingProgressBar.setVisible(false);

        lblStatusAndTotal = new JLabel(" ");
        lblStatusAndTotal.setFont(ThemeConfig.FONT_BODY_BOLD);
        lblStatusAndTotal.setForeground(ThemeConfig.TEXT_PRIMARY);

        statusPanel.add(loadingProgressBar);
        statusPanel.add(lblStatusAndTotal);

        paginationPanel = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        paginationPanel.setOpaque(false);

        btnPrev = ThemeConfig.createOutlineButton("Sebelumnya", 8);
        btnPrev.setPreferredSize(new Dimension(112, 34));
        btnPrev.addActionListener(e -> {
            if (!isLoading && controller.canPrevPage()) {
                controller.prevPage();
                reloadData("Sedang memuat halaman sebelumnya...");
            }
        });

        lblPageInfo = new JLabel("1 / 1", SwingConstants.CENTER);
        lblPageInfo.setFont(ThemeConfig.FONT_BODY_BOLD);
        lblPageInfo.setForeground(ThemeConfig.TEXT_PRIMARY);
        lblPageInfo.setMinimumSize(new Dimension(72, 34));
        lblPageInfo.setBorder(new EmptyBorder(0, 8, 0, 8));

        btnNext = ThemeConfig.createOutlineButton("Berikutnya", 8);
        btnNext.setPreferredSize(new Dimension(112, 34));
        btnNext.addActionListener(e -> {
            if (!isLoading && controller.canNextPage()) {
                controller.nextPage();
                reloadData("Sedang memuat halaman berikutnya...");
            }
        });

        paginationPanel.add(btnPrev);
        paginationPanel.add(lblPageInfo);
        paginationPanel.add(btnNext);

        mainCard.add(footerPanel, "growx");

        add(mainCard, "grow");
    }

    private JPanel createFieldBox(String label, Component field) {
        JPanel box = new JPanel(new MigLayout("wrap 1, insets 0, gap 4, fillx", "[0:0, grow, fill]"));
        box.setOpaque(false);
        JLabel lbl = new JLabel(label);
        lbl.setFont(ThemeConfig.FONT_META_BOLD);
        lbl.setForeground(ThemeConfig.TEXT_SECONDARY);
        box.add(lbl, "growx");
        box.add(field, "growx, height 38!");
        return box;
    }

    private JPanel wrapBottomAligned(JButton button, JLabel spacer) {
        JPanel box = new JPanel(new MigLayout("wrap 1, insets 0, gap 4, hidemode 3, fillx", "[0:0, grow, fill]"));
        box.setOpaque(false);
        box.add(spacer);
        box.add(button, "growx, height 38!");
        return box;
    }

    private void configureColumnsAndRenderers() {
        DefaultTableCellRenderer standardRenderer = new DefaultTableCellRenderer() {
            @Override
            public Component getTableCellRendererComponent(
                    JTable table, Object value, boolean isSelected, boolean hasFocus, int row, int column) {
                JLabel lbl = (JLabel) super.getTableCellRendererComponent(table, value, isSelected, hasFocus, row, column);
                lbl.setBorder(new EmptyBorder(0, 12, 0, 12));
                if (column == 6) {
                    lbl.setHorizontalAlignment(SwingConstants.RIGHT);
                    lbl.setFont(ThemeConfig.FONT_BODY_BOLD);
                    lbl.setForeground(ThemeConfig.SECONDARY_TERRA);
                } else if (column == 0) {
                    lbl.setHorizontalAlignment(SwingConstants.LEFT);
                    lbl.setFont(ThemeConfig.FONT_BODY_BOLD);
                    lbl.setForeground(ThemeConfig.TEXT_PRIMARY);
                } else {
                    lbl.setHorizontalAlignment(SwingConstants.LEFT);
                    lbl.setFont(ThemeConfig.FONT_BODY);
                    lbl.setForeground(ThemeConfig.TEXT_PRIMARY);
                }
                if (!isSelected) {
                    lbl.setBackground(ThemeConfig.SURFACE);
                }
                return lbl;
            }
        };

        for (int i = 0; i < 7; i++) {
            tblTransaksi.getColumnModel().getColumn(i).setCellRenderer(standardRenderer);
        }

        // Status column renderer (kolom 5)
        tblTransaksi.getColumnModel().getColumn(5).setCellRenderer(new DefaultTableCellRenderer() {
            @Override
            public Component getTableCellRendererComponent(
                    JTable table, Object value, boolean isSelected, boolean hasFocus, int row, int column) {
                JLabel lbl = (JLabel) super.getTableCellRendererComponent(table, value, isSelected, hasFocus, row, column);
                lbl.setBorder(new EmptyBorder(0, 12, 0, 12));
                lbl.setFont(ThemeConfig.FONT_META_BOLD);
                String status = value != null ? value.toString() : "";
                if ("Selesai".equalsIgnoreCase(status)) {
                    lbl.setForeground(ThemeConfig.SUCCESS);
                } else if ("Siap Diambil".equalsIgnoreCase(status)) {
                    lbl.setForeground(ThemeConfig.ACCENT_COBALT);
                } else {
                    lbl.setForeground(ThemeConfig.WARNING);
                }
                if (!isSelected) {
                    lbl.setBackground(ThemeConfig.SURFACE);
                }
                return lbl;
            }
        });

        // Action Struk button renderer (kolom 7)
        TableColumn actionCol = tblTransaksi.getColumnModel().getColumn(7);
        actionCol.setMinWidth(90);
        actionCol.setMaxWidth(108);
        actionCol.setPreferredWidth(96);
        actionCol.setCellRenderer((table, value, isSelected, hasFocus, row, column) -> {
            JPanel cell = new JPanel(new FlowLayout(FlowLayout.CENTER, 0, 6));
            cell.setBackground(isSelected ? ThemeConfig.PRIMARY_SAND_HOVER : ThemeConfig.SURFACE);
            RoundedPanel btnPill = new RoundedPanel(8, ThemeConfig.PRIMARY_SAND_TINT, ThemeConfig.PRIMARY_SAND, 1f);
            btnPill.setLayout(new FlowLayout(FlowLayout.CENTER, 12, 3));
            JLabel lbl = new JLabel("Struk");
            lbl.setFont(ThemeConfig.FONT_META_BOLD);
            lbl.setForeground(ThemeConfig.SECONDARY_TERRA);
            btnPill.add(lbl);
            cell.add(btnPill);
            return cell;
        });

        tblTransaksi.getColumnModel().getColumn(0).setPreferredWidth(150);
        tblTransaksi.getColumnModel().getColumn(0).setMinWidth(135);
        tblTransaksi.getColumnModel().getColumn(1).setPreferredWidth(140);
        tblTransaksi.getColumnModel().getColumn(1).setMinWidth(130);
        tblTransaksi.getColumnModel().getColumn(2).setPreferredWidth(135);
        tblTransaksi.getColumnModel().getColumn(2).setMinWidth(115);
        tblTransaksi.getColumnModel().getColumn(3).setPreferredWidth(145);
        tblTransaksi.getColumnModel().getColumn(3).setMinWidth(120);
        tblTransaksi.getColumnModel().getColumn(4).setPreferredWidth(75);
        tblTransaksi.getColumnModel().getColumn(4).setMinWidth(70);
        tblTransaksi.getColumnModel().getColumn(5).setPreferredWidth(105);
        tblTransaksi.getColumnModel().getColumn(5).setMinWidth(95);
        tblTransaksi.getColumnModel().getColumn(6).setPreferredWidth(105);
        tblTransaksi.getColumnModel().getColumn(6).setMinWidth(95);
    }

    public void applyResponsiveBreakpoint(int innerWidth) {
        rebuildLayout(innerWidth);
    }

    /**
     * Menyusun ulang baris filter, mode tabel, dan footer sesuai 6 threshold {@link ResponsiveBreakpoints}.
     */
    public void rebuildLayout(int innerWidth) {
        boolean isSmall = innerWidth <= ResponsiveBreakpoints.INTERMEDIATE_VIEW_MAX;
        boolean isCompact = innerWidth <= ResponsiveBreakpoints.COMPACT_VIEW_MAX;
        boolean isSplitOrCompact = innerWidth <= ResponsiveBreakpoints.SPLIT_VIEW_MAX;

        lblTitle.setFont(isSmall ? ThemeConfig.FONT_TITLE_COMPACT : ThemeConfig.FONT_TITLE);
        lblSubtitle.setVisible(!isCompact);
        setLayout(new MigLayout(
                "wrap 1, " + (isSplitOrCompact ? "insets 12, gapy 10" : "insets 18 22 18 22, gapy 14") + ", hidemode 3, fill",
                "[0:0, grow, fill]",
                "[]10[grow, fill]"));

        FilterLayoutMode targetFilterMode;
        if (innerWidth > ResponsiveBreakpoints.DESKTOP_SMALL_MAX) {
            targetFilterMode = FilterLayoutMode.WIDE;
        } else if (innerWidth > ResponsiveBreakpoints.SPLIT_VIEW_MAX) {
            targetFilterMode = FilterLayoutMode.MEDIUM;
        } else {
            targetFilterMode = FilterLayoutMode.STACKED;
        }

        if (activeFilterMode != targetFilterMode) {
            activeFilterMode = targetFilterMode;
            filterBar.removeAll();
            boolean showSpacers = targetFilterMode != FilterLayoutMode.STACKED;
            spacerTerapkan.setVisible(showSpacers);
            spacerReset.setVisible(showSpacers);

            if (targetFilterMode == FilterLayoutMode.WIDE) {
                filterBar.setLayout(new MigLayout(
                        "wrap 6, insets 0, gap 10, fillx",
                        "[0:0, grow, fill][125!][145!][145!][100!][90!]"));
                filterBar.add(boxSearch, "growx");
                filterBar.add(boxMetode, "growx");
                filterBar.add(boxDari, "growx");
                filterBar.add(boxSampai, "growx");
                filterBar.add(boxTerapkan, "growx");
                filterBar.add(boxReset, "growx");
            } else if (targetFilterMode == FilterLayoutMode.MEDIUM) {
                filterBar.setLayout(new MigLayout(
                        "wrap 4, insets 0, gap 10, fillx",
                        "[0:0, grow, fill][0:0, grow, fill][108!][96!]"));
                filterBar.add(boxSearch, "span 3, growx");
                filterBar.add(boxMetode, "growx");
                filterBar.add(boxDari, "growx");
                filterBar.add(boxSampai, "growx");
                filterBar.add(boxTerapkan, "growx");
                filterBar.add(boxReset, "growx");
            } else {
                filterBar.setLayout(new MigLayout(
                        "wrap 2, insets 0, gap 8, fillx",
                        "[0:0, grow, fill][0:0, grow, fill]"));
                filterBar.add(boxSearch, "span 2, growx");
                filterBar.add(boxMetode, "span 2, growx");
                filterBar.add(boxDari, "growx");
                filterBar.add(boxSampai, "growx");
                filterBar.add(boxTerapkan, "growx");
                filterBar.add(boxReset, "growx");
            }
            filterBar.revalidate();
        }

        boolean stackedFooter = isSplitOrCompact;
        if (activeStackedFooter == null || activeStackedFooter != stackedFooter) {
            activeStackedFooter = stackedFooter;
            footerPanel.removeAll();
            tblTransaksi.setAutoResizeMode(stackedFooter
                    ? JTable.AUTO_RESIZE_OFF
                    : JTable.AUTO_RESIZE_SUBSEQUENT_COLUMNS);

            if (stackedFooter) {
                footerPanel.setLayout(new MigLayout("wrap 1, insets 0, gapy 8, fillx", "[0:0, grow, fill]"));
                paginationPanel.setLayout(new FlowLayout(FlowLayout.LEFT, 8, 0));
                footerPanel.add(statusPanel, "growx");
                footerPanel.add(paginationPanel, "growx");
            } else {
                footerPanel.setLayout(new BorderLayout(16, 0));
                paginationPanel.setLayout(new FlowLayout(FlowLayout.RIGHT, 8, 0));
                footerPanel.add(statusPanel, BorderLayout.WEST);
                footerPanel.add(paginationPanel, BorderLayout.EAST);
            }
            footerPanel.revalidate();
        }

        revalidate();
        repaint();
    }

    public void reloadData() {
        reloadData("Sedang memuat data transaksi...");
    }

    public void reloadData(String customLoadingMessage) {
        setLoadingState(true, customLoadingMessage);
        controller.loadTransaksi(
                () -> {
                    if (serverStatusListener != null) {
                        serverStatusListener.accept(Boolean.TRUE);
                    }
                    refreshTableRowsAndPages();
                    setLoadingState(false, null);
                },
                err -> {
                    if (serverStatusListener != null) {
                        serverStatusListener.accept(Boolean.FALSE);
                    }
                    refreshTableRowsAndPages();
                    setLoadingState(false, "Gagal memuat data");
                    Object[] options = {"Coba Hubungkan Ulang", "Tutup"};
                    int choice = JOptionPane.showOptionDialog(
                            SwingUtilities.getWindowAncestor(this),
                            err + "\n\nTips: Pastikan MySQL aktif dan server PHP berjalan di port 8000 (php -S localhost:8000 -t public public/router.php).",
                            "Gagal Memuat Transaksi",
                            JOptionPane.YES_NO_OPTION,
                            JOptionPane.ERROR_MESSAGE,
                            null,
                            options,
                            options[0]);
                    if (choice == 0) {
                        SwingUtilities.invokeLater(this::reloadData);
                    }
                });
    }

    /**
     * Memuat ulang riwayat transaksi secara senyap mempertahankan filter aktif (dipicu event WebSocket).
     */
    public void reloadDataSilent() {
        controller.loadTransaksi(
                () -> {
                    if (serverStatusListener != null) {
                        serverStatusListener.accept(Boolean.TRUE);
                    }
                    refreshTableRowsAndPages();
                    if (!isLoading) {
                        setLoadingState(false, null);
                    }
                },
                err -> System.err.println("Silent transaksi sync failed: " + err));
    }

    public void reloadDataSilently() {
        reloadDataSilent();
    }

    public void onOrderStatusUpdated(String noNota, String newStatus) {
        tableModel.updateStatusByNoNota(noNota, newStatus);
    }

    private void onSearchChanged() {
        if (suppressLiveFilterEvents) {
            return;
        }
        if (liveFilterTimer != null) {
            liveFilterTimer.restart();
        }
    }

    private void onDateRangeChanged() {
        if (suppressLiveFilterEvents) {
            return;
        }
        if (dpDariTanggal.isInputInvalid() || dpSampaiTanggal.isInputInvalid()) {
            if (liveFilterTimer != null && liveFilterTimer.isRunning()) {
                liveFilterTimer.stop();
            }
            return;
        }
        LocalDate dari = dpDariTanggal.getDate();
        LocalDate sampai = dpSampaiTanggal.getDate();
        if (dari != null && sampai != null && dari.isAfter(sampai)) {
            dpDariTanggal.setErrorHighlight(true);
            dpSampaiTanggal.setErrorHighlight(true);
            if (liveFilterTimer != null && liveFilterTimer.isRunning()) {
                liveFilterTimer.stop();
            }
            return;
        }
        dpDariTanggal.setErrorHighlight(false);
        dpSampaiTanggal.setErrorHighlight(false);
        if (liveFilterTimer != null) {
            liveFilterTimer.restart();
        }
    }

    private void triggerLiveFilterReload() {
        if (dpDariTanggal.isInputInvalid() || dpSampaiTanggal.isInputInvalid()) {
            return;
        }
        LocalDate dari = dpDariTanggal.getDate();
        LocalDate sampai = dpSampaiTanggal.getDate();
        if (dari != null && sampai != null && dari.isAfter(sampai)) {
            return;
        }

        controller.applyFilter(
                txtNoNota.getText(),
                (String) cmbMetode.getSelectedItem(),
                dari,
                sampai);
        reloadData("Sedang memuat data transaksi...");
    }

    private void setLoadingState(boolean loading, String customMessage) {
        if (loading) {
            isLoading = true;
            baseLoadingMessage = (customMessage != null && !customMessage.isBlank())
                    ? customMessage.replaceAll("\\.+$", "").trim()
                    : "Sedang memuat data transaksi";
            animTick = 1;

            lblStatusAndTotal.setForeground(ThemeConfig.ACCENT_COBALT);
            lblStatusAndTotal.setText("◐ " + baseLoadingMessage + "...");

            loadingProgressBar.setVisible(true);
            loadingProgressBar.setIndeterminate(true);
            if (loadingAnimTimer != null && !loadingAnimTimer.isRunning()) {
                loadingAnimTimer.start();
            }

            btnPrev.setEnabled(false);
            btnNext.setEnabled(false);
            btnTerapkan.setEnabled(false);
            btnReset.setEnabled(false);
            boolean filterFocused = txtNoNota.isFocusOwner()
                    || dpDariTanggal.getTextField().isFocusOwner()
                    || dpSampaiTanggal.getTextField().isFocusOwner();
            if (!filterFocused) {
                setCursor(Cursor.getPredefinedCursor(Cursor.WAIT_CURSOR));
            }
        } else {
            isLoading = false;
            if (loadingAnimTimer != null && loadingAnimTimer.isRunning()) {
                loadingAnimTimer.stop();
            }
            loadingProgressBar.setIndeterminate(false);
            loadingProgressBar.setVisible(false);
            setCursor(Cursor.getDefaultCursor());

            btnTerapkan.setEnabled(true);
            btnReset.setEnabled(true);
            btnPrev.setEnabled(controller.canPrevPage());
            btnNext.setEnabled(controller.canNextPage());

            if (customMessage != null && !customMessage.isBlank()) {
                lblStatusAndTotal.setForeground(ThemeConfig.DANGER);
                lblStatusAndTotal.setText("● " + customMessage);
            } else {
                lblStatusAndTotal.setForeground(ThemeConfig.TEXT_PRIMARY);
                lblStatusAndTotal.setText("<html><span style='color:#1E7E34;'>&#9679; Ready</span>"
                        + "<span style='color:#6E655F;'>&nbsp;&nbsp;&bull;&nbsp;&nbsp;</span>"
                        + "<span style='color:#1E1B18;'>" + controller.getFormattedTotalCountText() + "</span></html>");
            }
        }
        revalidate();
        repaint();
    }

    private void applyFilters() {
        if (liveFilterTimer != null && liveFilterTimer.isRunning()) {
            liveFilterTimer.stop();
        }
        if (dpDariTanggal.isInputInvalid() || dpSampaiTanggal.isInputInvalid()) {
            JOptionPane.showMessageDialog(
                    SwingUtilities.getWindowAncestor(this),
                    "Format tanggal harus dd/MM/yyyy (contoh: 09/12/2026).",
                    "Filter Tidak Valid",
                    JOptionPane.WARNING_MESSAGE);
            return;
        }
        LocalDate dari = dpDariTanggal.getDate();
        LocalDate sampai = dpSampaiTanggal.getDate();
        try {
            controller.applyFilter(
                    txtNoNota.getText(),
                    (String) cmbMetode.getSelectedItem(),
                    dari,
                    sampai);
            dpDariTanggal.setErrorHighlight(false);
            dpSampaiTanggal.setErrorHighlight(false);
            reloadData("Sedang memuat data transaksi...");
        } catch (IllegalArgumentException ex) {
            dpDariTanggal.setErrorHighlight(true);
            dpSampaiTanggal.setErrorHighlight(true);
            JOptionPane.showMessageDialog(
                    SwingUtilities.getWindowAncestor(this),
                    ex.getMessage(),
                    "Filter Tidak Valid",
                    JOptionPane.WARNING_MESSAGE);
        }
    }

    private void resetFilters() {
        suppressLiveFilterEvents = true;
        try {
            if (liveFilterTimer != null && liveFilterTimer.isRunning()) {
                liveFilterTimer.stop();
            }
            txtNoNota.setText("");
            cmbMetode.setSelectedIndex(0);
            dpDariTanggal.clearDate();
            dpSampaiTanggal.clearDate();
        } finally {
            suppressLiveFilterEvents = false;
        }
        controller.resetFilter();
        reloadData("Sedang memuat data transaksi...");
    }

    private void refreshTableRowsAndPages() {
        tableModel.setRows(controller.getCurrentPageItems());
        lblPageInfo.setText(controller.getPageInfoText());
    }

    // ==================== GETTERS UNTUK VERIFIKASI OTOMATIS ====================

    public boolean isLoadingState() {
        return isLoading;
    }

    public boolean isProgressBarVisible() {
        return loadingProgressBar != null && loadingProgressBar.isVisible();
    }

    public String getStatusAndTotalText() {
        return lblStatusAndTotal != null ? lblStatusAndTotal.getText() : "";
    }

    public JTextField getTxtNoNota() {
        return txtNoNota;
    }

    public JComboBox<String> getCmbMetode() {
        return cmbMetode;
    }

    public DatePickerField getDpDariTanggal() {
        return dpDariTanggal;
    }

    public DatePickerField getDpSampaiTanggal() {
        return dpSampaiTanggal;
    }

    public JPanel getFilterBarPanel() {
        return filterBar;
    }

    public JPanel getFooterPanel() {
        return footerPanel;
    }

    public JTable getTblTransaksi() {
        return tblTransaksi;
    }
}
