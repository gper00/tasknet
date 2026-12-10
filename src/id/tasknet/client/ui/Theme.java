package id.tasknet.client.ui;

import id.tasknet.common.model.Priority;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Component;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.GradientPaint;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GraphicsEnvironment;
import java.awt.Insets;
import java.awt.LayoutManager;
import java.awt.RadialGradientPaint;
import java.awt.Rectangle;
import java.awt.RenderingHints;
import java.awt.event.FocusAdapter;
import java.awt.event.FocusEvent;
import java.awt.geom.Point2D;
import java.awt.geom.RoundRectangle2D;
import java.awt.image.BufferedImage;
import java.util.Arrays;
import java.util.HashSet;
import java.util.Set;
import javax.swing.BorderFactory;
import javax.swing.ButtonModel;
import javax.swing.Icon;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollBar;
import javax.swing.JScrollPane;
import javax.swing.JTextField;
import javax.swing.SwingConstants;
import javax.swing.UIManager;
import javax.swing.plaf.basic.BasicScrollBarUI;

/**
 * Sistem desain TaskNet: palet "ink & lagoon" (biru malam + teal), tipografi,
 * dan komponen kecil yang digambar sendiri agar konsisten di semua platform.
 */
public final class Theme {
    // ---- Palet ----
    public static final Color BG = new Color(0xF4F6FB);
    public static final Color SURFACE = Color.WHITE;
    public static final Color COLUMN = new Color(0xEDF0F7);
    public static final Color TEXT = new Color(0x131B2E);
    public static final Color MUTED = new Color(0x5F6B85);
    public static final Color ACCENT = new Color(0x0B7F76);
    public static final Color ACCENT_BRIGHT = new Color(0x2DD4BF);
    public static final Color VIOLET = new Color(0x6D5DF6);
    public static final Color BORDER = new Color(0xE2E6F0);
    public static final Color DANGER = new Color(0xD13B3B);
    public static final Color SUCCESS = new Color(0x12805C);
    public static final Color INK = new Color(0x0A1020);
    public static final Color CHIP = new Color(0xEEF1F8);

    // ---- Tipografi ----
    private static final String FAMILY = pickFamily();
    public static final Font BASE = new Font(FAMILY, Font.PLAIN, 14);
    public static final Font SMALL = new Font(FAMILY, Font.PLAIN, 12);
    public static final Font BOLD = new Font(FAMILY, Font.BOLD, 14);
    public static final Font HEADING = new Font(FAMILY, Font.BOLD, 20);
    public static final Font TITLE = new Font(FAMILY, Font.BOLD, 28);

    private static final Color[] PALETTE = {
        new Color(0x0B7F76), new Color(0x4F5BD5), new Color(0xC2410C), new Color(0xB0267C),
        new Color(0x1D6FD1), new Color(0x7A4FD0), new Color(0x9A6B00), new Color(0xBE3A3A)
    };

    // ---- Gaya tombol ----
    private record Style(Color base, Color hover, Color press, Color fg, Color outline,
                         Color disabledBg, Color disabledFg, int vpad, int hpad) {
    }

    private static final Color CLEAR = new Color(255, 255, 255, 0);

    private static final Style PRIMARY = new Style(ACCENT, new Color(0x096A63), new Color(0x07554F),
            Color.WHITE, null, new Color(0xC9D3D2), Color.WHITE, 10, 18);
    private static final Style GHOST = new Style(Color.WHITE, new Color(0xF1F4FA), new Color(0xE6EBF5),
            TEXT, BORDER, new Color(0xF4F6FB), new Color(0x9AA4BA), 8, 14);
    private static final Style SOFT_DANGER = new Style(new Color(0xFDECEC), new Color(0xFAD8D8),
            new Color(0xF5C4C4), new Color(0xB42727), null, new Color(0xF4F6FB), new Color(0x9AA4BA), 9, 16);
    private static final Style BRIGHT = new Style(ACCENT_BRIGHT, new Color(0x5EEAD4), new Color(0x14B8A6),
            new Color(0x06312C), null, new Color(255, 255, 255, 40), new Color(255, 255, 255, 110), 8, 14);
    private static final Style GLASS = new Style(new Color(255, 255, 255, 30), new Color(255, 255, 255, 54),
            new Color(255, 255, 255, 76), Color.WHITE, new Color(255, 255, 255, 46),
            new Color(255, 255, 255, 16), new Color(255, 255, 255, 110), 8, 14);
    private static final Style SUBTLE_DARK = new Style(CLEAR, new Color(255, 255, 255, 36),
            new Color(255, 255, 255, 56), new Color(255, 255, 255, 228), null,
            CLEAR, new Color(255, 255, 255, 100), 9, 12);
    private static final Style FLAT_LIGHT = new Style(CLEAR, new Color(0xEAEEF7), new Color(0xDEE4F1),
            MUTED, null, CLEAR, new Color(0x9AA4BA), 8, 10);

