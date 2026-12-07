package view.auth;

import com.formdev.flatlaf.FlatClientProperties;
import common.config.AppConfig;
import common.session.UserSession;
import common.theme.RoundedPanel;
import common.theme.ThemeConfig;
import controller.auth.AuthController;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FlowLayout;
import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JTextField;
import javax.swing.border.EmptyBorder;
import model.auth.Role;
import net.miginfocom.swing.MigLayout;
import view.MainFrame;

/**
 * Form Login 3-Tier ComPOS Kopi Kenangan.
 * Mendukung autentikasi via AuthController (LoginWorker) serta Demo Quick Login
 * untuk peran Kasir, Barista, dan Manager.
 */
public class LoginFrame extends JFrame {

    private final AuthController authController;

    private JTextField txtUsername;
    private JPasswordField txtPassword;
    private JCheckBox chkPreviewAllSidebar;
    private JLabel lblError;
    private JButton btnLogin;

    public LoginFrame() {
        this.authController = new AuthController();
        setTitle("ComPOS • Masuk ke Sistem — Kopi Kenangan");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setMinimumSize(new Dimension(820, 520));
        setSize(880, 560);
        setLocationRelativeTo(null);

        initComponents();
    }

    private void initComponents() {
        JPanel root = new JPanel(new MigLayout("insets 0, gap 0, fill", "[42%, fill][58%, fill]", "[grow, fill]"));
        root.setBackground(ThemeConfig.SURFACE);

        // Sisi Kiri: Brand Hero Terracotta
        JPanel brandPanel = new JPanel(new MigLayout("wrap 1, insets 36, gapy 14, fill", "[grow, fill]", "[]12[]24[grow]"));
        brandPanel.setBackground(ThemeConfig.SECONDARY_TERRA);

        JPanel logoRow = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 0));
        logoRow.setOpaque(false);
        RoundedPanel logoCircle = new RoundedPanel(12, ThemeConfig.PRIMARY_SAND, null, 0f);
        logoCircle.setLayout(new BorderLayout());
        logoCircle.setPreferredSize(new Dimension(44, 44));
        JLabel icon = new JLabel(ThemeConfig.createVectorIcon(ThemeConfig.IconKind.BRAND_COFFEE, 26, ThemeConfig.SECONDARY_TERRA));
        icon.setHorizontalAlignment(JLabel.CENTER);
        logoCircle.add(icon, BorderLayout.CENTER);

        JPanel brandText = new JPanel(new MigLayout("wrap 1, insets 0, gap 0"));
        brandText.setOpaque(false);
        JLabel lblBrand = new JLabel(AppConfig.APP_NAME);
        lblBrand.setFont(ThemeConfig.fontBold(22));
        lblBrand.setForeground(Color.WHITE);
        JLabel lblBrandSub = new JLabel(AppConfig.APP_SUBTITLE);
        lblBrandSub.setFont(ThemeConfig.FONT_BODY);
        lblBrandSub.setForeground(ThemeConfig.PRIMARY_SAND);
        brandText.add(lblBrand);
        brandText.add(lblBrandSub);

        logoRow.add(logoCircle);
        logoRow.add(brandText);
        brandPanel.add(logoRow);

        JLabel lblHeroTitle = new JLabel("<html>Composed Point of Sale<br>3-Tier Realtime Architecture</html>");
        lblHeroTitle.setFont(ThemeConfig.fontBold(20));
        lblHeroTitle.setForeground(Color.WHITE);
        brandPanel.add(lblHeroTitle);

        JLabel lblHeroDesc = new JLabel(
                "<html>Client-Tier Desktop berbasis Java Swing, FlatLaf, MigLayout, "
                        + "SwingWorker, dan WebSocket untuk sinkronisasi Kasir, Barista, dan Manager.</html>");
        lblHeroDesc.setFont(ThemeConfig.FONT_BODY);
        lblHeroDesc.setForeground(new Color(0xF4, 0xEC, 0xE4));
        brandPanel.add(lblHeroDesc);

        RoundedPanel infoBox = new RoundedPanel(12, new Color(0x61, 0x30, 0x1D), null, 0f);
        infoBox.setLayout(new MigLayout("wrap 1, insets 14, gap 4"));
        JLabel lInfoTitle = new JLabel("Akun Demo Tersedia:");
        lInfoTitle.setFont(ThemeConfig.FONT_META_BOLD);
        lInfoTitle.setForeground(ThemeConfig.PRIMARY_SAND);
        JLabel lInfo1 = new JLabel("• Kasir: kasir / kasir123");
        JLabel lInfo2 = new JLabel("• Barista: barista / barista123");
        JLabel lInfo3 = new JLabel("• Manager: manager / manager123");
        for (JLabel l : new JLabel[]{lInfo1, lInfo2, lInfo3}) {
            l.setFont(ThemeConfig.FONT_META);
            l.setForeground(Color.WHITE);
        }
        infoBox.add(lInfoTitle);
        infoBox.add(lInfo1);
        infoBox.add(lInfo2);
        infoBox.add(lInfo3);
        brandPanel.add(infoBox, "south, gapy 12");

        // Sisi Kanan: Form Login
        JPanel formPanel = new JPanel(new MigLayout("wrap 1, insets 38 42 32 42, gapy 10, fillx", "[grow, fill]"));
        formPanel.setBackground(ThemeConfig.SURFACE);

        JLabel lblTitle = new JLabel("Masuk Akun");
        lblTitle.setFont(ThemeConfig.FONT_TITLE);
        lblTitle.setForeground(ThemeConfig.TEXT_PRIMARY);

        JLabel lblSub = new JLabel("Silakan masuk menggunakan akun pegawai Kopi Kenangan.");
        lblSub.setFont(ThemeConfig.FONT_SUBTITLE);
        lblSub.setForeground(ThemeConfig.TEXT_SECONDARY);

        formPanel.add(lblTitle);
        formPanel.add(lblSub, "gapy 0 8");

        JLabel lblUser = new JLabel("Username");
        lblUser.setFont(ThemeConfig.FONT_META_BOLD);
        lblUser.setForeground(ThemeConfig.TEXT_SECONDARY);
        txtUsername = new JTextField("kasir");
        txtUsername.setPreferredSize(new Dimension(200, 40));
        txtUsername.putClientProperty(FlatClientProperties.PLACEHOLDER_TEXT, "Masukkan username");

        JLabel lblPass = new JLabel("Password");
        lblPass.setFont(ThemeConfig.FONT_META_BOLD);
        lblPass.setForeground(ThemeConfig.TEXT_SECONDARY);
        txtPassword = new JPasswordField("kasir123");
        txtPassword.setPreferredSize(new Dimension(200, 40));
        txtPassword.putClientProperty(FlatClientProperties.PLACEHOLDER_TEXT, "Masukkan password");
        txtPassword.addActionListener(e -> submitLogin());

        chkPreviewAllSidebar = new JCheckBox("Tampilkan seluruh menu sidebar di Frame Utama (Preview Kelompok)");
        chkPreviewAllSidebar.setSelected(MainFrame.SHOW_ALL_SIDEBAR_PREVIEW);
        chkPreviewAllSidebar.setFont(ThemeConfig.FONT_META);
        chkPreviewAllSidebar.setForeground(ThemeConfig.TEXT_SECONDARY);
        chkPreviewAllSidebar.setOpaque(false);

        lblError = new JLabel(" ");
        lblError.setFont(ThemeConfig.FONT_META_BOLD);
        lblError.setForeground(ThemeConfig.DANGER);

        btnLogin = ThemeConfig.createPrimaryCobaltButton("Masuk Sekarang", 10);
        btnLogin.setPreferredSize(new Dimension(200, 42));
        btnLogin.addActionListener(e -> submitLogin());

        JLabel lblQuick = new JLabel("Demo Quick Login (1 Klik)");
        lblQuick.setFont(ThemeConfig.FONT_META_BOLD);
        lblQuick.setForeground(ThemeConfig.TEXT_SECONDARY);

        JPanel quickRow = new JPanel(new MigLayout("insets 0, gap 8, fillx", "[grow, fill][grow, fill][grow, fill]"));
        quickRow.setOpaque(false);

        JButton qKasir = ThemeConfig.createOutlineButton("Kasir", 8);
        qKasir.addActionListener(e -> quickLogin(Role.KASIR));
        JButton qBarista = ThemeConfig.createOutlineButton("Barista", 8);
        qBarista.addActionListener(e -> quickLogin(Role.BARISTA));
        JButton qManager = ThemeConfig.createOutlineButton("Manager", 8);
        qManager.addActionListener(e -> quickLogin(Role.MANAGER));

        quickRow.add(qKasir);
        quickRow.add(qBarista);
        quickRow.add(qManager);

        formPanel.add(lblUser);
        formPanel.add(txtUsername);
        formPanel.add(lblPass, "gapy 4");
        formPanel.add(txtPassword);
        formPanel.add(chkPreviewAllSidebar, "gapy 4");
        formPanel.add(lblError);
        formPanel.add(btnLogin, "height 42!");
        formPanel.add(lblQuick, "gapy 10");
        formPanel.add(quickRow);

        root.add(brandPanel, "grow");
        root.add(formPanel, "grow");
        setContentPane(root);
    }

    private void submitLogin() {
        lblError.setText(" ");
        btnLogin.setEnabled(false);
        btnLogin.setText("Memverifikasi...");

        MainFrame.SHOW_ALL_SIDEBAR_PREVIEW = chkPreviewAllSidebar.isSelected();
        AppConfig.SHOW_ALL_SIDEBAR_PREVIEW = chkPreviewAllSidebar.isSelected();

        authController.login(
                txtUsername.getText(),
                new String(txtPassword.getPassword()),
                user -> openMainFrame(),
                err -> {
                    lblError.setText(err);
                    btnLogin.setEnabled(true);
                    btnLogin.setText("Masuk Sekarang");
                });
    }

    private void quickLogin(Role role) {
        MainFrame.SHOW_ALL_SIDEBAR_PREVIEW = chkPreviewAllSidebar.isSelected();
        AppConfig.SHOW_ALL_SIDEBAR_PREVIEW = chkPreviewAllSidebar.isSelected();
        UserSession.switchPreviewRole(role);
        openMainFrame();
    }

    private void openMainFrame() {
        MainFrame frame = new MainFrame();
        frame.setVisible(true);
        dispose();
    }
}
