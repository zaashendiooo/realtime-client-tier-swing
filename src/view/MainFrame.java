package view;

import com.google.gson.JsonObject;
import common.api.RealtimeEvent;
import common.api.WebSocketClientHandler;
import common.config.AppConfig;
import common.layout.ResponsiveBreakpoints;
import common.layout.WrapLayout;
import common.session.UserSession;
import common.theme.RoundedPanel;
import common.theme.ThemeConfig;
import controller.barista.BaristaController;
import controller.kasir.KasirController;
import controller.kasir.TransaksiController;
import java.awt.BasicStroke;
import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GraphicsEnvironment;
import java.awt.Rectangle;
import java.awt.RenderingHints;
import java.awt.event.ComponentAdapter;
import java.awt.event.ComponentEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.geom.Ellipse2D;
import java.awt.geom.RoundRectangle2D;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.function.Consumer;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.SwingConstants;
import javax.swing.SwingUtilities;
import javax.swing.Timer;
import javax.swing.border.EmptyBorder;
import model.auth.Role;
import model.auth.User;
import model.kasir.Transaksi;
import net.miginfocom.swing.MigLayout;
import view.auth.LoginFrame;
import view.barista.AntreanBaristaPanel;
import view.barista.KetersediaanStokPanel;
import view.kasir.RiwayatTransaksiPanel;
import view.kasir.TerminalKasirPanel;
import view.manager.BaseManagerPanel;
import view.manager.DashboardManagerPanel;
import view.manager.KelolaPenggunaPanel;
import view.manager.LaporanPenjualanPanel;
import view.manager.MasterMenuPanel;
// import model.RealtimeEvent; // atau package tempat RealtimeEvent berada
import model.kasir.Transaksi;     // atau package tempat Transaksi berada

/**
 * Frame Utama ComPOS (Composed Point of Sale) — Kopi Kenangan.
 * Mengimplementasikan App Shell 3 Bagian menggunakan BorderLayout:
 * 1) Sidebar Kiri (BorderLayout.WEST — semua menu dari 3 peran + footer anti-terpotong),
 * 2) Wrapper Kanan (BorderLayout.CENTER) berisi TopHeaderBar (NORTH) & CardLayout (CENTER),
 * 3) Responsivitas 3 breakpoint via ComponentAdapter.
 */
public class MainFrame extends JFrame {

    public static boolean SHOW_ALL_SIDEBAR_PREVIEW = AppConfig.SHOW_ALL_SIDEBAR_PREVIEW;

    public static final String CARD_TERMINAL_KASIR = "KASIR";
    public static final String CARD_TRANSAKSI = "TRANSAKSI";
    public static final String CARD_ANTREAN_BARISTA = "ANTREAN_BARISTA";
    public static final String CARD_KETERSEDIAAN_STOK = "KETERSEDIAAN_STOK";
    public static final String CARD_DASHBOARD = "DASHBOARD";
    public static final String CARD_PRODUK_MENU = "PRODUK_MENU";
    public static final String CARD_LAPORAN = "LAPORAN";
    public static final String CARD_PENGGUNA = "PENGGUNA";

    private static final Locale LOCALE_ID = Locale.forLanguageTag("id-ID");

    private final KasirController kasirController = new KasirController();
    private final TransaksiController transaksiController = new TransaksiController();
    private final BaristaController baristaController = new BaristaController();

    private JPanel sidebarContainer;
    private JPanel brandHeader;
    private JPanel rightWrapper;
    private JPanel rightTopStack;
    private JPanel topHeaderBar;
    private JPanel compactTopNavBar;
    private JPanel brandTextPanel;
    private JLabel lblOutletInfo;
    private JButton btnSwitchAccount;
    private boolean compactSidebar = false;

    private final Map<String, NavItem> navItems = new LinkedHashMap<>();
    private final Map<String, ThemeConfig.RoundedButton> compactNavButtons = new LinkedHashMap<>();
    private JButton btnCompactLogin;
    private final Map<String, Component> navStruts = new LinkedHashMap<>();
    private final Map<Role, JLabel> sectionHeaders = new LinkedHashMap<>();
    private String activeCardKey = CARD_TERMINAL_KASIR;

    private JLabel lblBreadcrumb;
    private JLabel lblSyncStatus;
    private JLabel lblDateSeparator;
    private JLabel lblDate;
    private int lastInnerWidth = 1280;
    private ProfileChipPanel profileChip;
    private AvatarCircle avatarCircle;
    private JLabel lblUserName;
    private RoleBadge roleBadge;

    private CardLayout contentCardLayout;
    private JPanel mainContentPanel;

    private TerminalKasirPanel terminalKasirPanel;
    private RiwayatTransaksiPanel riwayatTransaksiPanel;
    private AntreanBaristaPanel antreanBaristaPanel;
    private KetersediaanStokPanel ketersediaanStokPanel;
    private DashboardManagerPanel dashboardManagerPanel;
    private MasterMenuPanel masterMenuPanel;
    private LaporanPenjualanPanel laporanPenjualanPanel;
    private KelolaPenggunaPanel kelolaPenggunaPanel;

    private final Consumer<Boolean> wsStatusListener = connected -> SwingUtilities.invokeLater(this::updateSyncIndicator);
    private final Consumer<RealtimeEvent> wsEventListener = event -> SwingUtilities.invokeLater(() -> handleRealtimeEvent(event));
    private Timer headerDateTimer;
    private Boolean phpBackendOnline = null;

    public MainFrame() {
        setTitle("ComPOS - Kopi Kenangan (3-Tier POS)");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setMinimumSize(new Dimension(420, 560));

        // Pastikan tinggi jendela tidak melebihi area kerja layar (taskbar aman) pada 1280x720 / 1366x768
        Rectangle maxBounds = GraphicsEnvironment.getLocalGraphicsEnvironment().getMaximumWindowBounds();
        int initialW = Math.min(1280, Math.max(960, maxBounds.width - 16));
        int initialH = Math.min(720, Math.max(580, maxBounds.height - 16));
        setSize(initialW, initialH);
        setLocationRelativeTo(null);

        initShellLayout();
        Role activeRole = UserSession.getCurrentUser().getRole();
        applyRolePermissions(activeRole);
        navigateTo(getDefaultCardForRole(activeRole));
        bindResponsiveResize();

        WebSocketClientHandler.getInstance().addStatusListener(wsStatusListener);
        WebSocketClientHandler.getInstance().addEventListener(wsEventListener);
        WebSocketClientHandler.getInstance().connectAsync();
        startHeaderDateTimer();
        updateSyncIndicator();
        updateProfileChip();
    }

