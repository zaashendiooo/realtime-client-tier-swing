package common.theme;

import com.formdev.flatlaf.FlatLightLaf;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Component;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GraphicsEnvironment;
import java.awt.Insets;
import java.awt.RenderingHints;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.geom.Arc2D;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Line2D;
import java.awt.geom.Path2D;
import java.awt.geom.RoundRectangle2D;
import java.text.NumberFormat;
import java.util.Arrays;
import java.util.Locale;
import javax.swing.Icon;
import javax.swing.JButton;
import javax.swing.UIManager;
import javax.swing.border.EmptyBorder;

/**
 * Design System terpusat ComPOS (Kopi Kenangan) dengan palet Sand, Terracotta, & Cobalt.
 * Mengatur warna, tipografi (Inter -> Segoe UI -> SansSerif), Look & Feel FlatLaf,
 * formatter Rupiah, serta ikon vektor Java2D agar tampilan tetap tajam di semua resolusi.
 */
public final class ThemeConfig {

    private ThemeConfig() {
    }

    // ==================== PALET WARNA: SAND, TERRACOTTA, & COBALT ====================
    public static final Color BG_CANVAS = new Color(0xFA, 0xF8, 0xF5);          // #FAF8F5
    public static final Color SURFACE = new Color(0xFF, 0xFF, 0xFF);            // #FFFFFF
    public static final Color PRIMARY_SAND = new Color(0xDF, 0xBF, 0xA0);       // #DFBFA0
    public static final Color PRIMARY_SAND_TINT = new Color(0xF4, 0xEC, 0xE4);  // #F4ECE4
    public static final Color PRIMARY_SAND_HOVER = new Color(0xF8, 0xF2, 0xEC); // #F8F2EC
    public static final Color SECONDARY_TERRA = new Color(0x7A, 0x3E, 0x26);    // #7A3E26
    public static final Color SECONDARY_TERRA_DARK = new Color(0x61, 0x30, 0x1D);
    public static final Color ACCENT_COBALT = new Color(0x0C, 0x45, 0xB0);      // #0C45B0
    public static final Color ACCENT_COBALT_DARK = new Color(0x09, 0x36, 0x8A);
    public static final Color ACCENT_COBALT_SOFT = new Color(0xEA, 0xF0, 0xFC);

    public static final Color TEXT_PRIMARY = new Color(0x1E, 0x1B, 0x18);       // #1E1B18
    public static final Color TEXT_SECONDARY = new Color(0x6E, 0x65, 0x5F);     // #6E655F
    public static final Color BORDER_SOFT = new Color(0xE6, 0xDD, 0xD3);        // #E6DDD3
    public static final Color DISABLED_BG = new Color(0xD1, 0xD5, 0xDB);        // #D1D5DB
    public static final Color DISABLED_TEXT = new Color(0x9C, 0xA3, 0xAF);      // #9CA3AF

    public static final Color SUCCESS = new Color(0x1E, 0x7E, 0x34);            // #1E7E34
    public static final Color SUCCESS_SOFT = new Color(0xE8, 0xF5, 0xEB);
    public static final Color WARNING = new Color(0xD9, 0x77, 0x06);            // #D97706
    public static final Color WARNING_SOFT = new Color(0xFE, 0xF3, 0xC7);
    public static final Color DANGER = new Color(0xDC, 0x26, 0x26);             // #DC2626
    public static final Color DANGER_SOFT = new Color(0xFE, 0xE2, 0xE2);

    // ==================== TIPOGRAFI (Inter -> Segoe UI -> SansSerif) ====================
    public static final String FONT_FAMILY = resolveFontFamily();

    public static final Font FONT_TITLE = fontBold(24);
    public static final Font FONT_TITLE_COMPACT = fontBold(20);
    public static final Font FONT_SUBTITLE = fontPlain(13);
    public static final Font FONT_SECTION = fontBold(16);
    public static final Font FONT_MENU_NAME = fontBold(14);
    public static final Font FONT_PRICE = fontBold(15);
    public static final Font FONT_TOTAL = fontBold(18);
    public static final Font FONT_BUTTON = fontBold(13);
    public static final Font FONT_BODY = fontPlain(13);
    public static final Font FONT_BODY_BOLD = fontBold(13);
    public static final Font FONT_META = fontPlain(11);
    public static final Font FONT_META_BOLD = fontBold(11);
    public static final Font FONT_MONO = new Font(Font.MONOSPACED, Font.PLAIN, 12);

