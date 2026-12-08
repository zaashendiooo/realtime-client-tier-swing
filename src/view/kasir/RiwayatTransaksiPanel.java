package view.kasir;

import com.formdev.flatlaf.FlatClientProperties;
import com.formdev.flatlaf.ui.FlatLineBorder;
import common.config.AppConfig;
import common.theme.RoundedPanel;
import common.theme.ThemeConfig;
import controller.kasir.TransaksiController;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Insets;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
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
 * Menyediakan live search/filter dengan debounce 320ms (Nomor Nota, Metode, Rentang Tanggal),
 * JTable 8 kolom (termasuk Customer), animasi loading + status "● Ready",
 * server-side pagination, dan dialog Struk.
 */
public class RiwayatTransaksiPanel extends JPanel {

    private static final String[] SPINNER_FRAMES = {"◐", "◓", "◑", "◒"};
    private static final String[] DOT_FRAMES = {".", "..", "..."};
    private static final DateTimeFormatter LIVE_DATE_FORMAT = DateTimeFormatter.ofPattern("dd/MM/yyyy");
    private static final int LIVE_DEBOUNCE_MS = 320;

    private final TransaksiController controller;
    private final TransaksiTableModel tableModel;

    private JLabel lblTitle;
    private JTextField txtNoNota;
    private JComboBox<String> cmbMetode;
    private JTextField txtDariTanggal;
    private JTextField txtSampaiTanggal;
    private JButton btnTerapkan;
    private JButton btnReset;

    private JTable tblTransaksi;
    private JProgressBar loadingProgressBar;
    private JLabel lblStatusAndTotal;
    private JButton btnPrev;
    private JLabel lblPageInfo;
    private JButton btnNext;
    private Consumer<Boolean> serverStatusListener;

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
        setLayout(new MigLayout("wrap 1, insets 20 24 20 24, gapy 16, fill", "[grow, fill]", "[]12[grow, fill]"));

        initTimers();
        initHeader();
        initMainCard();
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
        JPanel header = new JPanel(new MigLayout("wrap 1, insets 0, gap 2"));
        header.setOpaque(false);

        lblTitle = new JLabel("Riwayat Transaksi");
        lblTitle.setFont(ThemeConfig.FONT_TITLE);
        lblTitle.setForeground(ThemeConfig.TEXT_PRIMARY);

        JLabel lblSubtitle = new JLabel("Cari nota secara real-time, pantau customer, dan cetak ulang struk pembelian.");
        lblSubtitle.setFont(ThemeConfig.FONT_SUBTITLE);
        lblSubtitle.setForeground(ThemeConfig.TEXT_SECONDARY);

