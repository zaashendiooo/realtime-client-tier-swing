package view.manager;

import com.formdev.flatlaf.FlatClientProperties;
import common.layout.ResponsiveBreakpoints;
import common.layout.ResponsiveBreakpoints.BreakpointCategory;
import common.theme.ThemeConfig;
import controller.manager.ManagerController;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.awt.RenderingHints;
import java.util.Objects;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.Scrollable;
import javax.swing.border.EmptyBorder;

/**
 * Kelas dasar abstrak untuk seluruh panel pada Modul Manager.
 * Mendefinisikan kontrak seragam {@link #refreshData()} dan {@link #applyResponsiveBreakpoint(int)}
 * sehingga memenuhi Liskov Substitution Principle (LSP) dan menghilangkan duplikasi helper UI.
 */
public abstract class BaseManagerPanel extends JPanel {

    protected final ManagerController controller;
    protected JLabel lblTitle;
    protected BreakpointCategory lastBreakpoint;
    protected int lastWidth = -1;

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
     * Menyesuaikan tipografi, padding, dan susunan layout panel berdasarkan kategori breakpoint
     * pada {@link ResponsiveBreakpoints}. Perubahan layout hanya dieksekusi saat kategori berubah.
     */
    public void applyResponsiveBreakpoint(int windowWidth) {
        int safeWidth = Math.max(0, windowWidth);
        BreakpointCategory category = ResponsiveBreakpoints.getCategory(safeWidth);
        if (category == lastBreakpoint) {
            lastWidth = safeWidth;
            return;
        }
        lastBreakpoint = category;
        lastWidth = safeWidth;
        applyStandardResponsiveLayout(safeWidth);
        onBreakpointChanged(category, safeWidth);
        revalidate();
        repaint();
    }

    /**
     * Hook bagi panel turunan untuk menyusun ulang layout sesuai kategori breakpoint aktif.
     */
    protected abstract void onBreakpointChanged(BreakpointCategory category, int windowWidth);

    protected void applyStandardResponsiveLayout(int windowWidth) {
        BreakpointCategory category = ResponsiveBreakpoints.getCategory(Math.max(0, windowWidth));
        if (lblTitle != null) {
            lblTitle.setFont(isIntermediateOrSmaller(category)
                    ? ThemeConfig.FONT_TITLE_COMPACT
                    : ThemeConfig.FONT_TITLE);
        }
        switch (category) {
            case COMPACT:
                setBorder(new EmptyBorder(12, 12, 12, 12));
                break;
            case SPLIT:
                setBorder(new EmptyBorder(14, 16, 14, 16));
                break;
            case INTERMEDIATE:
                setBorder(new EmptyBorder(16, 18, 16, 18));
                break;
            default:
                setBorder(new EmptyBorder(20, 24, 20, 24));
                break;
        }
    }

    protected boolean isCompact(BreakpointCategory category) {
        return category == BreakpointCategory.COMPACT;
    }

    protected boolean isSplitOrSmaller(BreakpointCategory category) {
        return category == BreakpointCategory.COMPACT || category == BreakpointCategory.SPLIT;
    }

    protected boolean isIntermediateOrSmaller(BreakpointCategory category) {
        return isSplitOrSmaller(category) || category == BreakpointCategory.INTERMEDIATE;
    }

    protected boolean isDesktopWide(BreakpointCategory category) {
        return !isIntermediateOrSmaller(category);
    }

    protected BreakpointCategory getLastBreakpoint() {
        return lastBreakpoint;
    }

    /**
     * Panel kontainer yang mengikuti lebar viewport dan opsional mengikuti tinggi viewport
     * sehingga konten bertumpuk vertikal pada layar sempit dapat di-scroll tanpa terpotong.
     */
    protected static class ScrollableContentPanel extends JPanel implements Scrollable {
        private boolean trackViewportHeight = true;

        public ScrollableContentPanel() {
            setOpaque(false);
        }

        public void setTrackViewportHeight(boolean trackViewportHeight) {
            this.trackViewportHeight = trackViewportHeight;
        }

        @Override
        public Dimension getPreferredScrollableViewportSize() {
            return getPreferredSize();
        }

        @Override
        public int getScrollableUnitIncrement(Rectangle visibleRect, int orientation, int direction) {
            return 16;
        }

        @Override
        public int getScrollableBlockIncrement(Rectangle visibleRect, int orientation, int direction) {
            return 64;
        }

        @Override
        public boolean getScrollableTracksViewportWidth() {
            return true;
        }

        @Override
        public boolean getScrollableTracksViewportHeight() {
            return trackViewportHeight;
        }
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