    private static final Locale LOCALE_ID = Locale.forLanguageTag("id-ID");

    private static String resolveFontFamily() {
        try {
            String[] available = GraphicsEnvironment.getLocalGraphicsEnvironment().getAvailableFontFamilyNames();
            if (Arrays.stream(available).anyMatch(f -> f.equalsIgnoreCase("Inter"))) {
                return "Inter";
            }
            if (Arrays.stream(available).anyMatch(f -> f.equalsIgnoreCase("Segoe UI"))) {
                return "Segoe UI";
            }
        } catch (Exception ignored) {
            // Fallback ke SansSerif apabila environment headless / font enumeration gagal
        }
        return Font.SANS_SERIF;
    }

    public static Font fontPlain(int size) {
        return new Font(FONT_FAMILY, Font.PLAIN, size);
    }

    public static Font fontBold(int size) {
        return new Font(FONT_FAMILY, Font.BOLD, size);
    }

    /**
     * Menginisialisasi FlatLightLaf beserta token UIManager standar yang aman.
     */
    public static void setupLookAndFeel() {
        FlatLightLaf.setup();
        UIManager.put("defaultFont", FONT_BODY);
        UIManager.put("Panel.background", BG_CANVAS);
        UIManager.put("Button.arc", 10);
        UIManager.put("Component.arc", 10);
        UIManager.put("TextComponent.arc", 10);
        UIManager.put("ScrollBar.thumbArc", 999);
        UIManager.put("ScrollBar.width", 10);
        UIManager.put("ScrollBar.thumb", new Color(0xD3, 0xC8, 0xBC));
        UIManager.put("ScrollBar.track", BG_CANVAS);
        UIManager.put("Component.focusColor", ACCENT_COBALT);
        UIManager.put("Component.focusedBorderColor", ACCENT_COBALT);
        UIManager.put("Table.rowHeight", 42);
        UIManager.put("Table.showVerticalLines", false);
        UIManager.put("Table.showHorizontalLines", true);
        UIManager.put("Table.gridColor", BORDER_SOFT);
        UIManager.put("TableHeader.background", BG_CANVAS);
        UIManager.put("TableHeader.foreground", TEXT_SECONDARY);
        UIManager.put("TableHeader.font", FONT_META_BOLD);
    }

    /**
     * Format nominal rupiah dengan pemisah ribuan titik, misal: Rp 18.000
     */
    public static String formatRupiah(long nominal) {
        NumberFormat nf = NumberFormat.getIntegerInstance(LOCALE_ID);
        if (nominal < 0) {
            return "-Rp " + nf.format(Math.abs(nominal));
        }
        return "Rp " + nf.format(nominal);
    }

    /**
     * Factory tombol rounded modern dengan dukungan warna aktif, hover, dan disabled.
     */
    public static JButton createRoundedButton(
            String text,
            Color bg,
            Color hoverBg,
            Color fg,
            Color borderColor,
            int radius) {
        return new RoundedButton(text, bg, hoverBg, fg, borderColor, radius);
    }

    public static JButton createPrimaryCobaltButton(String text, int radius) {
        return createRoundedButton(text, ACCENT_COBALT, ACCENT_COBALT_DARK, Color.WHITE, null, radius);
    }

    public static JButton createTerracottaButton(String text, int radius) {
        return createRoundedButton(text, SECONDARY_TERRA, SECONDARY_TERRA_DARK, Color.WHITE, null, radius);
    }

    public static JButton createOutlineButton(String text, int radius) {
        return createRoundedButton(text, SURFACE, PRIMARY_SAND_HOVER, TEXT_PRIMARY, BORDER_SOFT, radius);
    }

    /**
     * Tombol kustom anti-aliased dengan latar rounded dan state hover/disabled yang konsisten.
     */
    public static class RoundedButton extends JButton {
        private Color baseBg;
        private Color hoverBg;
        private Color baseFg;
        private Color borderColor;
        private int radius;
        private boolean hovered = false;