    private void initShellLayout() {
        JPanel root = new JPanel(new BorderLayout());
        root.setBackground(ThemeConfig.BG_CANVAS);

        initSidebar();
        initRightArea();

        root.add(sidebarContainer, BorderLayout.WEST);
        root.add(rightWrapper, BorderLayout.CENTER);
        setContentPane(root);
    }

    private void initSidebar() {
        sidebarContainer = new JPanel(new BorderLayout());
        sidebarContainer.setBackground(ThemeConfig.SURFACE);
        sidebarContainer.setPreferredSize(new Dimension(220, 0));
        sidebarContainer.setBorder(BorderFactory.createMatteBorder(0, 0, 0, 1, ThemeConfig.BORDER_SOFT));

        // 1. Brand Header (Atas — tinggi identik 56px agar garis pembatas sejajar dengan TopHeaderBar)
        brandHeader = new JPanel(new MigLayout(
                "insets 0 14 0 14, gapx 10, hidemode 3, aligny center",
                "[36!][grow, fill]",
                "[55!, center]"));
        brandHeader.setBackground(ThemeConfig.SURFACE);
        brandHeader.setPreferredSize(new Dimension(0, 56));
        brandHeader.setMinimumSize(new Dimension(0, 56));
        brandHeader.setBorder(BorderFactory.createMatteBorder(0, 0, 1, 0, ThemeConfig.BORDER_SOFT));

        RoundedPanel logoBox = new RoundedPanel(10, ThemeConfig.PRIMARY_SAND_TINT, ThemeConfig.PRIMARY_SAND, 1f);
        logoBox.setLayout(new BorderLayout());
        logoBox.setPreferredSize(new Dimension(36, 36));
        logoBox.setMinimumSize(new Dimension(36, 36));
        JLabel lblLogoIcon = new JLabel(ThemeConfig.createVectorIcon(ThemeConfig.IconKind.BRAND_COFFEE, 21, ThemeConfig.SECONDARY_TERRA));
        lblLogoIcon.setHorizontalAlignment(SwingConstants.CENTER);
        logoBox.add(lblLogoIcon, BorderLayout.CENTER);

        brandTextPanel = new JPanel(new MigLayout("wrap 1, insets 0, gap 0"));
        brandTextPanel.setOpaque(false);
        JLabel lblBrandTitle = new JLabel(AppConfig.APP_NAME);
        lblBrandTitle.setFont(ThemeConfig.fontBold(17));
        lblBrandTitle.setForeground(ThemeConfig.SECONDARY_TERRA);
        JLabel lblBrandSub = new JLabel(AppConfig.APP_SUBTITLE);
        lblBrandSub.setFont(ThemeConfig.FONT_META);
        lblBrandSub.setForeground(ThemeConfig.TEXT_SECONDARY);
        brandTextPanel.add(lblBrandTitle);
        brandTextPanel.add(lblBrandSub);

        brandHeader.add(logoBox, "width 36!, height 36!");
        brandHeader.add(brandTextPanel, "growx");
        sidebarContainer.add(brandHeader, BorderLayout.NORTH);

        // 2. Navigasi Vertikal (dibungkus JScrollPane tanpa border agar footer tidak terpotong)
        JPanel navListPanel = new JPanel();
        navListPanel.setLayout(new BoxLayout(navListPanel, BoxLayout.Y_AXIS));
        navListPanel.setBackground(ThemeConfig.SURFACE);
        navListPanel.setBorder(new EmptyBorder(8, 12, 8, 12));

        addSectionHeader(navListPanel, Role.KASIR, "KASIR");
        addNavItem(navListPanel, CARD_TERMINAL_KASIR, "Terminal Kasir", ThemeConfig.IconKind.TERMINAL, Role.KASIR);
        addNavItem(navListPanel, CARD_TRANSAKSI, "Transaksi", ThemeConfig.IconKind.TRANSAKSI, Role.KASIR);

        addSectionHeader(navListPanel, Role.BARISTA, "BARISTA");
        addNavItem(navListPanel, CARD_ANTREAN_BARISTA, "Antrean Barista", ThemeConfig.IconKind.BARISTA_QUEUE, Role.BARISTA);
        addNavItem(navListPanel, CARD_KETERSEDIAAN_STOK, "Ketersediaan Stok", ThemeConfig.IconKind.STOCK, Role.BARISTA);

        addSectionHeader(navListPanel, Role.MANAGER, "MANAGER");
        addNavItem(navListPanel, CARD_DASHBOARD, "Dashboard", ThemeConfig.IconKind.DASHBOARD, Role.MANAGER);
        addNavItem(navListPanel, CARD_PRODUK_MENU, "Produk & Menu", ThemeConfig.IconKind.MENU_MASTER, Role.MANAGER);
        addNavItem(navListPanel, CARD_LAPORAN, "Laporan", ThemeConfig.IconKind.REPORT, Role.MANAGER);
        addNavItem(navListPanel, CARD_PENGGUNA, "Pengguna", ThemeConfig.IconKind.USERS, Role.MANAGER);

        navListPanel.add(Box.createVerticalGlue());

        JScrollPane navScroll = new JScrollPane(navListPanel);
        navScroll.setBorder(null);
        navScroll.setHorizontalScrollBarPolicy(JScrollPane.HORIZONTAL_SCROLLBAR_NEVER);
        navScroll.getVerticalScrollBar().setUnitIncrement(12);
        navScroll.getViewport().setBackground(ThemeConfig.SURFACE);
        sidebarContainer.add(navScroll, BorderLayout.CENTER);

        // 3. Footer Sidebar (Bawah — lebar terkunci agar tombol & teks outlet tidak terpotong)
        JPanel footer = new JPanel(new MigLayout("wrap 1, insets 10 12 12 12, gapy 6, fillx", "[0:0, grow, fill]"));
        footer.setBackground(ThemeConfig.SURFACE);
        footer.setBorder(BorderFactory.createMatteBorder(1, 0, 0, 0, ThemeConfig.BORDER_SOFT));

        lblOutletInfo = new JLabel(formatOutletHtml(168));
        lblOutletInfo.setFont(ThemeConfig.FONT_META);
        lblOutletInfo.setForeground(ThemeConfig.TEXT_SECONDARY);

        btnSwitchAccount = ThemeConfig.createOutlineButton("Ganti Akun / Login", 10);
        btnSwitchAccount.setFont(ThemeConfig.FONT_META_BOLD);
        btnSwitchAccount.setMinimumSize(new Dimension(0, 36));
        btnSwitchAccount.setPreferredSize(new Dimension(0, 36));
        btnSwitchAccount.addActionListener(e -> openLoginFrame());

        footer.add(lblOutletInfo, "growx");
        footer.add(btnSwitchAccount, "growx, height 36!");
        sidebarContainer.add(footer, BorderLayout.SOUTH);
    }

