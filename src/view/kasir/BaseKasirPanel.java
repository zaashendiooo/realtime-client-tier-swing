package view.kasir;

import common.layout.ResponsiveBreakpoints;
import common.layout.ResponsiveBreakpoints.BreakpointCategory;
import common.theme.ThemeConfig;
import javax.swing.JLabel;
import javax.swing.JPanel;

public abstract class BaseKasirPanel extends JPanel implements ResponsiveKasirView, RefreshableKasirView {
    private BreakpointCategory activeBreakpoint;

    protected BaseKasirPanel() {
        setBackground(ThemeConfig.BG_CANVAS);
    }

    public BreakpointCategory getActiveBreakpoint() {
        return activeBreakpoint;
    }

    protected BreakpointCategory updateActiveBreakpoint(int innerWidth) {
        this.activeBreakpoint = ResponsiveBreakpoints.getCategory(Math.max(0, innerWidth));
        return this.activeBreakpoint;
    }

    protected boolean isCompact(BreakpointCategory category) {
        return category == BreakpointCategory.COMPACT;
    }

    protected boolean isSplitOrCompact(BreakpointCategory category) {
        return category == BreakpointCategory.COMPACT || category == BreakpointCategory.SPLIT;
    }

    protected boolean isIntermediateOrSmaller(BreakpointCategory category) {
        return isSplitOrCompact(category) || category == BreakpointCategory.INTERMEDIATE;
    }

    protected void applyResponsiveHeaderTypography(JLabel titleLabel, BreakpointCategory category) {
        if (titleLabel != null) {
            titleLabel.setFont(isIntermediateOrSmaller(category)
                    ? ThemeConfig.FONT_TITLE_COMPACT
                    : ThemeConfig.FONT_TITLE);
        }
    }

    protected void applyResponsiveHeaderTypography(
            JLabel titleLabel,
            JLabel subtitleLabel,
            BreakpointCategory category) {
        applyResponsiveHeaderTypography(titleLabel, category);
        if (subtitleLabel != null) {
            subtitleLabel.setVisible(!isCompact(category));
        }
    }

    public void applyResponsiveBreakpoint(int innerWidth) {
        rebuildLayout(innerWidth);
    }

    @Override
    public abstract void rebuildLayout(int innerWidth);

    @Override
    public abstract void refreshView();
}