        public RoundedButton(String text, Color baseBg, Color hoverBg, Color baseFg, Color borderColor, int radius) {
            super(text);
            this.baseBg = baseBg;
            this.hoverBg = hoverBg;
            this.baseFg = baseFg;
            this.borderColor = borderColor;
            this.radius = radius;

            setFont(FONT_BUTTON);
            setForeground(baseFg);
            setContentAreaFilled(false);
            setBorderPainted(false);
            setFocusPainted(false);
            setOpaque(false);
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            setBorder(new EmptyBorder(8, 14, 8, 14));

            addMouseListener(new MouseAdapter() {
                @Override
                public void mouseEntered(MouseEvent e) {
                    if (isEnabled()) {
                        hovered = true;
                        repaint();
                    }
                }

                @Override
                public void mouseExited(MouseEvent e) {
                    hovered = false;
                    repaint();
                }
            });
        }

        public void setColors(Color baseBg, Color hoverBg, Color baseFg, Color borderColor) {
            this.baseBg = baseBg;
            this.hoverBg = hoverBg;
            this.baseFg = baseFg;
            this.borderColor = borderColor;
            setForeground(baseFg);
            repaint();
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            try {
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
                int w = getWidth();
                int h = getHeight();
                double maxArc = Math.max(0, Math.min(w - 1.0, h - 1.0));
                double arc = Math.max(0, Math.min(radius, maxArc));

                Color fill;
                Color textCol;
                if (!isEnabled()) {
                    fill = DISABLED_BG;
                    textCol = DISABLED_TEXT;
                } else if (hovered || getModel().isPressed()) {
                    fill = hoverBg != null ? hoverBg : baseBg;
                    textCol = baseFg;
                } else {
                    fill = baseBg;
                    textCol = baseFg;
                }

                g2.setColor(fill);
                g2.fill(new RoundRectangle2D.Double(0, 0, w - 1.0, h - 1.0, arc, arc));

                if (borderColor != null && isEnabled()) {
                    g2.setColor(borderColor);
                    g2.setStroke(new BasicStroke(1.0f));
                    g2.draw(new RoundRectangle2D.Double(0.5, 0.5, w - 1.5, h - 1.5, arc, arc));
                }

                if (!textCol.equals(getForeground())) {
                    super.setForeground(textCol);
                }
            } finally {
                g2.dispose();
            }
            super.paintComponent(g);
        }

        @Override
        public Dimension getPreferredSize() {
            Dimension d = super.getPreferredSize();
            Insets in = getInsets();
            FontMetrics fm = getFontMetrics(getFont());
            int minW = fm.stringWidth(getText()) + in.left + in.right + (getIcon() != null ? getIcon().getIconWidth() + 8 : 0);
            return new Dimension(Math.max(d.width, minW), Math.max(d.height, 36));
        }
    }

    // ==================== IKON VEKTOR JAVA2D ====================

    public enum IconKind {
        BRAND_COFFEE,
        TERMINAL,
        TRANSAKSI,
        BARISTA_QUEUE,
        STOCK,
        DASHBOARD,
        MENU_MASTER,
        REPORT,
        USERS,
        SEARCH,
        CART,
        LOGOUT,
        CAT_COFFEE,
        CAT_NON_COFFEE,
        CAT_FREEZY,
        CAT_FOOD
    }

    public static Icon createVectorIcon(IconKind kind, int size, Color color) {
        return new VectorIcon(kind, size, color);
    }

    public static Icon createCategoryArtIcon(String kategori, int size) {
        if ("Coffee".equalsIgnoreCase(kategori)) {
            return new VectorIcon(IconKind.CAT_COFFEE, size, SECONDARY_TERRA);
        }
        if ("Non-Coffee".equalsIgnoreCase(kategori)) {
            return new VectorIcon(IconKind.CAT_NON_COFFEE, size, new Color(0x2F, 0x6F, 0x4E));
        }
        if ("Freezy".equalsIgnoreCase(kategori)) {
            return new VectorIcon(IconKind.CAT_FREEZY, size, ACCENT_COBALT);
        }
        return new VectorIcon(IconKind.CAT_FOOD, size, new Color(0x9A, 0x5B, 0x25));
    }

    private static final class VectorIcon implements Icon {
        private final IconKind kind;
        private final int size;
        private final Color color;

        private VectorIcon(IconKind kind, int size, Color color) {
            this.kind = kind;
            this.size = size;
            this.color = color;
        }

        @Override
        public int getIconWidth() {
            return size;
        }

        @Override
        public int getIconHeight() {
            return size;
        }

