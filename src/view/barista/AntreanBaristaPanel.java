package view.barista;

import common.config.AppConfig;
import common.session.UserSession;
import common.theme.RoundedPanel;
import common.theme.ThemeConfig;
import controller.barista.BaristaController;
import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Rectangle;
import java.awt.Window;
import java.awt.event.ComponentAdapter;
import java.awt.event.ComponentEvent;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.ScrollPaneConstants;
import javax.swing.Scrollable;
import javax.swing.SwingUtilities;
import javax.swing.Timer;
import javax.swing.border.EmptyBorder;
import model.auth.Role;
import model.barista.AntreanOrder;
import model.barista.AntreanResponse;
import model.kasir.DetailTransaksi;
import model.kasir.Transaksi;
import net.miginfocom.swing.MigLayout;

/**
 * Panel Antrean Barista (Modul Barista).
 * Menampilkan ringkasan status antrean hari ini, board 3 kolom FIFO (Menunggu, Diproses, Siap Diambil),
 * tab Selesai Hari Ini, tombol transisi status cepat, dan notifikasi pesanan baru secara realtime via WebSocket.
 */
public class AntreanBaristaPanel extends JPanel {

    private static final String VIEW_ACTIVE = "ACTIVE";
    private static final String VIEW_COMPLETED = "COMPLETED";

    private final BaristaController controller;
    private Consumer<Boolean> serverStatusListener;

    private JLabel lblTitle;
    private JLabel lblSub;
    private JLabel lblKpiMenunggu;
    private JLabel lblKpiDiproses;
    private JLabel lblKpiSiap;
    private JLabel lblKpiSelesai;

    private ThemeConfig.RoundedButton btnTabAktif;
    private ThemeConfig.RoundedButton btnTabSelesai;
    private String activeView = VIEW_ACTIVE;

    private RoundedPanel toastBanner;
    private JLabel lblToastTitle;
    private JLabel lblToastDetail;
    private Timer toastTimer;

    private CardLayout viewCardLayout;
    private JPanel viewCardPanel;

    private JLabel lblWaitingCount;
    private JLabel lblBrewingCount;
    private JLabel lblReadyCount;
    private ScrollableColumnPanel waitingListPanel;
    private ScrollableColumnPanel brewingListPanel;
    private ScrollableColumnPanel readyListPanel;
    private ScrollableColumnPanel completedListPanel;

    private final Map<String, AntreanOrder> activeOrdersMap = new LinkedHashMap<>();
    private final Map<String, AntreanOrder> completedOrdersMap = new LinkedHashMap<>();

    public AntreanBaristaPanel() {
        this(new BaristaController());
    }

    public AntreanBaristaPanel(BaristaController controller) {
        this.controller = controller != null ? controller : new BaristaController();
        setBackground(ThemeConfig.BG_CANVAS);
        setLayout(new MigLayout("wrap 1, insets 20 24 20 24, gapy 12, hidemode 3, fill", "[grow, fill]", "[]8[]8[]12[grow, fill]"));

        initToastTimer();
        initHeader();
        initToastBanner();
        initKpiRow();
        initBodyViews();

        if (AppConfig.USE_MOCK_DATA || (UserSession.isLoggedIn() && UserSession.getCurrentUser().getRole() == Role.BARISTA)) {
            reloadData();
        }
    }

    public void setServerStatusListener(Consumer<Boolean> listener) {
        this.serverStatusListener = listener;
    }

    private void initToastTimer() {
        toastTimer = new Timer(4500, e -> {
            if (toastBanner != null) {
                toastBanner.setVisible(false);
                revalidate();
                repaint();
            }
        });
        toastTimer.setRepeats(false);
    }

    @Override
    public void removeNotify() {
        if (toastTimer != null && toastTimer.isRunning()) {
            toastTimer.stop();
        }
        super.removeNotify();
    }