    private Theme() {
    }

    private static String pickFamily() {
        try {
            Set<String> available = new HashSet<>(Arrays.asList(GraphicsEnvironment
                    .getLocalGraphicsEnvironment().getAvailableFontFamilyNames()));
            for (String candidate : new String[] {"Inter", "Segoe UI", "SF Pro Text", "Helvetica Neue",
                "Noto Sans", "Ubuntu", "Roboto"}) {
                if (available.contains(candidate)) {
                    return candidate;
                }
            }
        } catch (Throwable ignored) {
            // pakai font logis
        }
        return Font.SANS_SERIF;
    }

    public static void install() {
        System.setProperty("awt.useSystemAAFontSettings", "on");
        System.setProperty("swing.aatext", "true");
        try {
            for (UIManager.LookAndFeelInfo info : UIManager.getInstalledLookAndFeels()) {
                if ("Nimbus".equals(info.getName())) {
                    UIManager.setLookAndFeel(info.getClassName());
                    break;
                }
            }
        } catch (Exception e) {
            try {
                UIManager.setLookAndFeel(UIManager.getCrossPlatformLookAndFeelClassName());
            } catch (Exception ignored) {
                // pakai default
            }
        }
        UIManager.put("nimbusBase", ACCENT);
        UIManager.put("nimbusBlueGrey", new Color(0xC1C7D0));
        UIManager.put("nimbusLightBackground", Color.WHITE);
        UIManager.put("nimbusSelectionBackground", ACCENT);
        UIManager.put("nimbusFocus", ACCENT_BRIGHT);
        UIManager.put("nimbusBorder", BORDER);
        UIManager.put("control", BG);
        UIManager.put("info", BG);
        UIManager.put("text", TEXT);
        UIManager.put("Panel.background", BG);
        UIManager.put("OptionPane.background", BG);
        UIManager.put("Viewport.background", BG);
        UIManager.put("ScrollPane.background", BG);
        UIManager.put("Label.font", BASE);
        UIManager.put("Label.foreground", TEXT);
        UIManager.put("Button.font", BASE);
        UIManager.put("Button.foreground", TEXT);
        UIManager.put("RadioButton.font", BASE);
        UIManager.put("RadioButton.foreground", TEXT);
        UIManager.put("CheckBox.font", BASE);
        UIManager.put("CheckBox.foreground", TEXT);
        UIManager.put("TextField.font", BASE);
        UIManager.put("TextField.background", SURFACE);
        UIManager.put("TextField.foreground", TEXT);
        UIManager.put("TextField.caretForeground", TEXT);
        UIManager.put("TextArea.font", BASE);
        UIManager.put("TextArea.background", SURFACE);
        UIManager.put("TextArea.foreground", TEXT);
        UIManager.put("TextArea.caretForeground", TEXT);
        UIManager.put("ComboBox.font", BASE);
        UIManager.put("ComboBox.background", SURFACE);
        UIManager.put("ComboBox.foreground", TEXT);
        UIManager.put("List.font", BASE);
        UIManager.put("List.background", SURFACE);
        UIManager.put("List.foreground", TEXT);
        UIManager.put("MenuItem.font", BASE);
        UIManager.put("MenuItem.foreground", TEXT);
        UIManager.put("MenuItem.background", SURFACE);
        UIManager.put("PopupMenu.background", SURFACE);
        UIManager.put("ToolTip.font", SMALL);
        UIManager.put("ToolTip.background", INK);
        UIManager.put("ToolTip.foreground", Color.WHITE);
        UIManager.put("OptionPane.messageFont", BASE);
        UIManager.put("OptionPane.buttonFont", BASE);
        UIManager.put("OptionPane.foreground", TEXT);
        UIManager.put("ScrollPane.border", BorderFactory.createEmptyBorder());
    }

    // ------------------------------------------------------------------
    // Utilitas gambar
    // ------------------------------------------------------------------

