package common.theme;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.LayoutManager;
import java.awt.RenderingHints;
import java.awt.geom.RoundRectangle2D;
import javax.swing.JPanel;

/**
 * Panel kustom dengan sudut membulat (rounded corners) anti-aliased,
 * warna latar belakang, dan garis tepi opsional sesuai Design System ComPOS.
 */
public class RoundedPanel extends JPanel {

    private int cornerRadius;
    private Color fillColor;
    private Color borderColor;
    private float borderThickness;

    public RoundedPanel(int cornerRadius, Color fillColor) {
        this(cornerRadius, fillColor, null, 1.0f);
    }

    public RoundedPanel(int cornerRadius, Color fillColor, Color borderColor) {
        this(cornerRadius, fillColor, borderColor, 1.0f);
    }

    public RoundedPanel(int cornerRadius, Color fillColor, Color borderColor, float borderThickness) {
        this.cornerRadius = cornerRadius;
        this.fillColor = fillColor;
        this.borderColor = borderColor;
        this.borderThickness = borderThickness;
        setOpaque(false);
    }

    public RoundedPanel(LayoutManager layout, int cornerRadius, Color fillColor, Color borderColor) {
        this(cornerRadius, fillColor, borderColor, 1.0f);
        setLayout(layout);
    }

    public int getCornerRadius() {
        return cornerRadius;
    }

    public void setCornerRadius(int cornerRadius) {
        this.cornerRadius = cornerRadius;
        repaint();
    }

    public Color getFillColor() {
        return fillColor;
    }

    public void setFillColor(Color fillColor) {
        this.fillColor = fillColor;
        repaint();
    }

    public Color getBorderColor() {
        return borderColor;
    }

    public void setBorderColor(Color borderColor) {
        this.borderColor = borderColor;
        repaint();
    }

    public float getBorderThickness() {
        return borderThickness;
    }

    public void setBorderThickness(float borderThickness) {
        this.borderThickness = borderThickness;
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
            double arc = Math.max(0, Math.min(cornerRadius, maxArc));

            if (fillColor != null) {
                g2.setColor(fillColor);
                g2.fill(new RoundRectangle2D.Double(0, 0, w - 1.0, h - 1.0, arc, arc));
            }
            if (borderColor != null && borderThickness > 0) {
                double offset = borderThickness / 2.0;
                g2.setColor(borderColor);
                g2.setStroke(new BasicStroke(borderThickness));
                g2.draw(new RoundRectangle2D.Double(
                        offset,
                        offset,
                        w - borderThickness,
                        h - borderThickness,
                        arc,
                        arc));
            }
        } finally {
            g2.dispose();
        }
        super.paintComponent(g);
    }
}