        header.add(lblTitle);
        header.add(lblSubtitle);
        add(header);
    }

    private void initMainCard() {
        RoundedPanel card = new RoundedPanel(14, ThemeConfig.SURFACE, ThemeConfig.BORDER_SOFT, 1.0f);
        card.setLayout(new MigLayout("wrap 1, insets 18, gapy 14, fill", "[grow, fill]", "[]10[grow, fill]10[]"));

        // Baris Filter Live Search
        JPanel filterBar = new JPanel(new MigLayout("wrap 6, insets 0, gap 10, fillx", "[grow, fill][130!][135!][135!][100!][90!]"));
        filterBar.setOpaque(false);

        txtNoNota = new JTextField();
        txtNoNota.setPreferredSize(new Dimension(160, 38));
        txtNoNota.putClientProperty(FlatClientProperties.PLACEHOLDER_TEXT, "TRX-...");
        setFieldBorderColor(txtNoNota, ThemeConfig.BORDER_SOFT, 1.0f);
        txtNoNota.getDocument().addDocumentListener(new DocumentListener() {
            @Override
            public void insertUpdate(DocumentEvent e) {
                onNoNotaChanged();
            }

            @Override
            public void removeUpdate(DocumentEvent e) {
                onNoNotaChanged();
            }

            @Override
            public void changedUpdate(DocumentEvent e) {
                onNoNotaChanged();
            }
        });

        cmbMetode = new JComboBox<>(new String[]{"Semua", "Tunai", "QRIS"});
        cmbMetode.setPreferredSize(new Dimension(130, 38));
        cmbMetode.addActionListener(e -> {
            if (suppressLiveFilterEvents) {
                return;
            }
            if (liveFilterTimer != null && liveFilterTimer.isRunning()) {
                liveFilterTimer.stop();
            }
            triggerLiveFilterReload();
        });

        txtDariTanggal = new JTextField();
        txtDariTanggal.setPreferredSize(new Dimension(135, 38));
        txtDariTanggal.putClientProperty(FlatClientProperties.PLACEHOLDER_TEXT, "dd/MM/yyyy");
        setFieldBorderColor(txtDariTanggal, ThemeConfig.BORDER_SOFT, 1.0f);

        txtSampaiTanggal = new JTextField();
        txtSampaiTanggal.setPreferredSize(new Dimension(135, 38));
        txtSampaiTanggal.putClientProperty(FlatClientProperties.PLACEHOLDER_TEXT, "dd/MM/yyyy");
        setFieldBorderColor(txtSampaiTanggal, ThemeConfig.BORDER_SOFT, 1.0f);

        DocumentListener dateDocListener = new DocumentListener() {
            @Override
            public void insertUpdate(DocumentEvent e) {
                onDateFieldsChanged();
            }

            @Override
            public void removeUpdate(DocumentEvent e) {
                onDateFieldsChanged();
            }

            @Override
            public void changedUpdate(DocumentEvent e) {
                onDateFieldsChanged();
            }
        };
        txtDariTanggal.getDocument().addDocumentListener(dateDocListener);
        txtSampaiTanggal.getDocument().addDocumentListener(dateDocListener);

        btnTerapkan = ThemeConfig.createTerracottaButton("Terapkan", 10);
        btnTerapkan.setPreferredSize(new Dimension(100, 38));
        btnTerapkan.addActionListener(e -> applyFilters());

        btnReset = ThemeConfig.createOutlineButton("Reset", 10);
        btnReset.setPreferredSize(new Dimension(90, 38));
        btnReset.addActionListener(e -> resetFilters());

        filterBar.add(createFieldBox("Nomor nota", txtNoNota));
        filterBar.add(createFieldBox("Metode", cmbMetode));
        filterBar.add(createFieldBox("Dari tanggal", txtDariTanggal));
        filterBar.add(createFieldBox("Sampai tanggal", txtSampaiTanggal));
        filterBar.add(wrapBottomAligned(btnTerapkan));
        filterBar.add(wrapBottomAligned(btnReset));
        card.add(filterBar, "growx");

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
        card.add(tableScroll, "grow");

        // Footer Status Loading/Ready + Pagination
        JPanel footer = new JPanel(new BorderLayout(16, 0));
        footer.setOpaque(false);

        JPanel statusPanel = new JPanel(new MigLayout("insets 0, gapx 10, hidemode 3, aligny center", "[][]", "[34!, center]"));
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

        JPanel pagination = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        pagination.setOpaque(false);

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

        pagination.add(btnPrev);
        pagination.add(lblPageInfo);
        pagination.add(btnNext);

        footer.add(statusPanel, BorderLayout.WEST);
        footer.add(pagination, BorderLayout.EAST);
        card.add(footer, "growx");

        add(card, "grow");
    }

    private JPanel createFieldBox(String label, Component field) {
        JPanel box = new JPanel(new MigLayout("wrap 1, insets 0, gap 4, fillx", "[grow, fill]"));
        box.setOpaque(false);
        JLabel lbl = new JLabel(label);
        lbl.setFont(ThemeConfig.FONT_META_BOLD);
        lbl.setForeground(ThemeConfig.TEXT_SECONDARY);
        box.add(lbl);
        box.add(field);
        return box;
    }

    private JPanel wrapBottomAligned(JButton button) {
        JPanel box = new JPanel(new MigLayout("wrap 1, insets 0, gap 4, fillx", "[grow, fill]"));
        box.setOpaque(false);
        JLabel spacer = new JLabel(" ");
        spacer.setFont(ThemeConfig.FONT_META_BOLD);
        box.add(spacer);
        box.add(button);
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
                } else if ("Diproses".equalsIgnoreCase(status)) {
                    lbl.setForeground(ThemeConfig.SECONDARY_TERRA);
                } else if ("Dibatalkan".equalsIgnoreCase(status)) {
                    lbl.setForeground(ThemeConfig.DANGER);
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
        tblTransaksi.getColumnModel().getColumn(1).setPreferredWidth(140);
        tblTransaksi.getColumnModel().getColumn(2).setPreferredWidth(135);
        tblTransaksi.getColumnModel().getColumn(3).setPreferredWidth(145);
        tblTransaksi.getColumnModel().getColumn(4).setPreferredWidth(75);
        tblTransaksi.getColumnModel().getColumn(5).setPreferredWidth(105);
        tblTransaksi.getColumnModel().getColumn(6).setPreferredWidth(105);
    }

    public void applyResponsiveBreakpoint(int windowWidth) {
        if (windowWidth < 850) {
            lblTitle.setFont(ThemeConfig.FONT_TITLE_COMPACT);
            setBorder(new EmptyBorder(14, 16, 14, 16));
        } else {
            lblTitle.setFont(ThemeConfig.FONT_TITLE);
            setBorder(new EmptyBorder(20, 24, 20, 24));
        }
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

    private void onNoNotaChanged() {
        if (suppressLiveFilterEvents) {
            return;
        }
        if (liveFilterTimer != null) {
            liveFilterTimer.restart();
        }
    }

    private void onDateFieldsChanged() {
        if (suppressLiveFilterEvents) {
            return;
        }
        String rawDari = txtDariTanggal.getText() != null ? txtDariTanggal.getText().trim() : "";
        String rawSampai = txtSampaiTanggal.getText() != null ? txtSampaiTanggal.getText().trim() : "";

        LocalDate parsedDari = null;
        LocalDate parsedSampai = null;
        boolean dariValid = true;
        boolean sampaiValid = true;
        boolean incomplete = false;

        if (!rawDari.isEmpty()) {
            if (rawDari.length() < 10) {
                incomplete = true;
                setFieldBorderColor(txtDariTanggal, ThemeConfig.BORDER_SOFT, 1.0f);
            } else if (rawDari.length() > 10) {
                dariValid = false;
                setFieldBorderColor(txtDariTanggal, ThemeConfig.DANGER, 1.4f);
            } else {
                parsedDari = parseCompleteDate(rawDari);
                if (parsedDari == null) {
                    dariValid = false;
                    setFieldBorderColor(txtDariTanggal, ThemeConfig.DANGER, 1.4f);
                } else {
                    setFieldBorderColor(txtDariTanggal, ThemeConfig.BORDER_SOFT, 1.0f);
                }
            }
        } else {
            setFieldBorderColor(txtDariTanggal, ThemeConfig.BORDER_SOFT, 1.0f);
        }

        if (!rawSampai.isEmpty()) {
            if (rawSampai.length() < 10) {
                incomplete = true;
                setFieldBorderColor(txtSampaiTanggal, ThemeConfig.BORDER_SOFT, 1.0f);
            } else if (rawSampai.length() > 10) {
                sampaiValid = false;
                setFieldBorderColor(txtSampaiTanggal, ThemeConfig.DANGER, 1.4f);
            } else {
                parsedSampai = parseCompleteDate(rawSampai);
                if (parsedSampai == null) {
                    sampaiValid = false;
                    setFieldBorderColor(txtSampaiTanggal, ThemeConfig.DANGER, 1.4f);
                } else {
                    setFieldBorderColor(txtSampaiTanggal, ThemeConfig.BORDER_SOFT, 1.0f);
                }
            }
        } else {
            setFieldBorderColor(txtSampaiTanggal, ThemeConfig.BORDER_SOFT, 1.0f);
        }

        if (dariValid && sampaiValid && parsedDari != null && parsedSampai != null && parsedDari.isAfter(parsedSampai)) {
            setFieldBorderColor(txtDariTanggal, ThemeConfig.DANGER, 1.4f);
            setFieldBorderColor(txtSampaiTanggal, ThemeConfig.DANGER, 1.4f);
            if (liveFilterTimer != null && liveFilterTimer.isRunning()) {
                liveFilterTimer.stop();
            }
            return;
        }

        if (!dariValid || !sampaiValid || incomplete) {
            if (liveFilterTimer != null && liveFilterTimer.isRunning()) {
                liveFilterTimer.stop();
            }
            return;
        }

        if (liveFilterTimer != null) {
            liveFilterTimer.restart();
        }
    }

    private void triggerLiveFilterReload() {
        String rawDari = txtDariTanggal.getText() != null ? txtDariTanggal.getText().trim() : "";
        String rawSampai = txtSampaiTanggal.getText() != null ? txtSampaiTanggal.getText().trim() : "";

        LocalDate dari = null;
        if (!rawDari.isEmpty()) {
            if (rawDari.length() != 10) {
                return;
            }
            dari = parseCompleteDate(rawDari);
            if (dari == null) {
                return;
            }
        }

        LocalDate sampai = null;
        if (!rawSampai.isEmpty()) {
            if (rawSampai.length() != 10) {
                return;
            }
            sampai = parseCompleteDate(rawSampai);
            if (sampai == null) {
                return;
            }
        }

        if (dari != null && sampai != null && dari.isAfter(sampai)) {
            return;
        }

        controller.applyFilter(
                txtNoNota.getText(),
                (String) cmbMetode.getSelectedItem(),
                rawDari,
                rawSampai);
        reloadData("Sedang memuat data transaksi...");
    }

    private LocalDate parseCompleteDate(String raw) {
        if (raw == null || !raw.matches("^\\d{2}/\\d{2}/\\d{4}$")) {
            return null;
        }
        try {
            LocalDate parsed = LocalDate.parse(raw, LIVE_DATE_FORMAT);
            return parsed.format(LIVE_DATE_FORMAT).equals(raw) ? parsed : null;
        } catch (DateTimeParseException ex) {
            return null;
        }
    }

    private void setFieldBorderColor(JTextField field, Color color, float thickness) {
        field.setBorder(new FlatLineBorder(new Insets(6, 10, 6, 10), color, thickness, 10));
    }

    private void setLoadingState(boolean loading, String customMessage) {
        if (loading) {
            isLoading = true;
            baseLoadingMessage = (customMessage != null && !customMessage.isBlank())
                    ? customMessage.replaceAll("\\.+$", "").trim()
                    : "Sedang memuat data transaksi";
            animTick = 1;

            // Sembunyikan total transaksi lama saat proses loading berjalan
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
                    || txtDariTanggal.isFocusOwner()
                    || txtSampaiTanggal.isFocusOwner();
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
        try {
            controller.applyFilter(
                    txtNoNota.getText(),
                    (String) cmbMetode.getSelectedItem(),
                    txtDariTanggal.getText(),
                    txtSampaiTanggal.getText());
            setFieldBorderColor(txtDariTanggal, ThemeConfig.BORDER_SOFT, 1.0f);
            setFieldBorderColor(txtSampaiTanggal, ThemeConfig.BORDER_SOFT, 1.0f);
            reloadData("Sedang memuat data transaksi...");
        } catch (IllegalArgumentException ex) {
            if (ex.getMessage() != null && ex.getMessage().contains("Dari tanggal")) {
                setFieldBorderColor(txtDariTanggal, ThemeConfig.DANGER, 1.4f);
            }
            if (ex.getMessage() != null && ex.getMessage().contains("Sampai tanggal")) {
                setFieldBorderColor(txtSampaiTanggal, ThemeConfig.DANGER, 1.4f);
            }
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
            txtDariTanggal.setText("");
            txtSampaiTanggal.setText("");
            setFieldBorderColor(txtDariTanggal, ThemeConfig.BORDER_SOFT, 1.0f);
            setFieldBorderColor(txtSampaiTanggal, ThemeConfig.BORDER_SOFT, 1.0f);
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

    public JTable getTblTransaksi() {
        return tblTransaksi;
    }
}