        @Override
        public void paintIcon(Component c, Graphics g, int x, int y) {
            Graphics2D g2 = (Graphics2D) g.create();
            try {
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.translate(x, y);
                g2.setColor(color);
                float strokeW = Math.max(1.4f, size / 12.0f);
                g2.setStroke(new BasicStroke(strokeW, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                double s = size;

                switch (kind) {
                    case BRAND_COFFEE:
                    case CAT_COFFEE:
                        // Gelas kopi + uap hangat
                        g2.draw(new RoundRectangle2D.Double(s * 0.22, s * 0.34, s * 0.48, s * 0.46, s * 0.14, s * 0.14));
                        g2.draw(new Arc2D.Double(s * 0.65, s * 0.41, s * 0.18, s * 0.24, -90, 180, Arc2D.OPEN));
                        g2.draw(new Line2D.Double(s * 0.16, s * 0.84, s * 0.74, s * 0.84));
                        g2.draw(new Line2D.Double(s * 0.36, s * 0.16, s * 0.36, s * 0.25));
                        g2.draw(new Line2D.Double(s * 0.50, s * 0.12, s * 0.50, s * 0.25));
                        break;
                    case CAT_NON_COFFEE:
                        // Gelas iced matcha/tea dengan sedotan
                        g2.draw(new RoundRectangle2D.Double(s * 0.26, s * 0.32, s * 0.48, s * 0.52, s * 0.12, s * 0.12));
                        g2.draw(new Line2D.Double(s * 0.24, s * 0.32, s * 0.76, s * 0.32));
                        g2.draw(new Line2D.Double(s * 0.56, s * 0.14, s * 0.48, s * 0.55));
                        g2.draw(new Ellipse2D.Double(s * 0.38, s * 0.52, s * 0.22, s * 0.20));
                        break;
                    case CAT_FREEZY:
                        // Cup dome lid dengan whip cream
                        g2.draw(new Arc2D.Double(s * 0.26, s * 0.20, s * 0.48, s * 0.34, 0, 180, Arc2D.OPEN));
                        g2.draw(new RoundRectangle2D.Double(s * 0.24, s * 0.37, s * 0.52, s * 0.48, s * 0.14, s * 0.14));
                        g2.draw(new Line2D.Double(s * 0.56, s * 0.10, s * 0.50, s * 0.37));
                        g2.draw(new Line2D.Double(s * 0.36, s * 0.56, s * 0.64, s * 0.56));
                        break;
                    case CAT_FOOD:
                        // Croissant / piring saji
                        g2.draw(new Arc2D.Double(s * 0.18, s * 0.32, s * 0.64, s * 0.44, 0, 180, Arc2D.CHORD));
                        g2.draw(new Line2D.Double(s * 0.14, s * 0.66, s * 0.86, s * 0.66));
                        g2.draw(new Line2D.Double(s * 0.50, s * 0.24, s * 0.50, s * 0.32));
                        break;
                    case TERMINAL:
                        g2.draw(new RoundRectangle2D.Double(s * 0.14, s * 0.18, s * 0.72, s * 0.52, s * 0.10, s * 0.10));
                        g2.draw(new Line2D.Double(s * 0.36, s * 0.82, s * 0.64, s * 0.82));
                        g2.draw(new Line2D.Double(s * 0.50, s * 0.70, s * 0.50, s * 0.82));
                        break;
                    case TRANSAKSI:
                        g2.draw(new RoundRectangle2D.Double(s * 0.22, s * 0.14, s * 0.56, s * 0.72, s * 0.10, s * 0.10));
                        g2.draw(new Line2D.Double(s * 0.34, s * 0.34, s * 0.66, s * 0.34));
                        g2.draw(new Line2D.Double(s * 0.34, s * 0.50, s * 0.66, s * 0.50));
                        g2.draw(new Line2D.Double(s * 0.34, s * 0.66, s * 0.54, s * 0.66));
                        break;
                    case BARISTA_QUEUE:
                        g2.draw(new CircleShape(s * 0.50, s * 0.50, s * 0.34).ellipse());
                        g2.draw(new Line2D.Double(s * 0.50, s * 0.30, s * 0.50, s * 0.52));
                        g2.draw(new Line2D.Double(s * 0.50, s * 0.52, s * 0.66, s * 0.60));
                        break;
                    case STOCK:
                        g2.draw(new RoundRectangle2D.Double(s * 0.18, s * 0.22, s * 0.64, s * 0.56, s * 0.10, s * 0.10));
                        g2.draw(new Line2D.Double(s * 0.18, s * 0.42, s * 0.82, s * 0.42));
                        g2.draw(new Line2D.Double(s * 0.40, s * 0.58, s * 0.60, s * 0.58));
                        break;
                    case DASHBOARD:
                        g2.draw(new RoundRectangle2D.Double(s * 0.16, s * 0.16, s * 0.28, s * 0.28, s * 0.06, s * 0.06));
                        g2.draw(new RoundRectangle2D.Double(s * 0.56, s * 0.16, s * 0.28, s * 0.28, s * 0.06, s * 0.06));
                        g2.draw(new RoundRectangle2D.Double(s * 0.16, s * 0.56, s * 0.28, s * 0.28, s * 0.06, s * 0.06));
                        g2.draw(new RoundRectangle2D.Double(s * 0.56, s * 0.56, s * 0.28, s * 0.28, s * 0.06, s * 0.06));
                        break;
                    case MENU_MASTER:
                        g2.draw(new Line2D.Double(s * 0.22, s * 0.30, s * 0.78, s * 0.30));
                        g2.draw(new Line2D.Double(s * 0.22, s * 0.50, s * 0.78, s * 0.50));
                        g2.draw(new Line2D.Double(s * 0.22, s * 0.70, s * 0.78, s * 0.70));
                        break;
                    case REPORT:
                        g2.draw(new Line2D.Double(s * 0.18, s * 0.80, s * 0.82, s * 0.80));
                        g2.draw(new Line2D.Double(s * 0.28, s * 0.78, s * 0.28, s * 0.52));
                        g2.draw(new Line2D.Double(s * 0.50, s * 0.78, s * 0.50, s * 0.30));
                        g2.draw(new Line2D.Double(s * 0.72, s * 0.78, s * 0.72, s * 0.42));
                        break;
                    case USERS:
                        g2.draw(new Ellipse2D.Double(s * 0.34, s * 0.20, s * 0.32, s * 0.32));
                        g2.draw(new Arc2D.Double(s * 0.20, s * 0.56, s * 0.60, s * 0.38, 0, 180, Arc2D.OPEN));
                        break;
                    case SEARCH:
                        g2.draw(new Ellipse2D.Double(s * 0.18, s * 0.18, s * 0.48, s * 0.48));
                        g2.draw(new Line2D.Double(s * 0.60, s * 0.60, s * 0.84, s * 0.84));
                        break;
                    case CART:
                        Path2D path = new Path2D.Double();
                        path.moveTo(s * 0.12, s * 0.22);
                        path.lineTo(s * 0.26, s * 0.22);
                        path.lineTo(s * 0.36, s * 0.64);
                        path.lineTo(s * 0.78, s * 0.64);
                        path.lineTo(s * 0.86, s * 0.34);
                        path.lineTo(s * 0.30, s * 0.34);
                        g2.draw(path);
                        g2.fill(new Ellipse2D.Double(s * 0.36, s * 0.74, s * 0.11, s * 0.11));
                        g2.fill(new Ellipse2D.Double(s * 0.68, s * 0.74, s * 0.11, s * 0.11));
                        break;
                    case LOGOUT:
                        Path2D door = new Path2D.Double();
                        door.moveTo(s * 0.46, s * 0.18);
                        door.lineTo(s * 0.20, s * 0.18);
                        door.lineTo(s * 0.20, s * 0.82);
                        door.lineTo(s * 0.46, s * 0.82);
                        g2.draw(door);
                        g2.draw(new Line2D.Double(s * 0.42, s * 0.50, s * 0.84, s * 0.50));
                        g2.draw(new Line2D.Double(s * 0.68, s * 0.34, s * 0.84, s * 0.50));
                        g2.draw(new Line2D.Double(s * 0.68, s * 0.66, s * 0.84, s * 0.50));
                        break;
                }
            } finally {
                g2.dispose();
            }
        }
    }

    private static final class CircleShape {
        private final double cx;
        private final double cy;
        private final double r;

        private CircleShape(double cx, double cy, double r) {
            this.cx = cx;
            this.cy = cy;
            this.r = r;
        }

        private Ellipse2D.Double ellipse() {
            return new Ellipse2D.Double(cx - r, cy - r, r * 2.0, r * 2.0);
        }
    }
}
