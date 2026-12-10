package id.tasknet.client.ui;

import id.tasknet.common.model.Card;
import id.tasknet.common.model.Priority;
import java.awt.AlphaComposite;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Point;
import java.awt.dnd.DragSource;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.event.MouseMotionAdapter;
import java.awt.geom.Area;
import java.awt.image.BufferedImage;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.BorderFactory;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.TransferHandler;

public final class CardPanel extends RoundedPanel {
    private static final Color HOVER_FILL = new Color(0xFAFCFF);

    private final Card card;
    private final String listId;
    private final Runnable onOpen;
    private final Color accent;
    private Point pressPoint;

    public CardPanel(Card card, String listId, String assigneeName, Runnable onOpen) {
        super(new BorderLayout(0, 10), Theme.SURFACE, 12);
        this.card = card;
        this.listId = listId;
        this.onOpen = onOpen;
        this.accent = Theme.priorityAccent(card.priority());
        setBorder(BorderFactory.createEmptyBorder(12, 18, 17, 14));
        setMaximumSize(new Dimension(Integer.MAX_VALUE, 150));
        setAlignmentX(Component.LEFT_ALIGNMENT);
        setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));

        JLabel title = new JLabel("<html><body style='width:176px'>" + escape(card.title())
                + "</body></html>");
        title.setFont(Theme.BOLD);
        title.setForeground(Theme.TEXT);

        Priority priority = card.priority();
        JPanel chips = new JPanel();
        chips.setOpaque(false);
        chips.setLayout(new BoxLayout(chips, BoxLayout.X_AXIS));
        chips.add(Theme.chip(priority.label(), Theme.priorityTint(priority),
                Theme.priorityText(priority), accent));
        if (card.comments().size() > 0) {
            chips.add(Box.createHorizontalStrut(5));
            chips.add(Theme.chip(card.comments().size() + " komentar", Theme.CHIP, Theme.MUTED));
        }
        if (card.attachments().size() > 0) {
            chips.add(Box.createHorizontalStrut(5));
            chips.add(Theme.chip(card.attachments().size() + " file", Theme.CHIP, Theme.MUTED));
        }

        JPanel meta = new JPanel(new BorderLayout(6, 0));
        meta.setOpaque(false);
        meta.add(chips, BorderLayout.CENTER);
        if (assigneeName != null && !assigneeName.isBlank()) {
            JComponent avatar = Theme.avatar(assigneeName, 26);
            meta.add(avatar, BorderLayout.EAST);
        }

        add(title, BorderLayout.NORTH);
        add(meta, BorderLayout.SOUTH);

        setTransferHandler(new CardTransferHandler());
        addMouseListener(new MouseAdapter() {
            @Override
            public void mousePressed(MouseEvent e) {
                pressPoint = e.getPoint();
            }

            @Override
            public void mouseClicked(MouseEvent e) {
                if (e.getClickCount() == 2) {
                    onOpen.run();
                }
            }

            @Override
            public void mouseEntered(MouseEvent e) {
                setFill(HOVER_FILL);
                setOutline(Theme.alpha(accent, 110));
            }

            @Override
            public void mouseExited(MouseEvent e) {
                setFill(Theme.SURFACE);
                setOutline(null);
            }
        });
        addMouseMotionListener(new MouseMotionAdapter() {
            @Override
            public void mouseDragged(MouseEvent e) {
                if (pressPoint == null || pressPoint.distance(e.getPoint()) < 6) {
                    return;
                }
                TransferHandler handler = getTransferHandler();
                pressPoint = null;
                if (handler != null) {
                    if (DragSource.isDragImageSupported() && getWidth() > 0 && getHeight() > 0) {
                        handler.setDragImage(snapshot());
                        handler.setDragImageOffset(e.getPoint());
                    }
                    handler.exportAsDrag(CardPanel.this, e, TransferHandler.MOVE);
                }
            }
        });
    }

    @Override
    public Dimension getPreferredSize() {
        // jaga agar kolom tidak pernah memicu scroll horizontal
        Dimension size = super.getPreferredSize();
        size.width = Math.min(size.width, 250);
        return size;
    }

    /** Gambar semi-transparan card yang ikut kursor saat di-drag. */
    private BufferedImage snapshot() {
        BufferedImage image = new BufferedImage(getWidth(), getHeight(), BufferedImage.TYPE_INT_ARGB);
        Graphics2D g2 = image.createGraphics();
        g2.setComposite(AlphaComposite.SrcOver.derive(0.88f));
        paint(g2);
        g2.dispose();
        return image;
    }

    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);
        // strip warna prioritas di sisi kiri, mengikuti lengkung card
        Graphics2D g2 = Theme.smooth(g);
        Area stripe = new Area(fillShape());
        stripe.intersect(new Area(new java.awt.Rectangle(0, 0, 7, getHeight())));
        g2.setColor(accent);
        g2.fill(stripe);
        g2.dispose();
    }

    private static String escape(String text) {
        return text.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;");
    }

    public String cardId() {
        return card.id();
    }

    public String listId() {
        return listId;
    }
}