    private void initHeader() {
        JPanel header = new JPanel(new BorderLayout(16, 8));
        header.setOpaque(false);

        JPanel left = new JPanel(new MigLayout("wrap 1, insets 0, gap 2"));
        left.setOpaque(false);

        lblTitle = new JLabel("Antrean Barista");
        lblTitle.setFont(ThemeConfig.FONT_TITLE);
        lblTitle.setForeground(ThemeConfig.TEXT_PRIMARY);

        lblSub = new JLabel("Antrean pesanan hari ini (FIFO) dengan pembaruan status real-time ke Kasir & Manager.");
        lblSub.setFont(ThemeConfig.FONT_SUBTITLE);
        lblSub.setForeground(ThemeConfig.TEXT_SECONDARY);

        left.add(lblTitle);
        left.add(lblSub);

        JPanel controls = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 2));
        controls.setOpaque(false);

        btnTabAktif = new ThemeConfig.RoundedButton(
                "Antrean Aktif",
                ThemeConfig.SECONDARY_TERRA,
                ThemeConfig.SECONDARY_TERRA_DARK,
                Color.WHITE,
                null,
                999);
        btnTabAktif.setBorder(new EmptyBorder(7, 16, 7, 16));
        btnTabAktif.addActionListener(e -> switchView(VIEW_ACTIVE));

        btnTabSelesai = new ThemeConfig.RoundedButton(
                "Selesai Hari Ini",
                ThemeConfig.SURFACE,
                ThemeConfig.PRIMARY_SAND_HOVER,
                ThemeConfig.TEXT_PRIMARY,
                ThemeConfig.BORDER_SOFT,
                999);
        btnTabSelesai.setBorder(new EmptyBorder(7, 16, 7, 16));
        btnTabSelesai.addActionListener(e -> switchView(VIEW_COMPLETED));

        controls.add(btnTabAktif);
        controls.add(btnTabSelesai);

        header.add(left, BorderLayout.WEST);
        header.add(controls, BorderLayout.EAST);
        add(header, "growx");
    }

    private void initToastBanner() {
        toastBanner = new RoundedPanel(10, ThemeConfig.ACCENT_COBALT_SOFT, ThemeConfig.ACCENT_COBALT, 1.2f);
        toastBanner.setLayout(new BorderLayout(12, 2));
        toastBanner.setBorder(new EmptyBorder(10, 14, 10, 14));
        toastBanner.setVisible(false);

        lblToastTitle = new JLabel("Pesanan Baru Masuk!");
        lblToastTitle.setFont(ThemeConfig.FONT_BODY_BOLD);
        lblToastTitle.setForeground(ThemeConfig.ACCENT_COBALT);

        lblToastDetail = new JLabel("Tiket baru telah ditambahkan ke antrean.");
        lblToastDetail.setFont(ThemeConfig.FONT_META);
        lblToastDetail.setForeground(ThemeConfig.TEXT_PRIMARY);

        JPanel textWrap = new JPanel(new MigLayout("wrap 1, insets 0, gap 2"));
        textWrap.setOpaque(false);
        textWrap.add(lblToastTitle);
        textWrap.add(lblToastDetail);

        JButton btnDismiss = ThemeConfig.createOutlineButton("Tutup", 8);
        btnDismiss.setBorder(new EmptyBorder(4, 10, 4, 10));
        btnDismiss.addActionListener(e -> {
            toastBanner.setVisible(false);
            revalidate();
        });

        toastBanner.add(textWrap, BorderLayout.CENTER);
        toastBanner.add(btnDismiss, BorderLayout.EAST);
        add(toastBanner, "growx");
    }

    private void initKpiRow() {
        JPanel kpiGrid = new JPanel(new MigLayout("insets 0, gap 12, fillx", "[grow, fill][grow, fill][grow, fill][grow, fill]"));
        kpiGrid.setOpaque(false);

        lblKpiMenunggu = new JLabel("0");
        lblKpiDiproses = new JLabel("0");
        lblKpiSiap = new JLabel("0");
        lblKpiSelesai = new JLabel("0");

        kpiGrid.add(createKpiCard("Menunggu", lblKpiMenunggu, "Antrean baru masuk", ThemeConfig.WARNING));
        kpiGrid.add(createKpiCard("Diproses", lblKpiDiproses, "Sedang diracik barista", ThemeConfig.ACCENT_COBALT));
        kpiGrid.add(createKpiCard("Siap Diambil", lblKpiSiap, "Siap diserahkan kasir", ThemeConfig.SUCCESS));
        kpiGrid.add(createKpiCard("Selesai Hari Ini", lblKpiSelesai, "Pesanan tuntas hari ini", ThemeConfig.SECONDARY_TERRA));

        add(kpiGrid, "growx");
    }

    private JPanel createKpiCard(String title, JLabel valueLabel, String note, Color accent) {
        RoundedPanel card = new RoundedPanel(12, ThemeConfig.SURFACE, ThemeConfig.BORDER_SOFT, 1.0f);
        card.setLayout(new MigLayout("wrap 1, insets 12 16 12 16, gap 2"));

        JLabel lblCardTitle = new JLabel(title);
        lblCardTitle.setFont(ThemeConfig.FONT_META_BOLD);
        lblCardTitle.setForeground(ThemeConfig.TEXT_SECONDARY);

        valueLabel.setFont(ThemeConfig.fontBold(20));
        valueLabel.setForeground(accent);

        JLabel lblNote = new JLabel(note);
        lblNote.setFont(ThemeConfig.FONT_META);
        lblNote.setForeground(ThemeConfig.TEXT_SECONDARY);

        card.add(lblCardTitle);
        card.add(valueLabel);
        card.add(lblNote);
        return card;
    }

    private void initBodyViews() {
        viewCardLayout = new CardLayout();
        viewCardPanel = new JPanel(viewCardLayout);
        viewCardPanel.setOpaque(false);

        // 1. View Antrean Aktif (3 Kolom FIFO)
        JPanel cols = new JPanel(new MigLayout(
                "fill, insets 0, gap 12",
                "[0:0, grow, fill, sg col][0:0, grow, fill, sg col][0:0, grow, fill, sg col]",
                "[grow, fill]"));
        cols.setOpaque(false);

        waitingListPanel = new ScrollableColumnPanel();
        brewingListPanel = new ScrollableColumnPanel();
        readyListPanel = new ScrollableColumnPanel();

        lblWaitingCount = new JLabel("0");
        lblBrewingCount = new JLabel("0");
        lblReadyCount = new JLabel("0");

        cols.add(createQueueColumn("Menunggu", ThemeConfig.WARNING, ThemeConfig.WARNING_SOFT, lblWaitingCount, waitingListPanel), "grow");
        cols.add(createQueueColumn("Diproses", ThemeConfig.ACCENT_COBALT, ThemeConfig.ACCENT_COBALT_SOFT, lblBrewingCount, brewingListPanel), "grow");
        cols.add(createQueueColumn("Siap Diambil", ThemeConfig.SUCCESS, ThemeConfig.SUCCESS_SOFT, lblReadyCount, readyListPanel), "grow");

        // 2. View Selesai Hari Ini
        RoundedPanel completedCard = new RoundedPanel(14, ThemeConfig.SURFACE, ThemeConfig.BORDER_SOFT, 1.0f);
        completedCard.setLayout(new MigLayout("wrap 1, insets 16, gapy 10, fill", "[0:0, grow, fill]", "[]8[grow, fill]"));

        JLabel lblCompletedHead = new JLabel("Daftar Pesanan Selesai Hari Ini");
        lblCompletedHead.setFont(ThemeConfig.FONT_SECTION);
        lblCompletedHead.setForeground(ThemeConfig.TEXT_PRIMARY);
        completedCard.add(lblCompletedHead, "growx");

        completedListPanel = new ScrollableColumnPanel();
        completedListPanel.setBackground(ThemeConfig.BG_CANVAS);
        completedListPanel.setOpaque(true);

        RoundedPanel completedBody = new RoundedPanel(10, ThemeConfig.BG_CANVAS, ThemeConfig.BORDER_SOFT, 1f);
        completedBody.setLayout(new BorderLayout());
        JScrollPane completedScroll = new JScrollPane(completedListPanel);
        completedScroll.setBorder(null);
        completedScroll.setHorizontalScrollBarPolicy(ScrollPaneConstants.HORIZONTAL_SCROLLBAR_NEVER);
        completedScroll.getViewport().setBackground(ThemeConfig.BG_CANVAS);
        completedScroll.getVerticalScrollBar().setUnitIncrement(14);
        completedScroll.getViewport().addComponentListener(new ComponentAdapter() {
            @Override
            public void componentResized(ComponentEvent e) {
                completedListPanel.revalidate();
            }
        });
        completedBody.add(completedScroll, BorderLayout.CENTER);
        completedCard.add(completedBody, "grow");

        viewCardPanel.add(cols, VIEW_ACTIVE);
        viewCardPanel.add(completedCard, VIEW_COMPLETED);
        add(viewCardPanel, "grow");

        renderAllViews();
    }

    private JPanel createQueueColumn(
            String title,
            Color accent,
            Color badgeBg,
            JLabel countLabel,
            ScrollableColumnPanel listContainer) {
        RoundedPanel col = new RoundedPanel(14, ThemeConfig.SURFACE, ThemeConfig.BORDER_SOFT, 1.0f);
        col.setLayout(new MigLayout("wrap 1, insets 14, gapy 10, fill", "[0:0, grow, fill]", "[]6[grow, fill]"));

        JPanel head = new JPanel(new BorderLayout(8, 0));
        head.setOpaque(false);

        JPanel titleWrap = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        titleWrap.setOpaque(false);
        RoundedPanel dot = new RoundedPanel(999, accent, null, 0f);
        dot.setPreferredSize(new Dimension(10, 10));
        JLabel lblCol = new JLabel(title);
        lblCol.setFont(ThemeConfig.FONT_SECTION);
        lblCol.setForeground(ThemeConfig.TEXT_PRIMARY);
        titleWrap.add(dot);
        titleWrap.add(lblCol);

        RoundedPanel countPill = new RoundedPanel(999, badgeBg, null, 0f);
        countPill.setLayout(new BorderLayout());
        countPill.setBorder(new EmptyBorder(3, 10, 3, 10));
        countLabel.setFont(ThemeConfig.FONT_META_BOLD);
        countLabel.setForeground(accent);
        countPill.add(countLabel, BorderLayout.CENTER);

        head.add(titleWrap, BorderLayout.WEST);
        head.add(countPill, BorderLayout.EAST);

        listContainer.setBackground(ThemeConfig.BG_CANVAS);
        listContainer.setOpaque(true);

        RoundedPanel body = new RoundedPanel(10, ThemeConfig.BG_CANVAS, ThemeConfig.BORDER_SOFT, 1f);
        body.setLayout(new BorderLayout());
        JScrollPane scroll = new JScrollPane(listContainer);
        scroll.setBorder(null);
        scroll.setHorizontalScrollBarPolicy(ScrollPaneConstants.HORIZONTAL_SCROLLBAR_NEVER);
        scroll.getViewport().setBackground(ThemeConfig.BG_CANVAS);
        scroll.getVerticalScrollBar().setUnitIncrement(14);
        scroll.getViewport().addComponentListener(new ComponentAdapter() {
            @Override
            public void componentResized(ComponentEvent e) {
                listContainer.revalidate();
            }
        });
        body.add(scroll, BorderLayout.CENTER);

        col.add(head, "growx");
        col.add(body, "grow");
        return col;
    }

    private void switchView(String viewKey) {
        this.activeView = viewKey;
        viewCardLayout.show(viewCardPanel, viewKey);
        if (VIEW_ACTIVE.equals(viewKey)) {
            btnTabAktif.setColors(ThemeConfig.SECONDARY_TERRA, ThemeConfig.SECONDARY_TERRA_DARK, Color.WHITE, null);
            btnTabSelesai.setColors(ThemeConfig.SURFACE, ThemeConfig.PRIMARY_SAND_HOVER, ThemeConfig.TEXT_PRIMARY, ThemeConfig.BORDER_SOFT);
        } else {
            btnTabSelesai.setColors(ThemeConfig.SECONDARY_TERRA, ThemeConfig.SECONDARY_TERRA_DARK, Color.WHITE, null);
            btnTabAktif.setColors(ThemeConfig.SURFACE, ThemeConfig.PRIMARY_SAND_HOVER, ThemeConfig.TEXT_PRIMARY, ThemeConfig.BORDER_SOFT);
        }
        renderAllViews();
    }

    public void reloadData() {
        controller.loadAntrean(
                resp -> {
                    if (serverStatusListener != null) {
                        serverStatusListener.accept(Boolean.TRUE);
                    }
                    applyServerResponse(resp);
                },
                err -> {
                    if (serverStatusListener != null) {
                        serverStatusListener.accept(Boolean.FALSE);
                    }
                    Window owner = SwingUtilities.getWindowAncestor(this);
                    if (owner != null && owner.isShowing()) {
                        JOptionPane.showMessageDialog(owner, err, "Gagal Memuat Antrean Barista", JOptionPane.WARNING_MESSAGE);
                    }
                });
    }

    public void reloadDataSilently() {
        controller.loadAntrean(
                resp -> {
                    if (serverStatusListener != null) {
                        serverStatusListener.accept(Boolean.TRUE);
                    }
                    applyServerResponse(resp);
                },
                err -> System.err.println("Silent barista queue sync failed: " + err));
    }

    private void applyServerResponse(AntreanResponse resp) {
        activeOrdersMap.clear();
        completedOrdersMap.clear();

        if (resp != null) {
            for (AntreanOrder order : resp.getActiveOrders()) {
                String key = order.getKodeOrNota();
                if (!key.isBlank()) {
                    activeOrdersMap.put(key, order);
                }
            }
            for (AntreanOrder order : resp.getCompletedOrders()) {
                String key = order.getKodeOrNota();
                if (!key.isBlank()) {
                    completedOrdersMap.put(key, order);
                }
            }
        }
        renderAllViews();
    }

    /**
     * Menerima event broadcast WebSocket dari server (TRANSAKSI_BARU, ORDER_CREATED,
     * TRANSAKSI_DIPERBARUI, ORDER_STATUS_UPDATED, TRANSAKSI_DIHAPUS).
     */
    public void onRealtimeEvent(String eventName, Transaksi trx, String timestamp) {
        if (trx == null || trx.getNoNota() == null || trx.getNoNota().isBlank()) {
            reloadDataSilently();
            return;
        }
        String ev = eventName != null ? eventName : "";
        String nota = trx.getNoNota().trim();

        if ("TRANSAKSI_DIHAPUS".equalsIgnoreCase(ev) || "Dibatalkan".equalsIgnoreCase(trx.getStatus())) {
            activeOrdersMap.remove(nota);
            completedOrdersMap.remove(nota);
            renderAllViews();
            return;
        }

        if ("TRANSAKSI_BARU".equalsIgnoreCase(ev) || "ORDER_CREATED".equalsIgnoreCase(ev)) {
            if (!AppConfig.USE_MOCK_DATA && (trx.getDetailItems() == null || trx.getDetailItems().isEmpty())) {
                showNewOrderToast(nota, trx.getNamaPelanggan());
                reloadDataSilently();
                return;
            }
            AntreanOrder incoming = AntreanOrder.fromTransaksi(trx);
            if (incoming != null) {
                if ("Selesai".equalsIgnoreCase(incoming.getEffectiveStatus())) {
                    activeOrdersMap.remove(nota);
                    completedOrdersMap.put(nota, incoming);
                } else {
                    completedOrdersMap.remove(nota);
                    activeOrdersMap.put(nota, incoming);
                    showNewOrderToast(nota, incoming.getNamaPelanggan());
                }
                renderAllViews();
            }
            if (!AppConfig.USE_MOCK_DATA) {
                reloadDataSilently();
            }
            return;
        }

        if ("TRANSAKSI_DIPERBARUI".equalsIgnoreCase(ev) || "ORDER_STATUS_UPDATED".equalsIgnoreCase(ev)) {
            AntreanOrder existing = activeOrdersMap.get(nota);
            if (existing == null) {
                existing = completedOrdersMap.get(nota);
            }
            String nextStatus = trx.getStatus() != null && !trx.getStatus().isBlank() ? trx.getStatus() : "Menunggu";
            if (existing != null) {
                existing.setEffectiveStatus(nextStatus);
                if (trx.getDetailItems() != null && !trx.getDetailItems().isEmpty()) {
                    existing.setDetailItems(trx.getDetailItems());
                }
                if ("Selesai".equalsIgnoreCase(nextStatus)) {
                    activeOrdersMap.remove(nota);
                    putCompletedAtFront(nota, existing);
                } else {
                    completedOrdersMap.remove(nota);
                    activeOrdersMap.put(nota, existing);
                }
                renderAllViews();
            } else {
                reloadDataSilently();
            }
        }
    }

    private void putCompletedAtFront(String nota, AntreanOrder order) {
        Map<String, AntreanOrder> reordered = new LinkedHashMap<>();
        reordered.put(nota, order);
        for (Map.Entry<String, AntreanOrder> entry : completedOrdersMap.entrySet()) {
            if (!entry.getKey().equals(nota)) {
                reordered.put(entry.getKey(), entry.getValue());
            }
        }
        completedOrdersMap.clear();
        completedOrdersMap.putAll(reordered);
    }

    private void showNewOrderToast(String nota, String customer) {
        String custName = (customer != null && !customer.isBlank()) ? customer : "Pelanggan Umum";
        lblToastTitle.setText("Pesanan Baru Masuk: " + nota);
        lblToastDetail.setText("Customer: " + custName + " • Silakan cek antrean dan mulai racik.");
        toastBanner.setVisible(true);
        if (toastTimer != null) {
            toastTimer.restart();
        }
        revalidate();
        repaint();
    }

    private void renderAllViews() {
        List<AntreanOrder> waiting = new ArrayList<>();
        List<AntreanOrder> brewing = new ArrayList<>();
        List<AntreanOrder> ready = new ArrayList<>();

        // FIFO: iterasi sesuai urutan masuk (terlama di atas)
        for (AntreanOrder order : activeOrdersMap.values()) {
            String st = order.getEffectiveStatus();
            if ("Menunggu".equalsIgnoreCase(st)) {
                waiting.add(order);
            } else if ("Siap Diambil".equalsIgnoreCase(st)) {
                ready.add(order);
            } else if (!"Selesai".equalsIgnoreCase(st) && !"Dibatalkan".equalsIgnoreCase(st)) {
                brewing.add(order);
            }
        }

        List<AntreanOrder> completed = new ArrayList<>(completedOrdersMap.values());

        lblKpiMenunggu.setText(String.valueOf(waiting.size()));
        lblKpiDiproses.setText(String.valueOf(brewing.size()));
        lblKpiSiap.setText(String.valueOf(ready.size()));
        lblKpiSelesai.setText(String.valueOf(completed.size()));

        lblWaitingCount.setText(String.valueOf(waiting.size()));
        lblBrewingCount.setText(String.valueOf(brewing.size()));
        lblReadyCount.setText(String.valueOf(ready.size()));

        btnTabAktif.setText("Antrean Aktif (" + (waiting.size() + brewing.size() + ready.size()) + ")");
        btnTabSelesai.setText("Selesai Hari Ini (" + completed.size() + ")");

        populateColumn(waitingListPanel, waiting, "Belum ada pesanan menunggu", ThemeConfig.WARNING, false);
        populateColumn(brewingListPanel, brewing, "Tidak ada pesanan yang sedang diracik", ThemeConfig.ACCENT_COBALT, false);
        populateColumn(readyListPanel, ready, "Belum ada pesanan siap diambil", ThemeConfig.SUCCESS, false);
        populateColumn(completedListPanel, completed, "Belum ada pesanan yang selesai hari ini", ThemeConfig.SECONDARY_TERRA, true);
    }

    private void populateColumn(
            JPanel panel,
            List<AntreanOrder> orders,
            String emptyHint,
            Color accent,
            boolean completedView) {
        panel.removeAll();
        if (orders.isEmpty()) {
            JPanel emptyWrap = new JPanel(new MigLayout("wrap 1, insets 24, align center center", "[center]"));
            emptyWrap.setOpaque(false);
            JLabel lblHint = new JLabel(emptyHint);
            lblHint.setFont(ThemeConfig.FONT_META);
            lblHint.setForeground(ThemeConfig.TEXT_SECONDARY);
            emptyWrap.add(lblHint);
            panel.add(emptyWrap, "growx");
        } else {
            for (AntreanOrder order : orders) {
                panel.add(createOrderCard(order, accent, completedView), "growx, pushx, wmin 0");
            }
        }
        panel.revalidate();
        panel.repaint();
    }

    private JPanel createOrderCard(AntreanOrder order, Color accent, boolean completedView) {
        RoundedPanel card = new RoundedPanel(12, ThemeConfig.SURFACE, ThemeConfig.BORDER_SOFT, 1.0f);
        card.setLayout(new MigLayout("wrap 1, insets 12, gapy 6, fillx", "[0:0, grow, fill]"));

        // 1. Baris Header 1: Kode Transaksi (kiri, fleksibel) + Pill Badge Status (kanan, shrink 0)
        JPanel headerRow1 = new JPanel(new MigLayout("fillx, insets 0, gapx 8", "[0:0, grow, fill][shrink 0]"));
        headerRow1.setOpaque(false);

        JLabel lblNota = new JLabel(order.getKodeOrNota());
        lblNota.setFont(ThemeConfig.FONT_BODY_BOLD);
        lblNota.setForeground(ThemeConfig.SECONDARY_TERRA);
        lblNota.setToolTipText(order.getKodeOrNota());

        RoundedPanel statusBadge = createStatusBadge(order.getEffectiveStatus());

        headerRow1.add(lblNota, "pushx, growx, wmin 0");
        headerRow1.add(statusBadge, "right, shrink 0");
        card.add(headerRow1, "growx, wmin 0");

        // 2. Baris Header 2: Nama Pelanggan (kiri, bold) + Ringkasan Waktu/Item/Metode (kanan, shrink 0)
        JPanel headerRow2 = new JPanel(new MigLayout("fillx, insets 0, gapx 8", "[0:0, grow, fill][shrink 0]"));
        headerRow2.setOpaque(false);

        JLabel lblCust = new JLabel(order.getNamaPelanggan());
        lblCust.setFont(ThemeConfig.fontBold(13));
        lblCust.setForeground(ThemeConfig.TEXT_PRIMARY);
        lblCust.setToolTipText(order.getNamaPelanggan());

        String compactTime = formatCompactTime(order.getWaktuDisplay());
        JLabel lblMeta = new JLabel(compactTime + " • " + order.getTotalItem() + " item • " + order.getMetodePembayaran());
        lblMeta.setFont(ThemeConfig.FONT_META);
        lblMeta.setForeground(ThemeConfig.TEXT_SECONDARY);

        headerRow2.add(lblCust, "pushx, growx, wmin 0");
        headerRow2.add(lblMeta, "right, shrink 0");
        card.add(headerRow2, "growx, wmin 0");

        // 3. Catatan Transaksi (jika ada)
        if (order.getCatatan() != null && !order.getCatatan().isBlank()) {
            RoundedPanel noteBox = new RoundedPanel(8, ThemeConfig.PRIMARY_SAND_TINT, ThemeConfig.PRIMARY_SAND, 1f);
            noteBox.setLayout(new BorderLayout());
            noteBox.setBorder(new EmptyBorder(5, 8, 5, 8));
            JLabel lblNote = new JLabel("<html><b>Catatan Order:</b> " + escapeHtml(order.getCatatan()) + "</html>");
            lblNote.setFont(ThemeConfig.FONT_META);
            lblNote.setForeground(ThemeConfig.SECONDARY_TERRA_DARK);
            noteBox.add(lblNote, BorderLayout.CENTER);
            card.add(noteBox, "growx, wmin 0");
        }

        // 4. Daftar Item Detail (Qty, Nama, Ukuran Badge, Suhu Badge, Catatan Item)
        RoundedPanel itemsPanel = new RoundedPanel(8, ThemeConfig.BG_CANVAS, ThemeConfig.BORDER_SOFT, 1f);
        itemsPanel.setLayout(new MigLayout("wrap 1, fillx, insets 8 10 8 10, gapy 6", "[0:0, grow, fill]"));

        List<DetailTransaksi> details = order.getDetailItems();
        if (!details.isEmpty()) {
            for (DetailTransaksi d : details) {
                JPanel itemRow = new JPanel(new MigLayout("wrap 1, fillx, insets 0, gapy 2", "[0:0, grow, fill]"));
                itemRow.setOpaque(false);

                JPanel itemTop = new JPanel(new MigLayout("fillx, insets 0, gapx 6", "[0:0, grow, fill][shrink 0]"));
                itemTop.setOpaque(false);

                String itemTitle = d.getQty() + "x " + d.getNamaMenu();
                JLabel lblItemName = new JLabel(itemTitle);
                lblItemName.setFont(ThemeConfig.FONT_BODY_BOLD);
                lblItemName.setForeground(ThemeConfig.TEXT_PRIMARY);
                lblItemName.setToolTipText(itemTitle);

                JPanel badgesPanel = new JPanel(new MigLayout("insets 0, gapx 4"));
                badgesPanel.setOpaque(false);

                String ukuran = (d.getUkuran() != null && !d.getUkuran().isBlank()) ? d.getUkuran() : "Regular";
                badgesPanel.add(createVariantBadge(ukuran, ThemeConfig.PRIMARY_SAND_TINT, ThemeConfig.SECONDARY_TERRA));

                String suhu = d.getSuhu() != null ? d.getSuhu().trim() : "";
                if (!suhu.isEmpty() && !"-".equals(suhu)) {
                    boolean isHot = "Hot".equalsIgnoreCase(suhu);
                    badgesPanel.add(createVariantBadge(
                            suhu,
                            isHot ? ThemeConfig.WARNING_SOFT : ThemeConfig.ACCENT_COBALT_SOFT,
                            isHot ? ThemeConfig.SECONDARY_TERRA_DARK : ThemeConfig.ACCENT_COBALT));
                }

                itemTop.add(lblItemName, "growx, wmin 0");
                itemTop.add(badgesPanel, "right, shrink 0");
                itemRow.add(itemTop, "growx, wmin 0");

                if (d.getCatatan() != null && !d.getCatatan().isBlank()) {
                    JLabel lblItemNote = new JLabel("↳ Catatan: " + d.getCatatan());
                    lblItemNote.setFont(ThemeConfig.FONT_META);
                    lblItemNote.setForeground(ThemeConfig.WARNING);
                    lblItemNote.setBorder(new EmptyBorder(0, 8, 0, 0));
                    itemRow.add(lblItemNote, "growx, wmin 0");
                }

                itemsPanel.add(itemRow, "growx, wmin 0");
            }
        } else {
            String fallbackText = (order.getRingkasanItem() != null && !order.getRingkasanItem().isBlank())
                    ? order.getRingkasanItem()
                    : "Total: " + ThemeConfig.formatRupiah(order.getTotalHarga());
            JLabel lblFallback = new JLabel("<html>" + escapeHtml(fallbackText) + "</html>");
            lblFallback.setFont(ThemeConfig.FONT_META);
            lblFallback.setForeground(ThemeConfig.TEXT_PRIMARY);
            itemsPanel.add(lblFallback, "growx, wmin 0");
        }
        card.add(itemsPanel, "growx, wmin 0");

        // 5. Footer Aksi Cepat Status
        if (completedView) {
            JPanel foot = new JPanel(new BorderLayout());
            foot.setOpaque(false);
            RoundedPanel doneBadge = new RoundedPanel(8, ThemeConfig.SUCCESS_SOFT, null, 0f);
            doneBadge.setLayout(new BorderLayout());
            doneBadge.setBorder(new EmptyBorder(4, 10, 4, 10));
            JLabel lblDone = new JLabel("SELESAI • " + ThemeConfig.formatRupiah(order.getTotalHarga()));
            lblDone.setFont(ThemeConfig.FONT_META_BOLD);
            lblDone.setForeground(ThemeConfig.SUCCESS);
            doneBadge.add(lblDone, BorderLayout.CENTER);
            foot.add(doneBadge, BorderLayout.EAST);
            card.add(foot, "growx, wmin 0");
        } else {
            JButton actionBtn = buildNextStatusButton(order);
            if (actionBtn != null) {
                card.add(actionBtn, "growx, pushx, h 36!");
            }
        }

        return card;
    }

    private String formatCompactTime(String waktuDisplay) {
        if (waktuDisplay == null || waktuDisplay.isBlank()) {
            return "-";
        }
        String trimmed = waktuDisplay.trim();
        if (trimmed.endsWith(" WIB")) {
            return trimmed.substring(0, trimmed.length() - 4).trim();
        }
        return trimmed;
    }

    private RoundedPanel createStatusBadge(String status) {
        String st = (status != null && !status.isBlank()) ? status.trim() : "Menunggu";
        Color bg;
        Color fg;
        if ("Selesai".equalsIgnoreCase(st)) {
            bg = ThemeConfig.SUCCESS_SOFT;
            fg = ThemeConfig.SUCCESS;
        } else if ("Siap Diambil".equalsIgnoreCase(st)) {
            bg = ThemeConfig.SUCCESS_SOFT;
            fg = ThemeConfig.SUCCESS;
        } else if ("Diproses".equalsIgnoreCase(st)) {
            bg = ThemeConfig.ACCENT_COBALT_SOFT;
            fg = ThemeConfig.ACCENT_COBALT;
        } else {
            bg = ThemeConfig.WARNING_SOFT;
            fg = new Color(0x9A, 0x34, 0x12);
        }
        RoundedPanel badge = new RoundedPanel(999, bg, null, 0f);
        badge.setLayout(new BorderLayout());
        badge.setBorder(new EmptyBorder(4, 10, 4, 10));
        JLabel lbl = new JLabel(st);
        lbl.setFont(ThemeConfig.FONT_META_BOLD);
        lbl.setForeground(fg);
        badge.add(lbl, BorderLayout.CENTER);
        return badge;
    }

    private RoundedPanel createVariantBadge(String text, Color bg, Color fg) {
        RoundedPanel badge = new RoundedPanel(6, bg, null, 0f);
        badge.setLayout(new BorderLayout());
        badge.setBorder(new EmptyBorder(2, 7, 2, 7));
        JLabel lbl = new JLabel(text);
        lbl.setFont(ThemeConfig.FONT_META_BOLD);
        lbl.setForeground(fg);
        badge.add(lbl, BorderLayout.CENTER);
        return badge;
    }

    private JButton buildNextStatusButton(AntreanOrder order) {
        String current = order.getEffectiveStatus();
        final String targetStatus;
        final String buttonLabel;
        final Color bg;
        final Color hoverBg;

        if ("Menunggu".equalsIgnoreCase(current)) {
            targetStatus = "Diproses";
            buttonLabel = "Mulai Proses";
            bg = ThemeConfig.ACCENT_COBALT;
            hoverBg = ThemeConfig.ACCENT_COBALT_DARK;
        } else if ("Diproses".equalsIgnoreCase(current)) {
            targetStatus = "Siap Diambil";
            buttonLabel = "Siap Diambil";
            bg = ThemeConfig.SUCCESS;
            hoverBg = new Color(0x16, 0x65, 0x34);
        } else if ("Siap Diambil".equalsIgnoreCase(current)) {
            targetStatus = "Selesai";
            buttonLabel = "Selesai";
            bg = ThemeConfig.SECONDARY_TERRA;
            hoverBg = ThemeConfig.SECONDARY_TERRA_DARK;
        } else {
            return null;
        }

        JButton btn = ThemeConfig.createRoundedButton(buttonLabel, bg, hoverBg, Color.WHITE, null, 8);
        btn.setBorder(new EmptyBorder(0, 12, 0, 12));
        btn.addActionListener(e -> {
            btn.setEnabled(false);
            btn.setText("Memproses...");
            controller.updateOrderStatus(
                    order.getIdentifierForApi(),
                    targetStatus,
                    updated -> {
                        String key = order.getKodeOrNota();
                        order.setEffectiveStatus(targetStatus);
                        if (updated != null && updated.getUpdatedAt() != null) {
                            order.setUpdatedAt(updated.getUpdatedAt());
                        }
                        if ("Selesai".equalsIgnoreCase(targetStatus)) {
                            activeOrdersMap.remove(key);
                            putCompletedAtFront(key, order);
                        } else {
                            activeOrdersMap.put(key, order);
                        }
                        renderAllViews();
                    },
                    err -> {
                        btn.setEnabled(true);
                        btn.setText(buttonLabel);
                        Window owner = SwingUtilities.getWindowAncestor(this);
                        if (owner != null && owner.isShowing()) {
                            JOptionPane.showMessageDialog(owner, err, "Gagal Memperbarui Status", JOptionPane.ERROR_MESSAGE);
                        }
                    });
        });
        return btn;
    }

    private String escapeHtml(String raw) {
        if (raw == null) {
            return "";
        }
        return raw.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;");
    }

    public void applyResponsiveBreakpoint(int windowWidth) {
        lblTitle.setFont(windowWidth < 850 ? ThemeConfig.FONT_TITLE_COMPACT : ThemeConfig.FONT_TITLE);
        setBorder(windowWidth < 850 ? new EmptyBorder(14, 16, 14, 16) : new EmptyBorder(20, 24, 20, 24));
    }

    private static final class ScrollableColumnPanel extends JPanel implements Scrollable {

        private ScrollableColumnPanel() {
            super(new MigLayout("wrap 1, insets 8 8 8 10, gapy 8, fillx", "[0:0, grow, fill]"));
        }

        @Override
        public Dimension getPreferredScrollableViewportSize() {
            return new Dimension(240, 320);
        }

        @Override
        public int getScrollableUnitIncrement(Rectangle visibleRect, int orientation, int direction) {
            return 24;
        }

        @Override
        public int getScrollableBlockIncrement(Rectangle visibleRect, int orientation, int direction) {
            return Math.max(48, visibleRect.height - 24);
        }

        @Override
        public boolean getScrollableTracksViewportWidth() {
            return true;
        }

        @Override
        public boolean getScrollableTracksViewportHeight() {
            return false;
        }
    }
}
