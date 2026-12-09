package common.layout;

import java.awt.Container;
import java.awt.Insets;

/**
 * Helper terpusat berisi 6 threshold breakpoint responsif berbasis lebar area dalam jendela
 * ({@code innerWidth = frame.getWidth() - insets.left - insets.right}), mengikuti pola
 * {@code ComponentAdapter} + {@code rebuildLayout(int innerWidth)} pada materi perkuliahan UI Swing.
 *
 * <pre>
 *   &lt;= 576 px       : COMPACT        (Compact View)
 *   577 - 768 px    : SPLIT          (Split View)
 *   769 - 992 px    : INTERMEDIATE   (Intermediate View)
 *   993 - 1200 px   : DESKTOP_SMALL  (Desktop Small)
 *   1201 - 1400 px  : DESKTOP_STANDARD (Desktop Standard)
 *   &gt; 1400 px       : DESKTOP_LARGE  (Desktop Large)
 * </pre>
 */
public final class ResponsiveBreakpoints {

    /** Batas atas mode Compact View (misal layar sempit / mobile split). */
    public static final int COMPACT_VIEW_MAX = 576;

    /** Batas atas mode Split View (separuh layar desktop). */
    public static final int SPLIT_VIEW_MAX = 768;

    /** Batas atas mode Intermediate View (jendela sedang). */
    public static final int INTERMEDIATE_VIEW_MAX = 992;

    /** Batas atas mode Desktop Small. */
    public static final int DESKTOP_SMALL_MAX = 1200;

    /** Batas atas mode Desktop Standard (1280x720 / 1366x768). */
    public static final int DESKTOP_STANDARD_MAX = 1400;

    public enum BreakpointCategory {
        COMPACT("Compact View"),
        SPLIT("Split View"),
        INTERMEDIATE("Intermediate View"),
        DESKTOP_SMALL("Desktop Small"),
        DESKTOP_STANDARD("Desktop Standard"),
        DESKTOP_LARGE("Desktop Large");

        private final String label;

        BreakpointCategory(String label) {
            this.label = label;
        }

        public String getLabel() {
            return label;
        }
    }

    private ResponsiveBreakpoints() {
    }

    /**
     * Menghitung lebar efektif dalam container ({@code width - insets.left - insets.right}).
     */
    public static int computeInnerWidth(Container container) {
        if (container == null) {
            return 1280;
        }
        int width = container.getWidth();
        Insets insets = container.getInsets();
        if (insets != null) {
            width -= (insets.left + insets.right);
        }
        return Math.max(0, width);
    }

    /**
     * Mengelompokkan {@code innerWidth} ke salah satu dari 6 kategori breakpoint standar.
     */
    public static BreakpointCategory getCategory(int innerWidth) {
        if (innerWidth <= COMPACT_VIEW_MAX) {
            return BreakpointCategory.COMPACT;
        }
        if (innerWidth <= SPLIT_VIEW_MAX) {
            return BreakpointCategory.SPLIT;
        }
        if (innerWidth <= INTERMEDIATE_VIEW_MAX) {
            return BreakpointCategory.INTERMEDIATE;
        }
        if (innerWidth <= DESKTOP_SMALL_MAX) {
            return BreakpointCategory.DESKTOP_SMALL;
        }
        if (innerWidth <= DESKTOP_STANDARD_MAX) {
            return BreakpointCategory.DESKTOP_STANDARD;
        }
        return BreakpointCategory.DESKTOP_LARGE;
    }

    public static String getCategoryLabel(int innerWidth) {
        return getCategory(innerWidth).getLabel();
    }
}