    private void addSectionHeader(JPanel container, Role role, String title) {
        JLabel lbl = new JLabel(title);
        lbl.setFont(ThemeConfig.fontBold(10));
        lbl.setForeground(ThemeConfig.TEXT_SECONDARY);
        lbl.setBorder(new EmptyBorder(6, 10, 3, 8));
        lbl.setAlignmentX(LEFT_ALIGNMENT);
        sectionHeaders.put(role, lbl);
        container.add(lbl);
    }

    private void addNavItem(JPanel container, String key, String label, ThemeConfig.IconKind iconKind, Role ownerRole) {
        NavItem item = new NavItem(key, label, iconKind, ownerRole);
        item.addActionListener(e -> navigateTo(key));
        navItems.put(key, item);
        container.add(item);
        Component strut = Box.createVerticalStrut(3);
        navStruts.put(key, strut);
        container.add(strut);
    }

    private void initRightArea() {
        rightWrapper = new JPanel(new BorderLayout());
        rightWrapper.setBackground(ThemeConfig.BG_CANVAS);

        // Top Header Bar (56px identik dengan Brand Header)
        topHeaderBar = new JPanel(new MigLayout(
                "insets 0 20 0 20, gapx 10, hidemode 3, fillx, aligny center",
                "[0:0, grow, fill][]",
                "[55!, center]"));
        topHeaderBar.setBackground(ThemeConfig.SURFACE);
        topHeaderBar.setPreferredSize(new Dimension(0, 56));
        topHeaderBar.setMinimumSize(new Dimension(0, 56));
        topHeaderBar.setBorder(BorderFactory.createMatteBorder(0, 0, 1, 0, ThemeConfig.BORDER_SOFT));

        lblBreadcrumb = new JLabel("Ruang kerja  /  Terminal Kasir");
        lblBreadcrumb.setFont(ThemeConfig.FONT_BODY_BOLD);
        lblBreadcrumb.setForeground(ThemeConfig.TEXT_PRIMARY);
        lblBreadcrumb.setMinimumSize(new Dimension(0, 20));
        topHeaderBar.add(lblBreadcrumb, "growx");

        JPanel topRight = new JPanel(new MigLayout("insets 0, gapx 10, hidemode 3, aligny center", "[][][][]", "[55!, center]"));
        topRight.setOpaque(false);

        lblSyncStatus = new JLabel("● Menghubungkan...");
        lblSyncStatus.setFont(ThemeConfig.FONT_META_BOLD);
        lblSyncStatus.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                if (!AppConfig.USE_MOCK_DATA) {
                    if (!WebSocketClientHandler.getInstance().isConnected()) {
                        WebSocketClientHandler.getInstance().reconnectNow();
                    }
                    Role activeRole = UserSession.getCurrentUser().getRole();
                    if (activeRole == Role.KASIR) {
                        if (CARD_TRANSAKSI.equals(activeCardKey)) {
                            riwayatTransaksiPanel.reloadData();
                        } else {
                            terminalKasirPanel.loadCatalogData();
                        }
                    } else if (activeRole == Role.BARISTA) {
                        if (CARD_KETERSEDIAAN_STOK.equals(activeCardKey)) {
                            ketersediaanStokPanel.reloadData();
                        } else {
                            antreanBaristaPanel.reloadData();
                        }
                    } else if (activeRole == Role.MANAGER) {
                        if (CARD_PRODUK_MENU.equals(activeCardKey)) {
                            masterMenuPanel.reloadData();
                        } else if (CARD_LAPORAN.equals(activeCardKey)) {
                            laporanPenjualanPanel.reloadReport();
                        } else if (CARD_PENGGUNA.equals(activeCardKey)) {
                            kelolaPenggunaPanel.reloadData();
                        } else {
                            dashboardManagerPanel.reloadData();
                        }
                    } else {
                        terminalKasirPanel.refreshCatalogSilently();
                    }
                }
            }
        });

        lblDate = new JLabel();
        lblDate.setFont(ThemeConfig.FONT_META);
        lblDate.setForeground(ThemeConfig.TEXT_SECONDARY);
        refreshHeaderDateLabel();

        // User Profile Chip (murni indikator identitas pengguna aktif)
        profileChip = new ProfileChipPanel();
        profileChip.setCursor(Cursor.getDefaultCursor());

        avatarCircle = new AvatarCircle("NS");

        lblUserName = new JLabel("Neza Shendio Nugraha");
        lblUserName.setFont(ThemeConfig.fontBold(13));
        lblUserName.setForeground(ThemeConfig.TEXT_PRIMARY);

        roleBadge = new RoleBadge("KASIR");

        profileChip.add(avatarCircle);
        profileChip.add(lblUserName);
        profileChip.add(roleBadge);

        lblDateSeparator = createVerticalDot();
        topRight.add(lblSyncStatus);
        topRight.add(lblDateSeparator);
        topRight.add(lblDate);
        topRight.add(profileChip);

        topHeaderBar.add(topRight);

        compactTopNavBar = new JPanel(new WrapLayout(FlowLayout.LEFT, 6, 4));
        compactTopNavBar.setBackground(ThemeConfig.SURFACE);
        compactTopNavBar.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 0, 1, 0, ThemeConfig.BORDER_SOFT),
                new EmptyBorder(4, 10, 4, 10)));
        compactTopNavBar.setVisible(false);

        for (NavItem item : navItems.values()) {
            ThemeConfig.RoundedButton compactBtn = new ThemeConfig.RoundedButton(
                    item.getLabelText(),
                    ThemeConfig.BG_CANVAS,
                    ThemeConfig.PRIMARY_SAND_HOVER,
                    ThemeConfig.TEXT_PRIMARY,
                    ThemeConfig.BORDER_SOFT,
                    8);
            compactBtn.setFont(ThemeConfig.FONT_META_BOLD);
            compactBtn.setBorder(new EmptyBorder(5, 10, 5, 10));
            compactBtn.addActionListener(e -> navigateTo(item.getKey()));
            compactNavButtons.put(item.getKey(), compactBtn);
            compactTopNavBar.add(compactBtn);
        }

        btnCompactLogin = ThemeConfig.createOutlineButton("Login", 8);
        btnCompactLogin.setFont(ThemeConfig.FONT_META_BOLD);
        btnCompactLogin.setBorder(new EmptyBorder(5, 10, 5, 10));
        btnCompactLogin.addActionListener(e -> openLoginFrame());
        compactTopNavBar.add(btnCompactLogin);

        rightTopStack = new JPanel(new BorderLayout());
        rightTopStack.setOpaque(false);
        rightTopStack.add(topHeaderBar, BorderLayout.NORTH);
        rightTopStack.add(compactTopNavBar, BorderLayout.SOUTH);

        // Center Content Area (CardLayout di dalam #FAF8F5)
        contentCardLayout = new CardLayout();
        mainContentPanel = new JPanel(contentCardLayout);
        mainContentPanel.setBackground(ThemeConfig.BG_CANVAS);

        riwayatTransaksiPanel = new RiwayatTransaksiPanel(transaksiController);
        riwayatTransaksiPanel.setServerStatusListener(online -> setPhpBackendOnline(online, null));
        terminalKasirPanel = new TerminalKasirPanel(kasirController, trx -> riwayatTransaksiPanel.reloadData());
        terminalKasirPanel.setServerStatusListener(this::setPhpBackendOnline);
        if (!AppConfig.USE_MOCK_DATA && terminalKasirPanel.getRenderedCardCount() > 0) {
            phpBackendOnline = Boolean.TRUE;
        }
        antreanBaristaPanel = new AntreanBaristaPanel(baristaController);
        antreanBaristaPanel.setServerStatusListener(online -> setPhpBackendOnline(online, null));
        ketersediaanStokPanel = new KetersediaanStokPanel(baristaController);
        ketersediaanStokPanel.setServerStatusListener(online -> setPhpBackendOnline(online, null));
        dashboardManagerPanel = new DashboardManagerPanel();
        masterMenuPanel = new MasterMenuPanel();
        laporanPenjualanPanel = new LaporanPenjualanPanel();
        kelolaPenggunaPanel = new KelolaPenggunaPanel();

        mainContentPanel.add(terminalKasirPanel, CARD_TERMINAL_KASIR);
        mainContentPanel.add(riwayatTransaksiPanel, CARD_TRANSAKSI);
        mainContentPanel.add(antreanBaristaPanel, CARD_ANTREAN_BARISTA);
        mainContentPanel.add(ketersediaanStokPanel, CARD_KETERSEDIAAN_STOK);
        mainContentPanel.add(dashboardManagerPanel, CARD_DASHBOARD);
        mainContentPanel.add(masterMenuPanel, CARD_PRODUK_MENU);
        mainContentPanel.add(laporanPenjualanPanel, CARD_LAPORAN);
        mainContentPanel.add(kelolaPenggunaPanel, CARD_PENGGUNA);

        rightWrapper.add(rightTopStack, BorderLayout.NORTH);
        rightWrapper.add(mainContentPanel, BorderLayout.CENTER);
    }

    private JLabel createVerticalDot() {
        JLabel sep = new JLabel("|");
        sep.setFont(ThemeConfig.FONT_META);
        sep.setForeground(ThemeConfig.BORDER_SOFT);
        return sep;
    }

    public static String getDefaultCardForRole(Role role) {
        if (role == Role.BARISTA) {
            return CARD_ANTREAN_BARISTA;
        }
        if (role == Role.MANAGER) {
            return CARD_DASHBOARD;
        }
        return CARD_TERMINAL_KASIR;
    }

    /**
     * Mengatur visibilitas menu sidebar secara ketat sesuai peran pengguna aktif (RBAC).
     */
    public void applyRolePermissions(Role role) {
        for (Map.Entry<Role, JLabel> entry : sectionHeaders.entrySet()) {
            boolean showSection = SHOW_ALL_SIDEBAR_PREVIEW || entry.getKey() == role;
            entry.getValue().setVisible(showSection && !compactSidebar);
        }
        for (NavItem item : navItems.values()) {
            boolean allowed = SHOW_ALL_SIDEBAR_PREVIEW || item.getOwnerRole() == role;
            item.setVisible(allowed);
            Component strut = navStruts.get(item.getKey());
            if (strut != null) {
                strut.setVisible(allowed);
            }
            ThemeConfig.RoundedButton compactBtn = compactNavButtons.get(item.getKey());
            if (compactBtn != null) {
                compactBtn.setVisible(allowed);
            }
        }

        NavItem activeItem = navItems.get(activeCardKey);
        if (activeItem == null || !activeItem.isVisible()) {
            navigateTo(getDefaultCardForRole(role));
        }
        sidebarContainer.revalidate();
        sidebarContainer.repaint();
        if (compactTopNavBar != null) {
            compactTopNavBar.revalidate();
            compactTopNavBar.repaint();
        }
    }

    public void navigateTo(String cardKey) {
        NavItem target = navItems.get(cardKey);
        if (target == null) {
            return;
        }
        if (!SHOW_ALL_SIDEBAR_PREVIEW && target.getOwnerRole() != UserSession.getCurrentUser().getRole()) {
            return;
        }
        activeCardKey = cardKey;
        contentCardLayout.show(mainContentPanel, cardKey);
        lblBreadcrumb.setText("Ruang kerja  /  " + target.getLabelText());

        for (NavItem item : navItems.values()) {
            item.setActive(item.getKey().equals(cardKey));
        }
        for (Map.Entry<String, ThemeConfig.RoundedButton> entry : compactNavButtons.entrySet()) {
            boolean isActive = entry.getKey().equals(cardKey);
            if (isActive) {
                entry.getValue().setColors(ThemeConfig.SECONDARY_TERRA, ThemeConfig.SECONDARY_TERRA_DARK, Color.WHITE, null);
            } else {
                entry.getValue().setColors(ThemeConfig.BG_CANVAS, ThemeConfig.PRIMARY_SAND_HOVER, ThemeConfig.TEXT_PRIMARY, ThemeConfig.BORDER_SOFT);
            }
        }

        if (CARD_TRANSAKSI.equals(cardKey)) {
            riwayatTransaksiPanel.reloadData();
        } else if (CARD_TERMINAL_KASIR.equals(cardKey)) {
            terminalKasirPanel.renderCatalogCards();
        } else if (CARD_ANTREAN_BARISTA.equals(cardKey)) {
            antreanBaristaPanel.reloadData();
        } else if (CARD_KETERSEDIAAN_STOK.equals(cardKey)) {
            ketersediaanStokPanel.reloadData();
        } else if (CARD_DASHBOARD.equals(cardKey)) {
            dashboardManagerPanel.reloadData();
        } else if (CARD_PRODUK_MENU.equals(cardKey)) {
            masterMenuPanel.reloadData();
        } else if (CARD_LAPORAN.equals(cardKey)) {
            laporanPenjualanPanel.reloadReport();
        } else if (CARD_PENGGUNA.equals(cardKey)) {
            kelolaPenggunaPanel.reloadData();
        }

        applyResponsiveToActiveManagerPanel(lastInnerWidth);
        mainContentPanel.revalidate();
        mainContentPanel.repaint();
    }

    /**
     * ComponentAdapter responsif pada MainFrame menggunakan 6 threshold {@link ResponsiveBreakpoints}.
     */
    private void bindResponsiveResize() {
        addComponentListener(new ComponentAdapter() {
            @Override
            public void componentResized(ComponentEvent e) {
                int innerWidth = ResponsiveBreakpoints.computeInnerWidth(MainFrame.this);
                applyResponsiveBreakpoints(innerWidth > 0 ? innerWidth : getWidth());
            }

            @Override
            public void componentShown(ComponentEvent e) {
                int innerWidth = ResponsiveBreakpoints.computeInnerWidth(MainFrame.this);
                applyResponsiveToActiveManagerPanel(innerWidth > 0 ? innerWidth : getWidth());
            }
        });
    }

    private void applyResponsiveToActiveManagerPanel(int width) {
        if (mainContentPanel == null) {
            return;
        }
        int effectiveWidth = width > 0 ? width : ResponsiveBreakpoints.computeInnerWidth(this);
        for (Component comp : mainContentPanel.getComponents()) {
            if (comp.isVisible() && comp instanceof BaseManagerPanel managerPanel) {
                managerPanel.applyResponsiveBreakpoint(effectiveWidth);
            }
        }
    }

    public void applyResponsiveBreakpoints(int innerWidth) {
        this.lastInnerWidth = Math.max(0, innerWidth);
        boolean isCompactView = innerWidth <= ResponsiveBreakpoints.COMPACT_VIEW_MAX;
        boolean isSplitView = innerWidth > ResponsiveBreakpoints.COMPACT_VIEW_MAX
                && innerWidth <= ResponsiveBreakpoints.SPLIT_VIEW_MAX;
        boolean isIntermediateView = innerWidth > ResponsiveBreakpoints.SPLIT_VIEW_MAX
                && innerWidth <= ResponsiveBreakpoints.INTERMEDIATE_VIEW_MAX;

        sidebarContainer.setVisible(!isCompactView);
        if (compactTopNavBar != null) {
            compactTopNavBar.setVisible(isCompactView);
            compactTopNavBar.revalidate();
        }

        int sidebarWidth;
        if (isCompactView) {
            sidebarWidth = 0;
        } else if (isSplitView) {
            sidebarWidth = 72;
        } else if (isIntermediateView) {
            sidebarWidth = 185;
        } else {
            sidebarWidth = 220;
        }
        sidebarContainer.setPreferredSize(new Dimension(sidebarWidth, 0));

        boolean iconOnlySidebar = isSplitView;
        if (!iconOnlySidebar && !isCompactView) {
            lblOutletInfo.setText(formatOutletHtml(isIntermediateView ? 138 : 168));
            lblOutletInfo.setVisible(true);
        } else {
            lblOutletInfo.setVisible(false);
        }

        if (compactSidebar != iconOnlySidebar) {
            compactSidebar = iconOnlySidebar;
            brandTextPanel.setVisible(!iconOnlySidebar);
            brandHeader.setLayout(iconOnlySidebar
                    ? new MigLayout("insets 0, hidemode 3, align center center", "[36!]", "[55!, center]")
                    : new MigLayout("insets 0 14 0 14, gapx 10, hidemode 3, aligny center", "[36!][grow, fill]", "[55!, center]"));
            brandHeader.revalidate();

            if (iconOnlySidebar) {
                btnSwitchAccount.setText("");
                btnSwitchAccount.setIcon(ThemeConfig.createVectorIcon(ThemeConfig.IconKind.LOGOUT, 17, ThemeConfig.TEXT_PRIMARY));
                btnSwitchAccount.setToolTipText("Ganti Akun / Login");
            } else {
                btnSwitchAccount.setText("Ganti Akun / Login");
                btnSwitchAccount.setIcon(null);
                btnSwitchAccount.setToolTipText(null);
            }

            for (NavItem item : navItems.values()) {
                item.setCompactMode(iconOnlySidebar);
            }
            applyRolePermissions(UserSession.getCurrentUser().getRole());
        }

        boolean showDate = innerWidth > ResponsiveBreakpoints.INTERMEDIATE_VIEW_MAX;
        boolean showFullUserName = innerWidth > ResponsiveBreakpoints.SPLIT_VIEW_MAX;
        lblDate.setVisible(showDate);
        if (lblDateSeparator != null) {
            lblDateSeparator.setVisible(showDate);
        }
        lblUserName.setVisible(showFullUserName);
        topHeaderBar.setLayout(new MigLayout(
                (innerWidth <= ResponsiveBreakpoints.SPLIT_VIEW_MAX ? "insets 0 12 0 12" : "insets 0 20 0 20")
                        + ", gapx 10, hidemode 3, fillx, aligny center",
                "[0:0, grow, fill][]",
                "[55!, center]"));
        updateSyncIndicator();

        terminalKasirPanel.rebuildLayout(innerWidth);
        riwayatTransaksiPanel.rebuildLayout(innerWidth);
        antreanBaristaPanel.applyResponsiveBreakpoint(innerWidth);
        ketersediaanStokPanel.applyResponsiveBreakpoint(innerWidth);
        applyResponsiveToActiveManagerPanel(innerWidth);

        sidebarContainer.revalidate();
        topHeaderBar.revalidate();
        revalidate();
        repaint();
    }

    private void setPhpBackendOnline(Boolean online, String errorDetail) {
        this.phpBackendOnline = online;
        updateSyncIndicator();
    }

    private void updateSyncIndicator() {
        boolean compactSync = lastInnerWidth <= ResponsiveBreakpoints.COMPACT_VIEW_MAX;
        boolean splitSync = lastInnerWidth > ResponsiveBreakpoints.COMPACT_VIEW_MAX
                && lastInnerWidth <= ResponsiveBreakpoints.SPLIT_VIEW_MAX;

        if (AppConfig.USE_MOCK_DATA) {
            lblSyncStatus.setText(compactSync ? "●" : (splitSync ? "● Mock" : "● Tersinkron (Mock)"));
            lblSyncStatus.setForeground(ThemeConfig.WARNING);
            lblSyncStatus.setCursor(Cursor.getDefaultCursor());
            lblSyncStatus.setToolTipText("Mode fallback data lokal/mock aktif");
            return;
        }

        if (Boolean.TRUE.equals(phpBackendOnline)) {
            boolean wsConnected = WebSocketClientHandler.getInstance().isConnected();
            if (wsConnected) {
                lblSyncStatus.setText(compactSync ? "●" : (splitSync ? "● Live" : "● Tersinkron (3-Tier Live • WS)"));
                lblSyncStatus.setForeground(ThemeConfig.SUCCESS);
                lblSyncStatus.setCursor(Cursor.getDefaultCursor());
                lblSyncStatus.setToolTipText("Terhubung ke PHP (" + AppConfig.API_BASE_URL
                        + ") & WebSocket (" + AppConfig.WS_SERVER_URL + ")");
            } else {
                lblSyncStatus.setText(compactSync ? "●" : (splitSync ? "● API" : "● Tersinkron (3-Tier Live • WS Offline)"));
                lblSyncStatus.setForeground(ThemeConfig.SUCCESS);
                lblSyncStatus.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
                lblSyncStatus.setToolTipText("PHP API aktif, WebSocket offline. Jalankan 'node server.js' di port 3000 atau klik untuk hubungkan ulang.");
            }
        } else if (Boolean.FALSE.equals(phpBackendOnline)) {
            lblSyncStatus.setText(compactSync ? "●" : (splitSync ? "● Offline" : "● Server PHP Offline"));
            lblSyncStatus.setForeground(ThemeConfig.DANGER);
            lblSyncStatus.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            lblSyncStatus.setToolTipText("Klik untuk mencoba hubungkan ulang ke " + AppConfig.API_BASE_URL);
        } else {
            lblSyncStatus.setText(compactSync ? "●" : (splitSync ? "● Sync..." : "● Menghubungkan..."));
            lblSyncStatus.setForeground(ThemeConfig.WARNING);
            lblSyncStatus.setCursor(Cursor.getDefaultCursor());
            lblSyncStatus.setToolTipText("Menghubungkan ke " + AppConfig.API_BASE_URL);
        }
    }

    private void startHeaderDateTimer() {
        headerDateTimer = new Timer(30_000, e -> refreshHeaderDateLabel());
        headerDateTimer.start();
    }

    private void refreshHeaderDateLabel() {
        String formattedDate = LocalDate.now().format(DateTimeFormatter.ofPattern("EEEE, dd MMM yyyy", LOCALE_ID));
        String nextText = capitalizeFirst(formattedDate);
        if (lblDate != null && !nextText.equals(lblDate.getText())) {
            lblDate.setText(nextText);
        }
    }

    private void updateProfileChip() {
        User user = UserSession.getCurrentUser();
        avatarCircle.setInitials(user.getInitials());
        lblUserName.setText(user.getNama());
        roleBadge.setRoleText(user.getRole().getBadgeLabel());
        profileChip.revalidate();
        profileChip.repaint();
    }

    private void handleRealtimeEvent(RealtimeEvent event) {
        if (event == null) {
            return;
        }
        String ev = event.getEvent();
        if (ev.isBlank()) {
            return;
        }

        Role activeRole = UserSession.isLoggedIn() ? UserSession.getCurrentUser().getRole() : Role.KASIR;
        boolean updateAll = SHOW_ALL_SIDEBAR_PREVIEW;

        boolean isOrderEvent = "TRANSAKSI_BARU".equalsIgnoreCase(ev)
                || "ORDER_CREATED".equalsIgnoreCase(ev)
                || "TRANSAKSI_DIPERBARUI".equalsIgnoreCase(ev)
                || "ORDER_STATUS_UPDATED".equalsIgnoreCase(ev)
                || "TRANSAKSI_DIHAPUS".equalsIgnoreCase(ev);

        boolean isStockOrMenuEvent = "MENU_STOCK_UPDATED".equalsIgnoreCase(ev)
                || "STOCK_UPDATED".equalsIgnoreCase(ev)
                || "STOK_DIPERBARUI".equalsIgnoreCase(ev)
                || "MENU_UPDATED".equalsIgnoreCase(ev)
                || "MENU_DIPERBARUI".equalsIgnoreCase(ev);

        JsonObject dataObj = event.getDataObject();

        if (isOrderEvent) {
            Transaksi trx = event.getDataAs(Transaksi.class);
            String noNota = (trx != null && trx.getNoNota() != null && !trx.getNoNota().isBlank())
                    ? trx.getNoNota()
                    : extractJsonString(dataObj, "kode_transaksi", "kodeTransaksi", "noNota");
            String status = (trx != null && trx.getStatus() != null && !trx.getStatus().isBlank())
                    ? trx.getStatus()
                    : extractJsonString(dataObj, "status_pesanan", "statusPesanan", "status");

            if (trx != null) {
                if ((trx.getNoNota() == null || trx.getNoNota().isBlank()) && noNota != null) {
                    trx.setNoNota(noNota);
                }
                if ((trx.getStatus() == null || trx.getStatus().isBlank()) && status != null) {
                    trx.setStatus(status);
                }
            }

            if (updateAll || activeRole == Role.KASIR) {
                if (("ORDER_STATUS_UPDATED".equalsIgnoreCase(ev) || "TRANSAKSI_DIPERBARUI".equalsIgnoreCase(ev))
                        && noNota != null && status != null) {
                    riwayatTransaksiPanel.onOrderStatusUpdated(noNota, status);
                }
                if (!AppConfig.USE_MOCK_DATA) {
                    if ("TRANSAKSI_BARU".equalsIgnoreCase(ev)
                            || "ORDER_CREATED".equalsIgnoreCase(ev)
                            || "TRANSAKSI_DIPERBARUI".equalsIgnoreCase(ev)
                            || "TRANSAKSI_DIHAPUS".equalsIgnoreCase(ev)) {
                        terminalKasirPanel.refreshCatalogSilently();
                    }
                    if (CARD_TRANSAKSI.equals(activeCardKey)) {
                        riwayatTransaksiPanel.reloadDataSilent();
                    }
                }
            }

            if (updateAll || activeRole == Role.BARISTA) {
                antreanBaristaPanel.onRealtimeEvent(ev, trx, event.getTimestamp());
                if (!AppConfig.USE_MOCK_DATA && ("TRANSAKSI_BARU".equalsIgnoreCase(ev)
                        || "ORDER_CREATED".equalsIgnoreCase(ev)
                        || "TRANSAKSI_DIHAPUS".equalsIgnoreCase(ev))) {
                    ketersediaanStokPanel.reloadDataSilently();
                }
            }

            if (updateAll || activeRole == Role.MANAGER) {
                dashboardManagerPanel.onRealtimeEvent(ev, trx, event.getTimestamp());
                if (!AppConfig.USE_MOCK_DATA && CARD_LAPORAN.equals(activeCardKey)) {
                    laporanPenjualanPanel.reloadReportSilently();
                }
            }
            return;
        }

        if (isStockOrMenuEvent) {
            if (updateAll || activeRole == Role.KASIR) {
                String menuId = extractJsonString(dataObj, "id", "menuId", "menu_id");
                Integer stok = extractJsonInt(dataObj, "stok");
                Boolean active = extractJsonBool(dataObj, "active", "tersedia");
                if (menuId != null) {
                    terminalKasirPanel.onRealtimeMenuStockUpdated(menuId, stok, active);
                }
                if (!AppConfig.USE_MOCK_DATA) {
                    terminalKasirPanel.refreshCatalogSilently();
                }
            }

            if (updateAll || activeRole == Role.BARISTA) {
                ketersediaanStokPanel.onRealtimeStockEvent(dataObj);
            }

            if (updateAll || activeRole == Role.MANAGER) {
                if (!AppConfig.USE_MOCK_DATA) {
                    masterMenuPanel.reloadDataSilently();
                }
            }
        }
    }

    private String extractJsonString(JsonObject obj, String... keys) {
        if (obj == null || keys == null) {
            return null;
        }
        for (String key : keys) {
            if (obj.has(key) && !obj.get(key).isJsonNull()) {
                String val = obj.get(key).getAsString();
                if (val != null && !val.isBlank()) {
                    return val.trim();
                }
            }
        }
        return null;
    }

    private Integer extractJsonInt(JsonObject obj, String key) {
        if (obj == null || key == null || !obj.has(key) || obj.get(key).isJsonNull()) {
            return null;
        }
        try {
            return obj.get(key).getAsInt();
        } catch (Exception ignored) {
            return null;
        }
    }

    private Boolean extractJsonBool(JsonObject obj, String... keys) {
        if (obj == null || keys == null) {
            return null;
        }
        for (String key : keys) {
            if (obj.has(key) && !obj.get(key).isJsonNull()) {
                try {
                    if (obj.get(key).getAsJsonPrimitive().isBoolean()) {
                        return obj.get(key).getAsBoolean();
                    }
                    return obj.get(key).getAsInt() == 1;
                } catch (Exception ignored) {
                    String s = obj.get(key).getAsString();
                    if ("1".equals(s) || "true".equalsIgnoreCase(s)) {
                        return Boolean.TRUE;
                    }
                    if ("0".equals(s) || "false".equalsIgnoreCase(s)) {
                        return Boolean.FALSE;
                    }
                }
            }
        }
        return null;
    }

    private void openLoginFrame() {
        WebSocketClientHandler.getInstance().removeStatusListener(wsStatusListener);
        WebSocketClientHandler.getInstance().removeEventListener(wsEventListener);
        UserSession.logout();
        LoginFrame login = new LoginFrame();
        login.setVisible(true);
        dispose();
    }

    private String formatOutletHtml(int widthPx) {
        return "<html><div style='width:" + widthPx + "px;'>" + AppConfig.OUTLET_INFO + "</div></html>";
    }

    @Override
    public void dispose() {
        if (headerDateTimer != null && headerDateTimer.isRunning()) {
            headerDateTimer.stop();
        }
        WebSocketClientHandler.getInstance().removeStatusListener(wsStatusListener);
        WebSocketClientHandler.getInstance().removeEventListener(wsEventListener);
        super.dispose();
    }

    private String capitalizeFirst(String text) {
        if (text == null || text.isEmpty()) {
            return "";
        }
        return Character.toUpperCase(text.charAt(0)) + text.substring(1);
    }

    // ==================== GETTERS UNTUK VERIFIKASI OTOMATIS ====================

    public JPanel getSidebarContainer() {
        return sidebarContainer;
    }

    public JPanel getRightWrapper() {
        return rightWrapper;
    }

    public JPanel getTopHeaderBar() {
        return topHeaderBar;
    }

    public JPanel getBrandHeader() {
        return brandHeader;
    }

    public JPanel getCompactTopNavBar() {
        return compactTopNavBar;
    }

    public JLabel getLblBreadcrumb() {
        return lblBreadcrumb;
    }

    public JButton getBtnSwitchAccount() {
        return btnSwitchAccount;
    }

    public TerminalKasirPanel getTerminalKasirPanel() {
        return terminalKasirPanel;
    }

    public RiwayatTransaksiPanel getRiwayatTransaksiPanel() {
        return riwayatTransaksiPanel;
    }

    public AntreanBaristaPanel getAntreanBaristaPanel() {
        return antreanBaristaPanel;
    }

    public KetersediaanStokPanel getKetersediaanStokPanel() {
        return ketersediaanStokPanel;
    }

    public List<String> getVisibleNavKeys() {
        List<String> keys = new ArrayList<>();
        for (NavItem item : navItems.values()) {
            if (item.isVisible()) {
                keys.add(item.getKey());
            }
        }
        return keys;
    }

    public String getActiveCardKey() {
        return activeCardKey;
    }

    public String getBreadcrumbText() {
        return lblBreadcrumb.getText();
    }

    public JPanel getProfileChip() {
        return profileChip;
    }

    public String getAvatarInitialsText() {
        return avatarCircle.getInitials();
    }

    public String getUserNameText() {
        return lblUserName.getText();
    }

    public String getRoleBadgeText() {
        return roleBadge.getRoleText();
    }

    public String getSyncStatusText() {
        return lblSyncStatus.getText();
    }

    /**
     * Chip profil berbentuk pill sejati (tinggi 38px) murni sebagai indikator identitas pengguna aktif.
     */
    private static final class ProfileChipPanel extends JPanel {

        private ProfileChipPanel() {
            super(new MigLayout("insets 5 6 5 10, gapx 6, hidemode 3, aligny center", "[28!][][]", "[28!, center]"));
            setOpaque(false);
            setCursor(Cursor.getDefaultCursor());
        }

        @Override
        public Dimension getPreferredSize() {
            Dimension d = super.getPreferredSize();
            return new Dimension(d.width, 38);
        }

        @Override
        public Dimension getMinimumSize() {
            Dimension d = super.getMinimumSize();
            return new Dimension(d.width, 38);
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            try {
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);

                float w = getWidth() - 2f;
                float h = getHeight() - 2f;
                float arc = Math.max(0f, Math.min(w, h));
                RoundRectangle2D.Float shape = new RoundRectangle2D.Float(1f, 1f, w, h, arc, arc);

                g2.setColor(ThemeConfig.BG_CANVAS);
                g2.fill(shape);

                g2.setColor(ThemeConfig.BORDER_SOFT);
                g2.setStroke(new BasicStroke(1.0f));
                g2.draw(shape);
            } finally {
                g2.dispose();
            }
            super.paintComponent(g);
        }
    }

    /**
     * Avatar bulat tetap 28x28px dengan inisial tepat di tengah menggunakan FontMetrics.
     */
    private static final class AvatarCircle extends javax.swing.JComponent {
        private String initials;

        private AvatarCircle(String initials) {
            this.initials = initials;
            setPreferredSize(new Dimension(28, 28));
            setMinimumSize(new Dimension(28, 28));
            setMaximumSize(new Dimension(28, 28));
        }

        private void setInitials(String initials) {
            this.initials = initials != null ? initials : "U";
            repaint();
        }

        private String getInitials() {
            return initials;
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            try {
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);

                g2.setColor(ThemeConfig.SECONDARY_TERRA);
                g2.fill(new Ellipse2D.Float(0f, 0f, 28f, 28f));

                g2.setFont(ThemeConfig.fontBold(11));
                g2.setColor(Color.WHITE);
                FontMetrics fm = g2.getFontMetrics();
                int x = (28 - fm.stringWidth(initials)) / 2;
                int y = (28 - fm.getHeight()) / 2 + fm.getAscent();
                g2.drawString(initials, x, y);
            } finally {
                g2.dispose();
            }
        }
    }

    /**
     * Badge peran rounded 8px (arc=10) dengan padding 3px 8px dan FontMetrics tepat di tengah.
     */
    private static final class RoleBadge extends javax.swing.JComponent {
        private static final Color BADGE_BG = new Color(0xEB, 0xD5, 0xBE);
        private String roleText;

        private RoleBadge(String roleText) {
            this.roleText = roleText;
            setFont(ThemeConfig.fontBold(11));
        }

        private void setRoleText(String roleText) {
            this.roleText = roleText != null ? roleText : "";
            revalidate();
            repaint();
        }

        private String getRoleText() {
            return roleText;
        }

        @Override
        public Dimension getPreferredSize() {
            FontMetrics fm = getFontMetrics(getFont());
            int w = fm.stringWidth(roleText) + 16; // padding kiri 8 + kanan 8
            int h = fm.getHeight() + 6;            // padding atas 3 + bawah 3
            return new Dimension(w, h);
        }

        @Override
        public Dimension getMinimumSize() {
            return getPreferredSize();
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            try {
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);

                float w = getWidth() - 1f;
                float h = getHeight() - 1f;
                g2.setColor(BADGE_BG);
                g2.fill(new RoundRectangle2D.Float(0.5f, 0.5f, w, h, 10f, 10f));

                g2.setFont(getFont());
                g2.setColor(ThemeConfig.SECONDARY_TERRA);
                FontMetrics fm = g2.getFontMetrics();
                int x = (getWidth() - fm.stringWidth(roleText)) / 2;
                int y = (getHeight() - fm.getHeight()) / 2 + fm.getAscent();
                g2.drawString(roleText, x, y);
            } finally {
                g2.dispose();
            }
        }
    }

    /**
     * Item navigasi sidebar bergaya pill rounded 10px dengan dukungan mode compact (ikon saja).
     */
    private static final class NavItem extends ThemeConfig.RoundedButton {
        private final String key;
        private final String labelText;
        private final ThemeConfig.IconKind iconKind;
        private final Role ownerRole;
        private boolean active;
        private boolean compact;

        private NavItem(String key, String labelText, ThemeConfig.IconKind iconKind, Role ownerRole) {
            super(labelText, ThemeConfig.SURFACE, ThemeConfig.PRIMARY_SAND_HOVER, ThemeConfig.TEXT_PRIMARY, null, 10);
            this.key = key;
            this.labelText = labelText;
            this.iconKind = iconKind;
            this.ownerRole = ownerRole;

            setFont(ThemeConfig.FONT_BUTTON);
            setHorizontalAlignment(SwingConstants.LEFT);
            setIconTextGap(10);
            setAlignmentX(LEFT_ALIGNMENT);
            setBorder(new EmptyBorder(7, 12, 7, 12));
            setMaximumSize(new Dimension(Integer.MAX_VALUE, 36));
            setToolTipText(labelText + " (" + ownerRole.getDisplayName() + ")");
            updateVisuals();
        }

        private String getKey() {
            return key;
        }

        private String getLabelText() {
            return labelText;
        }

        private Role getOwnerRole() {
            return ownerRole;
        }

        private void setActive(boolean active) {
            this.active = active;
            updateVisuals();
        }

        private void setCompactMode(boolean compact) {
            this.compact = compact;
            setText(compact ? "" : labelText);
            setHorizontalAlignment(compact ? SwingConstants.CENTER : SwingConstants.LEFT);
            setBorder(compact ? new EmptyBorder(7, 0, 7, 0) : new EmptyBorder(7, 12, 7, 12));
            updateVisuals();
        }

        private void updateVisuals() {
            if (active) {
                setColors(ThemeConfig.SECONDARY_TERRA, ThemeConfig.SECONDARY_TERRA_DARK, Color.WHITE, null);
                setIcon(ThemeConfig.createVectorIcon(iconKind, 17, Color.WHITE));
            } else {
                setColors(ThemeConfig.SURFACE, ThemeConfig.PRIMARY_SAND_HOVER, ThemeConfig.TEXT_PRIMARY, null);
                setIcon(ThemeConfig.createVectorIcon(iconKind, 17, ThemeConfig.TEXT_SECONDARY));
            }
        }

        @Override
        public Dimension getPreferredSize() {
            return new Dimension(compact ? 48 : 196, 36);
        }
    }
}
