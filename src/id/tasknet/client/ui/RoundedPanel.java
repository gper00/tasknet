package id.tasknet.client.ui;

import java.awt.Color;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.LayoutManager;
import java.awt.Shape;
import java.awt.geom.RoundRectangle2D;
import javax.swing.JPanel;

public class RoundedPanel extends JPanel {
    private final int arc;
    private Color fill;
    private Color outline;
    private boolean shadow = true;

    public RoundedPanel(LayoutManager layout, Color fill, int arc) {
        super(layout);
        this.fill = fill;
        this.arc = arc;
        setOpaque(false);
    }

    public void setFill(Color color) {
        this.fill = color;
        repaint();
    }

    /** Garis tepi 1px; null untuk menonaktifkan. */
    public void setOutline(Color color) {
        this.outline = color;
        repaint();
    }

    /** Bayangan lembut di bawah panel. Nonaktifkan untuk permukaan kaca/transparan. */
    public void setShadow(boolean shadow) {
        this.shadow = shadow;
        repaint();
    }

    /** Bentuk area isi (tanpa bayangan); dipakai subclass untuk memotong gambar. */
    protected Shape fillShape() {
        if (shadow) {
            return new RoundRectangle2D.Float(2, 0, getWidth() - 4, getHeight() - 5, arc, arc);
        }
        return new RoundRectangle2D.Float(0, 0, getWidth() - 1, getHeight() - 1, arc, arc);
    }

    @Override
    protected void paintComponent(Graphics graphics) {
        Graphics2D g2 = Theme.smooth(graphics);
        int w = getWidth();
        int h = getHeight();
        if (shadow) {
            g2.setColor(new Color(16, 24, 48, 8));
            g2.fillRoundRect(0, 3, w, h - 3, arc + 6, arc + 6);
            g2.setColor(new Color(16, 24, 48, 12));
            g2.fillRoundRect(1, 2, w - 2, h - 4, arc + 3, arc + 3);
            g2.setColor(new Color(16, 24, 48, 16));
            g2.fillRoundRect(2, 1, w - 4, h - 4, arc + 1, arc + 1);
        }
        Shape shape = fillShape();
        g2.setColor(fill);
        g2.fill(shape);
        if (outline != null) {
            Shape edge = shadow
                    ? new RoundRectangle2D.Float(2.5f, 0.5f, w - 5, h - 6, arc, arc)
                    : new RoundRectangle2D.Float(0.5f, 0.5f, w - 2, h - 2, arc, arc);
            g2.setColor(outline);
            g2.draw(edge);
        }
        g2.dispose();
        super.paintComponent(graphics);
    }
}
