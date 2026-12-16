package view.kasir;

import common.theme.ThemeConfig;
import java.awt.Color;
import java.awt.LayoutManager;
import java.awt.Window;
import javax.swing.JDialog;
import javax.swing.JLabel;

public abstract class BaseKasirDialog extends JDialog {
    protected BaseKasirDialog(Window owner, String title) {
        this(owner, title, ThemeConfig.BG_CANVAS);
    }

    protected BaseKasirDialog(Window owner, String title, Color backgroundColor) {
        super(owner, title, ModalityType.APPLICATION_MODAL);
        setDefaultCloseOperation(DISPOSE_ON_CLOSE);
        setResizable(false);
        getContentPane().setBackground(backgroundColor != null ? backgroundColor : ThemeConfig.BG_CANVAS);
    }

    protected final void configureDialogLayout(LayoutManager layoutManager) {
        setLayout(layoutManager);
    }

    protected final void buildDialogUI(Window owner) {
        initDialogContent();
        pack();
        setLocationRelativeTo(owner);
    }

    protected abstract void initDialogContent();

    protected JLabel createSectionLabel(String text) {
        JLabel label = new JLabel(text);
        label.setFont(ThemeConfig.FONT_META_BOLD);
        label.setForeground(ThemeConfig.TEXT_SECONDARY);
        return label;
    }
}
