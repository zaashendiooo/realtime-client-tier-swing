package view.auth;

import com.formdev.flatlaf.FlatClientProperties;
import common.config.AppConfig;
import common.theme.RoundedPanel;
import common.theme.ThemeConfig;
import controller.auth.AuthController;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FlowLayout;
import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JTextField;
import net.miginfocom.swing.MigLayout;
import view.MainFrame;

/**
 * Form Login 3-Tier ComPOS Kopi Kenangan.
 * Autentikasi melalui AuthController (LoginWorker) dan mengarahkan langsung ke
 * halaman utama sesuai peran pengguna (Kasir / Barista / Manager) dengan RBAC ketat.
 */
public class LoginFrame extends JFrame {

    private final AuthController authController;

    private JTextField txtUsername;
    private JPasswordField txtPassword;
    private JLabel lblError;
    private JButton btnLogin;

    public LoginFrame() {
        this.authController = new AuthController();
        setTitle("ComPOS • Masuk ke Sistem — Kopi Kenangan");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setMinimumSize(new Dimension(820, 500));
        setSize(880, 540);
        setLocationRelativeTo(null);

        initComponents();
    }

    private void initComponents() {
        JPanel root = new JPanel(new MigLayout("insets 0, gap 0, fill", "[42%, fill][58%, fill]", "[grow, fill]"));
        root.setBackground(ThemeConfig.SURFACE);

        // Sisi Kiri: Brand Hero Terracotta
        JPanel brandPanel = new JPanel(new MigLayout("wrap 1, insets 36, gapy 14, fill", "[grow, fill]", "[]16[]20[grow][]"));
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
        brandPanel.add(lblHeroDesc, "top");

        JPanel outletBox = new JPanel(new MigLayout("wrap 1, insets 0, gap 2"));
        outletBox.setOpaque(false);
        JLabel lblOutlet = new JLabel(AppConfig.OUTLET_INFO);
        lblOutlet.setFont(ThemeConfig.FONT_META_BOLD);
        lblOutlet.setForeground(ThemeConfig.PRIMARY_SAND);
        JLabel lblAddr = new JLabel(AppConfig.OUTLET_ADDRESS);
        lblAddr.setFont(ThemeConfig.FONT_META);
        lblAddr.setForeground(new Color(0xE8, 0xD8, 0xC8));
        outletBox.add(lblOutlet);
        outletBox.add(lblAddr);
        brandPanel.add(outletBox, "south");

        // Sisi Kanan: Form Login Bersih
        JPanel formPanel = new JPanel(new MigLayout("wrap 1, insets 44 46 44 46, gapy 10, fillx, aligny center", "[grow, fill]"));
        formPanel.setBackground(ThemeConfig.SURFACE);

        JLabel lblTitle = new JLabel("Masuk Akun");
        lblTitle.setFont(ThemeConfig.FONT_TITLE);
        lblTitle.setForeground(ThemeConfig.TEXT_PRIMARY);

        JLabel lblSub = new JLabel("Silakan masuk menggunakan akun pegawai Kopi Kenangan.");
        lblSub.setFont(ThemeConfig.FONT_SUBTITLE);
        lblSub.setForeground(ThemeConfig.TEXT_SECONDARY);

        formPanel.add(lblTitle);
        formPanel.add(lblSub, "gapy 0 12");

        JLabel lblUser = new JLabel("Username");
        lblUser.setFont(ThemeConfig.FONT_META_BOLD);
        lblUser.setForeground(ThemeConfig.TEXT_SECONDARY);
        txtUsername = new JTextField();
        txtUsername.setPreferredSize(new Dimension(200, 40));
        txtUsername.putClientProperty(FlatClientProperties.PLACEHOLDER_TEXT, "Masukkan username...");
        txtUsername.addActionListener(e -> txtPassword.requestFocusInWindow());

        JLabel lblPass = new JLabel("Password");
        lblPass.setFont(ThemeConfig.FONT_META_BOLD);
        lblPass.setForeground(ThemeConfig.TEXT_SECONDARY);
        txtPassword = new JPasswordField();
        txtPassword.setPreferredSize(new Dimension(200, 40));
        txtPassword.putClientProperty(FlatClientProperties.PLACEHOLDER_TEXT, "Masukkan password...");
        txtPassword.addActionListener(e -> submitLogin());

        lblError = new JLabel(" ");
        lblError.setFont(ThemeConfig.FONT_META_BOLD);
        lblError.setForeground(ThemeConfig.DANGER);

        btnLogin = ThemeConfig.createPrimaryCobaltButton("Masuk Sekarang", 10);
        btnLogin.setPreferredSize(new Dimension(200, 42));
        btnLogin.addActionListener(e -> submitLogin());

        formPanel.add(lblUser);
        formPanel.add(txtUsername);
        formPanel.add(lblPass, "gapy 6");
        formPanel.add(txtPassword);
        formPanel.add(lblError, "gapy 2");
        formPanel.add(btnLogin, "height 42!, gapy 4");

        root.add(brandPanel, "grow");
        root.add(formPanel, "grow");
        setContentPane(root);
    }

    private void submitLogin() {
        lblError.setText(" ");
        btnLogin.setEnabled(false);
        btnLogin.setText("Memverifikasi...");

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

    private void openMainFrame() {
        MainFrame frame = new MainFrame();
        frame.setVisible(true);
        dispose();
    }

    // ==================== GETTERS UNTUK VERIFIKASI OTOMATIS ====================

    public String getUsernameText() {
        return txtUsername != null ? txtUsername.getText() : "";
    }

    public String getPasswordText() {
        return txtPassword != null ? new String(txtPassword.getPassword()) : "";
    }
}
