package view.manager;

import com.formdev.flatlaf.FlatClientProperties;
import common.theme.ThemeConfig;
import controller.manager.ManagerController;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.util.Objects;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.border.EmptyBorder;

/**
 * Kelas dasar abstrak untuk seluruh panel pada Modul Manager.
 * Mendefinisikan kontrak seragam {@link #refreshData()} dan {@link #applyResponsiveBreakpoint(int)}
 * sehingga memenuhi Liskov Substitution Principle (LSP) dan menghilangkan duplikasi helper UI.
 */
public abstract class BaseManagerPanel extends JPanel {

    protected final ManagerController controller;
    protected JLabel lblTitle;

    protected BaseManagerPanel() {
        this(new ManagerController());
    }

    protected BaseManagerPanel(ManagerController controller) {
        this.controller = Objects.requireNonNull(controller, "controller tidak boleh null");
    }

    /**
     * Memuat ulang data utama panel secara asinkron.
     */
    public abstract void refreshData();

    /**
     * Menyesuaikan ukuran tipografi dan padding panel berdasarkan lebar jendela.
     */
    public abstract void applyResponsiveBreakpoint(int windowWidth);

    protected void applyStandardResponsiveLayout(int windowWidth) {
        if (lblTitle != null) {
            lblTitle.setFont(windowWidth < 850 ? ThemeConfig.FONT_TITLE_COMPACT : ThemeConfig.FONT_TITLE);
        }
        setBorder(windowWidth < 850 ? new EmptyBorder(14, 16, 14, 16) : new EmptyBorder(20, 24, 20, 24));
    }

    protected JButton createDangerButton(String text, int radius, JButton referenceButton) {
        Color normalBg = new Color(220, 38, 38);
        Color hoverBg = new Color(185, 28, 28);
        JButton btn = new JButton(text) {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(getModel().isRollover() ? hoverBg : normalBg);
                g2.fillRoundRect(0, 0, getWidth(), getHeight(), radius, radius);
                g2.dispose();
                super.paintComponent(g);
            }
        };
        btn.setForeground(Color.WHITE);
        btn.setFocusPainted(false);
        btn.setBorderPainted(false);
        btn.setContentAreaFilled(false);
        btn.setOpaque(false);
        btn.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        if (referenceButton != null) {
            btn.setFont(referenceButton.getFont());
            btn.setMargin(referenceButton.getMargin());
            btn.putClientProperty(FlatClientProperties.STYLE, referenceButton.getClientProperty(FlatClientProperties.STYLE));
            Dimension refPref = referenceButton.getPreferredSize();
            if (refPref != null && refPref.height > 0) {
                btn.setPreferredSize(new Dimension(Math.max(refPref.width, btn.getPreferredSize().width), refPref.height));
            }
        }
        return btn;
    }
}