    static Graphics2D smooth(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);
        g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        return g2;
    }

    static Color alpha(Color color, int alpha) {
        return new Color(color.getRed(), color.getGreen(), color.getBlue(), alpha);
    }

    private static Color mix(Color a, Color b, float t) {
        return new Color(
                Math.round(a.getRed() + (b.getRed() - a.getRed()) * t),
                Math.round(a.getGreen() + (b.getGreen() - a.getGreen()) * t),
                Math.round(a.getBlue() + (b.getBlue() - a.getBlue()) * t));
    }

    // ------------------------------------------------------------------
    // Prioritas
    // ------------------------------------------------------------------

    public static Color priorityAccent(Priority priority) {
        return switch (priority) {
            case LOW -> new Color(0x8793AB);
            case MEDIUM -> new Color(0x3B82F6);
            case HIGH -> new Color(0xF59E0B);
            case URGENT -> new Color(0xEF4444);
        };
    }

    public static Color priorityTint(Priority priority) {
        return switch (priority) {
            case LOW -> new Color(0xEEF1F6);
            case MEDIUM -> new Color(0xE6EFFE);
            case HIGH -> new Color(0xFEF1D6);
            case URGENT -> new Color(0xFEE6E6);
        };
    }

    public static Color priorityText(Priority priority) {
        return switch (priority) {
            case LOW -> new Color(0x4A556C);
            case MEDIUM -> new Color(0x1D4ED8);
            case HIGH -> new Color(0x8A5300);
            case URGENT -> new Color(0xB42727);
        };
    }

    // ------------------------------------------------------------------
    // Tombol
    // ------------------------------------------------------------------

    public static JButton primaryButton(String text) {
        return new PillButton(text, PRIMARY, false);
    }

    public static JButton ghostButton(String text) {
        return new PillButton(text, GHOST, false);
    }

    public static JButton dangerButton(String text) {
        return new PillButton(text, SOFT_DANGER, false);
    }

    /** Tombol terang untuk latar gelap (aksi utama di papan). */
    public static JButton brightButton(String text) {
        return new PillButton(text, BRIGHT, false);
    }

    /** Tombol kaca transparan untuk latar gelap. */
    public static JButton glassButton(String text) {
        return new PillButton(text, GLASS, false);
    }

    /** Tombol datar untuk latar gelap (mis. "+ Tambah card"). */
    public static JButton subtleButton(String text) {
        return new PillButton(text, SUBTLE_DARK, false);
    }

    /** Tombol tiga titik (menu opsi). */
    public static JButton moreButton(boolean onDark) {
        PillButton button = new PillButton("", onDark ? SUBTLE_DARK : FLAT_LIGHT, true);
        button.setToolTipText("Opsi");
        return button;
    }

    private static final class PillButton extends JButton {
        private final Style style;
        private final boolean dots;

        PillButton(String text, Style style, boolean dots) {
            super(text);
            this.style = style;
            this.dots = dots;
            setContentAreaFilled(false);
            setBorderPainted(false);
            setFocusPainted(false);
            setOpaque(false);
            setRolloverEnabled(true);
            setRequestFocusEnabled(false);
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            setFont(BASE.deriveFont(Font.BOLD, 13f));
            setForeground(style.fg());
            setBorder(BorderFactory.createEmptyBorder(style.vpad(), style.hpad(), style.vpad(), style.hpad()));
        }

        @Override
        public Dimension getPreferredSize() {
            if (dots) {
                return new Dimension(34, 30);
            }
            FontMetrics fm = getFontMetrics(getFont());
            Insets in = getInsets();
            return new Dimension(fm.stringWidth(getText()) + in.left + in.right,
                    fm.getHeight() + in.top + in.bottom);
        }

        @Override
        public Dimension getMinimumSize() {
            return getPreferredSize();
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = smooth(g);
            int w = getWidth();
            int h = getHeight();
            ButtonModel model = getModel();
            Color bg;
            if (!isEnabled()) {
                bg = style.disabledBg();
            } else if (model.isPressed()) {
                bg = style.press();
            } else if (model.isRollover()) {
                bg = style.hover();
            } else {
                bg = style.base();
            }
            int arc = 12;
            g2.setColor(bg);
            g2.fillRoundRect(0, 0, w, h, arc, arc);
            if (style.outline() != null) {
                g2.setColor(style.outline());
                g2.drawRoundRect(0, 0, w - 1, h - 1, arc, arc);
            }
            if (hasFocus() && isEnabled()) {
                g2.setColor(alpha(ACCENT_BRIGHT, 170));
                g2.setStroke(new BasicStroke(2f));
                g2.drawRoundRect(1, 1, w - 3, h - 3, arc, arc);
            }
            Color fg = isEnabled() ? style.fg() : style.disabledFg();
            g2.setColor(fg);
            if (dots) {
                int cx = w / 2;
                int cy = h / 2;
                for (int i = -1; i <= 1; i++) {
                    g2.fillOval(cx + i * 6 - 2, cy - 2, 4, 4);
                }
            } else {
                g2.setFont(getFont());
                FontMetrics fm = g2.getFontMetrics();
                Insets in = getInsets();
                int align = getHorizontalAlignment();
                int tx = (align == SwingConstants.LEFT || align == SwingConstants.LEADING)
                        ? in.left : (w - fm.stringWidth(getText())) / 2;
                int ty = (h - fm.getHeight()) / 2 + fm.getAscent();
                g2.drawString(getText(), tx, ty);
            }
            g2.dispose();
        }
    }

    // ------------------------------------------------------------------
    // Field teks
    // ------------------------------------------------------------------

    public static JTextField field(int columns) {
        return new RoundedField(columns);
    }

    private static final class RoundedField extends JTextField {
        RoundedField(int columns) {
            super(columns);
            setFont(BASE);
            setForeground(TEXT);
            setCaretColor(TEXT);
            setDisabledTextColor(new Color(0x9AA4BA));
            setSelectionColor(new Color(0xBFEDE8));
            setSelectedTextColor(TEXT);
            setOpaque(false);
            setBorder(BorderFactory.createEmptyBorder(9, 13, 9, 13));
            addFocusListener(new FocusAdapter() {
                @Override
                public void focusGained(FocusEvent e) {
                    repaint();
                }

                @Override
                public void focusLost(FocusEvent e) {
                    repaint();
                }
            });
        }

        @Override
        public Dimension getMaximumSize() {
            Dimension d = super.getMaximumSize();
            d.height = getPreferredSize().height;
            return d;
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = smooth(g);
            int w = getWidth();
            int h = getHeight();
            g2.setColor(isEnabled() ? SURFACE : new Color(0xF0F2F8));
            g2.fillRoundRect(0, 0, w, h, 12, 12);
            if (isFocusOwner() && isEnabled()) {
                g2.setColor(alpha(ACCENT_BRIGHT, 90));
                g2.setStroke(new BasicStroke(3f));
                g2.drawRoundRect(1, 1, w - 3, h - 3, 12, 12);
                g2.setColor(ACCENT);
                g2.setStroke(new BasicStroke(1.4f));
                g2.drawRoundRect(1, 1, w - 3, h - 3, 12, 12);
            } else {
                g2.setColor(BORDER);
                g2.setStroke(new BasicStroke(1f));
                g2.drawRoundRect(0, 0, w - 1, h - 1, 12, 12);
            }
            g2.dispose();
            // hanya teks + caret; latar bawaan Nimbus sengaja dilewati
            getUI().paint(g, this);
        }
    }

    public static JLabel muted(String text) {
        JLabel label = new JLabel(text);
        label.setFont(SMALL);
        label.setForeground(MUTED);
        return label;
    }

    // ------------------------------------------------------------------
    // Chip, avatar, ikon
    // ------------------------------------------------------------------

    public static JLabel chip(String text, Color background, Color foreground) {
        return new Chip(text, background, foreground, null);
    }

    public static JLabel chip(String text, Color background, Color foreground, Color dot) {
        return new Chip(text, background, foreground, dot);
    }

    private static final class Chip extends JLabel {
        private final Color background;
        private final Color dot;

        Chip(String text, Color background, Color foreground, Color dot) {
            super(text);
            this.background = background;
            this.dot = dot;
            setFont(SMALL);
            setForeground(foreground);
            setOpaque(false);
            setBorder(BorderFactory.createEmptyBorder(3, dot == null ? 9 : 20, 3, 9));
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = smooth(g);
            g2.setColor(background);
            g2.fillRoundRect(0, 0, getWidth(), getHeight(), getHeight(), getHeight());
            if (dot != null) {
                int d = 7;
                g2.setColor(dot);
                g2.fillOval(8, (getHeight() - d) / 2, d, d);
            }
            g2.dispose();
            super.paintComponent(g);
        }
    }

    public static Icon dotIcon(Color color, int size) {
        return new Icon() {
            @Override
            public void paintIcon(Component c, Graphics g, int x, int y) {
                Graphics2D g2 = smooth(g);
                g2.setColor(color);
                g2.fillOval(x, y, size, size);
                g2.dispose();
            }

            @Override
            public int getIconWidth() {
                return size;
            }

            @Override
            public int getIconHeight() {
                return size;
            }
        };
    }

    public static Color colorFor(String key) {
        String safe = key == null ? "" : key;
        return PALETTE[Math.floorMod(safe.hashCode(), PALETTE.length)];
    }

    private static String initials(String name) {
        if (name == null || name.isBlank()) {
            return "?";
        }
        String[] parts = name.trim().split("\\s+");
        String first = parts[0].substring(0, 1);
        String last = parts.length > 1 ? parts[parts.length - 1].substring(0, 1) : "";
        return (first + last).toUpperCase();
    }

    /** Avatar bulat berisi inisial nama. */
    public static JComponent avatar(String name, int size) {
        return new Badge(initials(name), name, size, true, null);
    }

    /** Avatar bulat dengan cincin (mis. untuk diri sendiri). */
    public static JComponent avatar(String name, int size, Color ring) {
        return new Badge(initials(name), name, size, true, ring);
    }

    /** Ubin persegi membulat berisi huruf/ekstensi; warna ditentukan oleh colorKey. */
    public static JComponent tile(String label, String colorKey, int size) {
        String text = label == null || label.isBlank() ? "?" : label.toUpperCase();
        if (text.length() > 4) {
            text = text.substring(0, 4);
        }
        return new Badge(text, colorKey, size, false, null);
    }

    private static final class Badge extends JComponent {
        private final String text;
        private final Color color;
        private final int size;
        private final boolean round;
        private final Color ring;

        Badge(String text, String colorKey, int size, boolean round, Color ring) {
            this.text = text;
            this.color = colorFor(colorKey);
            this.size = size;
            this.round = round;
            this.ring = ring;
            Dimension d = new Dimension(size, size);
            setPreferredSize(d);
            setMinimumSize(d);
            setMaximumSize(d);
            setOpaque(false);
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = smooth(g);
            int pad = ring != null ? 2 : 0;
            if (ring != null) {
                g2.setColor(ring);
                g2.fillOval(0, 0, size, size);
            }
            int s = size - pad * 2;
            g2.setPaint(new GradientPaint(0, pad, mix(color, Color.WHITE, 0.22f), 0, pad + s, color));
            if (round) {
                g2.fillOval(pad, pad, s, s);
            } else {
                int arc = Math.round(s * 0.3f);
                g2.fillRoundRect(pad, pad, s, s, arc, arc);
            }
            float scale = round ? 0.38f : (text.length() > 1 ? 0.30f : 0.44f);
            g2.setFont(BASE.deriveFont(Font.BOLD, Math.max(9f, size * scale)));
            FontMetrics fm = g2.getFontMetrics();
            g2.setColor(Color.WHITE);
            g2.drawString(text, (size - fm.stringWidth(text)) / 2.0f,
                    (size - fm.getHeight()) / 2.0f + fm.getAscent());
            g2.dispose();
        }
    }

    /** Logo TaskNet: kotak gradien dengan tiga kolom kanban. */
    public static JComponent logo(int size) {
        return new Logo(size);
    }

    private static final class Logo extends JComponent {
        Logo(int size) {
            Dimension d = new Dimension(size, size);
            setPreferredSize(d);
            setMinimumSize(d);
            setMaximumSize(d);
            setOpaque(false);
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = smooth(g);
            int s = Math.min(getWidth(), getHeight());
            int ox = (getWidth() - s) / 2;
            int oy = (getHeight() - s) / 2;
            g2.setPaint(new GradientPaint(ox, oy, new Color(0x14B8A6), ox + s, oy + s, VIOLET));
            int arc = Math.round(s * 0.34f);
            g2.fillRoundRect(ox, oy, s, s, arc, arc);
            float bw = s * 0.17f;
            float gap = s * 0.08f;
            float startX = ox + (s - (3 * bw + 2 * gap)) / 2f;
            float top = oy + s * 0.2f;
            float[] ratio = {0.52f, 0.72f, 0.38f};
            g2.setColor(new Color(255, 255, 255, 242));
            for (int i = 0; i < 3; i++) {
                g2.fill(new RoundRectangle2D.Float(startX + i * (bw + gap), top, bw,
                        s * 0.6f * ratio[i], bw * 0.7f, bw * 0.7f));
            }
            g2.dispose();
        }
    }

    // ------------------------------------------------------------------
    // Latar berpendar
    // ------------------------------------------------------------------

    /** Panel opaque dengan latar gradien + cahaya lembut. dark=true untuk papan. */
    public static JPanel backdrop(LayoutManager layout, boolean dark) {
        return new Backdrop(layout, dark);
    }

    private static final class Backdrop extends JPanel {
        private final boolean dark;
        private BufferedImage cache;

        Backdrop(LayoutManager layout, boolean dark) {
            super(layout);
            this.dark = dark;
            setOpaque(true);
            setBackground(dark ? INK : BG);
        }

        @Override
        protected void paintComponent(Graphics g) {
            int w = getWidth();
            int h = getHeight();
            if (w <= 0 || h <= 0) {
                return;
            }
            if (cache == null || cache.getWidth() != w || cache.getHeight() != h) {
                cache = render(w, h);
            }
            g.drawImage(cache, 0, 0, null);
        }

        private BufferedImage render(int w, int h) {
            BufferedImage image = new BufferedImage(w, h, BufferedImage.TYPE_INT_RGB);
            Graphics2D g2 = image.createGraphics();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            if (dark) {
                g2.setPaint(new GradientPaint(0, 0, new Color(0x0A1020), w, h, new Color(0x141B3D)));
            } else {
                g2.setPaint(new GradientPaint(0, 0, new Color(0xF6F8FC), w, h, new Color(0xECF0F9)));
            }
            g2.fillRect(0, 0, w, h);
            float r = Math.max(w, h);
            glow(g2, w, h, w * 0.06f, -h * 0.1f, r * 0.75f, new Color(20, 184, 166, dark ? 88 : 42));
            glow(g2, w, h, w * 1.0f, h * 1.08f, r * 0.72f, new Color(109, 93, 246, dark ? 98 : 34));
            g2.dispose();
            return image;
        }

        private static void glow(Graphics2D g2, int w, int h, float cx, float cy, float radius, Color color) {
            g2.setPaint(new RadialGradientPaint(new Point2D.Float(cx, cy), radius,
                    new float[] {0f, 1f}, new Color[] {color, alpha(color, 0)}));
            g2.fillRect(0, 0, w, h);
        }
    }

    // ------------------------------------------------------------------
    // Scrollbar tipis
    // ------------------------------------------------------------------

    public static void slim(JScrollPane pane, boolean onDark) {
        Color thumb = onDark ? new Color(255, 255, 255, 70) : new Color(0xB7BFD2);
        Color hover = onDark ? new Color(255, 255, 255, 130) : MUTED;
        pane.setViewportBorder(null);
        JScrollBar vertical = pane.getVerticalScrollBar();
        vertical.setUI(new SlimScrollBarUI(thumb, hover));
        vertical.setPreferredSize(new Dimension(10, 10));
        vertical.setOpaque(false);
        JScrollBar horizontal = pane.getHorizontalScrollBar();
        horizontal.setUI(new SlimScrollBarUI(thumb, hover));
        horizontal.setPreferredSize(new Dimension(10, 10));
        horizontal.setOpaque(false);
    }

    private static final class SlimScrollBarUI extends BasicScrollBarUI {
        private final Color thumbColor;
        private final Color hoverColor;

        SlimScrollBarUI(Color thumbColor, Color hoverColor) {
            this.thumbColor = thumbColor;
            this.hoverColor = hoverColor;
        }

        @Override
        protected JButton createDecreaseButton(int orientation) {
            return nothing();
        }

        @Override
        protected JButton createIncreaseButton(int orientation) {
            return nothing();
        }

        private static JButton nothing() {
            JButton button = new JButton();
            Dimension zero = new Dimension(0, 0);
            button.setPreferredSize(zero);
            button.setMinimumSize(zero);
            button.setMaximumSize(zero);
            button.setFocusable(false);
            return button;
        }

        @Override
        protected void paintTrack(Graphics g, JComponent c, Rectangle bounds) {
            // tanpa track
        }

        @Override
        protected void paintThumb(Graphics g, JComponent c, Rectangle bounds) {
            if (bounds.isEmpty() || !scrollbar.isEnabled()) {
                return;
            }
            Graphics2D g2 = smooth(g);
            g2.setColor(isDragging || isThumbRollover() ? hoverColor : thumbColor);
            int w = bounds.width - 4;
            int h = bounds.height - 4;
            g2.fillRoundRect(bounds.x + 2, bounds.y + 2, w, h, Math.min(w, h), Math.min(w, h));
            g2.dispose();
        }
    }
}
