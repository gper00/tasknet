package id.tasknet.client.ui;

import id.tasknet.client.DiscoveryClient;
import id.tasknet.client.TaskNetClient;
import id.tasknet.common.util.Constants;
import java.awt.BasicStroke;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.GradientPaint;
import java.awt.GridLayout;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RadialGradientPaint;
import java.awt.RenderingHints;
import java.awt.geom.Point2D;
import java.awt.geom.RoundRectangle2D;
import java.util.List;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.ButtonGroup;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JRadioButton;
import javax.swing.JTextField;
import javax.swing.SwingUtilities;
import javax.swing.WindowConstants;

public final class LauncherFrame extends JFrame {
    private final TaskNetClient client;
    private final JTextField nameField = Theme.field(18);
    private final JRadioButton hostRadio = new ModeRadio("Host server", true);
    private final JRadioButton joinRadio = new ModeRadio("Join server", false);
    private final JTextField hostPortField = Theme.field(6);
    private final JTextField serverField = Theme.field(14);
    private final JTextField joinPortField = Theme.field(6);
    private final JButton scanButton = Theme.ghostButton("Scan");
    private final JButton startButton = Theme.primaryButton("Mulai");
    private final JLabel status = new JLabel(" ");

    public LauncherFrame(TaskNetClient client) {
        super("TaskNet");
        this.client = client;
        setDefaultCloseOperation(WindowConstants.EXIT_ON_CLOSE);
        setSize(920, 600);
        setMinimumSize(new Dimension(840, 580));
        setLocationRelativeTo(null);

        hostPortField.setText(String.valueOf(Constants.DEFAULT_PORT));
        joinPortField.setText(String.valueOf(Constants.DEFAULT_PORT));
        serverField.setText("127.0.0.1");

        // ---- sisi kiri: brand ----
        JLabel title = new JLabel("TaskNet");
        title.setFont(Theme.TITLE.deriveFont(34f));
        title.setForeground(Color.WHITE);
        JLabel subtitle = new JLabel("<html><body style='width:250px'>"
                + "Papan kanban kolaboratif di jaringan lokal</body></html>");
        subtitle.setFont(Theme.BASE.deriveFont(15f));
        subtitle.setForeground(new Color(255, 255, 255, 190));

        JComponent logo = Theme.logo(52);
        logo.setAlignmentX(Component.LEFT_ALIGNMENT);
        title.setAlignmentX(Component.LEFT_ALIGNMENT);
        subtitle.setAlignmentX(Component.LEFT_ALIGNMENT);

        BrandPanel brand = new BrandPanel();
        brand.setLayout(new BoxLayout(brand, BoxLayout.Y_AXIS));
        brand.setBorder(BorderFactory.createEmptyBorder(44, 40, 36, 40));
        brand.setPreferredSize(new Dimension(390, 600));
        brand.add(logo);
        brand.add(Box.createVerticalStrut(18));
        brand.add(title);
        brand.add(Box.createVerticalStrut(8));
        brand.add(subtitle);
        brand.add(Box.createVerticalGlue());

        // ---- sisi kanan: form ----
        ButtonGroup group = new ButtonGroup();
        group.add(hostRadio);
        group.add(joinRadio);
        RoundedPanel modes = new RoundedPanel(new GridLayout(1, 2, 4, 0), new Color(0xECEFF6), 14);
        modes.setShadow(false);
        modes.setBorder(BorderFactory.createEmptyBorder(4, 4, 4, 4));
        modes.add(hostRadio);
        modes.add(joinRadio);

        JPanel serverRow = new JPanel(new BorderLayout(8, 0));
        serverRow.setOpaque(false);
        serverRow.add(serverField, BorderLayout.CENTER);
        serverRow.add(scanButton, BorderLayout.EAST);

        JPanel joinRow = new JPanel(new BorderLayout(12, 0)) {
            @Override
            public Dimension getMaximumSize() {
                return new Dimension(Integer.MAX_VALUE, getPreferredSize().height);
            }
        };
        joinRow.setOpaque(false);
        joinRow.add(labeled("IP server", serverRow), BorderLayout.CENTER);
        JPanel portColumn = labeled("Port server", joinPortField);
        portColumn.setPreferredSize(new Dimension(96, portColumn.getPreferredSize().height));
        joinRow.add(portColumn, BorderLayout.EAST);
        joinRow.setAlignmentX(Component.LEFT_ALIGNMENT);

        JPanel form = new JPanel();
        form.setOpaque(false);
        form.setLayout(new BoxLayout(form, BoxLayout.Y_AXIS));
        form.add(labeled("Nama", nameField));
        form.add(Box.createVerticalStrut(16));
        form.add(labeled("Mode", modes));
        form.add(Box.createVerticalStrut(16));
        form.add(labeled("Port host", hostPortField));
        form.add(Box.createVerticalStrut(16));
        form.add(joinRow);

        JLabel heading = new JLabel("Mulai bekerja");
        heading.setFont(Theme.HEADING.deriveFont(24f));
        heading.setForeground(Theme.TEXT);
        JLabel lead = Theme.muted("Jadi host atau gabung ke server di jaringan lokalmu.");
        lead.setFont(Theme.BASE);
        JPanel head = new JPanel();
        head.setOpaque(false);
        head.setLayout(new BoxLayout(head, BoxLayout.Y_AXIS));
        heading.setAlignmentX(Component.LEFT_ALIGNMENT);
        lead.setAlignmentX(Component.LEFT_ALIGNMENT);
        head.add(heading);
        head.add(Box.createVerticalStrut(4));
        head.add(lead);

        status.setFont(Theme.SMALL);
        status.setForeground(Theme.MUTED);

        JPanel bottom = new JPanel(new BorderLayout(0, 10));
        bottom.setOpaque(false);
        bottom.add(startButton, BorderLayout.NORTH);
        bottom.add(status, BorderLayout.SOUTH);

        JPanel setup = new JPanel(new BorderLayout(0, 24));
        setup.setBackground(Theme.SURFACE);
        setup.setBorder(BorderFactory.createEmptyBorder(48, 52, 36, 52));
        setup.add(head, BorderLayout.NORTH);
        setup.add(form, BorderLayout.CENTER);
        setup.add(bottom, BorderLayout.SOUTH);

        JPanel root = new JPanel(new BorderLayout());
        root.add(brand, BorderLayout.WEST);
        root.add(setup, BorderLayout.CENTER);
        setContentPane(root);

        hostRadio.addActionListener(e -> updateMode());
        joinRadio.addActionListener(e -> updateMode());
        scanButton.addActionListener(e -> scan());
        startButton.addActionListener(e -> start());
        updateMode();
    }

    private static JPanel labeled(String text, JComponent field) {
        JLabel label = new JLabel(text);
        label.setFont(Theme.BASE.deriveFont(Font.BOLD, 13f));
        label.setForeground(Theme.TEXT);
        label.setAlignmentX(Component.LEFT_ALIGNMENT);
        field.setAlignmentX(Component.LEFT_ALIGNMENT);
        JPanel panel = new JPanel() {
            @Override
            public Dimension getMaximumSize() {
                return new Dimension(Integer.MAX_VALUE, getPreferredSize().height);
            }
        };
        panel.setOpaque(false);
        panel.setLayout(new BoxLayout(panel, BoxLayout.Y_AXIS));
        panel.setAlignmentX(Component.LEFT_ALIGNMENT);
        panel.add(label);
        panel.add(Box.createVerticalStrut(6));
        panel.add(field);
        return panel;
    }

    public void reset() {
        startButton.setEnabled(true);
        status.setForeground(Theme.MUTED);
        status.setText(" ");
        updateMode();
    }

    public void showError(String message) {
        status.setForeground(Theme.DANGER);
        status.setText(message);
    }

    private void updateMode() {
        boolean host = hostRadio.isSelected();
        hostPortField.setEnabled(host);
        serverField.setEnabled(!host);
        joinPortField.setEnabled(!host);
        scanButton.setEnabled(!host);
    }

    private void start() {
        String name = nameField.getText().trim();
        if (name.isEmpty()) {
            status.setForeground(Theme.DANGER);
            status.setText("Nama tidak boleh kosong");
            return;
        }
        boolean hostMode = hostRadio.isSelected();
        String host = hostMode ? "127.0.0.1" : serverField.getText().trim();
        if (!hostMode && host.isEmpty()) {
            status.setForeground(Theme.DANGER);
            status.setText("IP server tidak boleh kosong");
            return;
        }
        int port;
        try {
            port = Integer.parseInt((hostMode ? hostPortField : joinPortField).getText().trim());
        } catch (NumberFormatException e) {
            status.setForeground(Theme.DANGER);
            status.setText("Port tidak valid");
            return;
        }
        startButton.setEnabled(false);
        status.setForeground(Theme.MUTED);
        status.setText(hostMode ? "Menjalankan server..." : "Menghubungkan...");
        client.connect(host, port, name, hostMode,
                message -> {
                    startButton.setEnabled(true);
                    status.setForeground(Theme.DANGER);
                    status.setText(message);
                },
                () -> {
                    status.setForeground(Theme.SUCCESS);
                    status.setText("Terhubung");
                });
    }

    private void scan() {
        scanButton.setEnabled(false);
        status.setForeground(Theme.MUTED);
        status.setText("Mencari server di jaringan...");
        Thread thread = new Thread(() -> {
            List<DiscoveryClient.Found> found = DiscoveryClient.scan(3);
            SwingUtilities.invokeLater(() -> {
                scanButton.setEnabled(joinRadio.isSelected());
                if (found.isEmpty()) {
                    status.setForeground(Theme.MUTED);
                    status.setText("Server tidak ditemukan. Masukkan IP manual.");
                } else {
                    DiscoveryClient.Found first = found.get(0);
                    serverField.setText(first.host());
                    joinPortField.setText(String.valueOf(first.port()));
                    status.setForeground(Theme.SUCCESS);
                    status.setText("Ditemukan: " + first.name() + " (" + first.host() + ")");
                }
            });
        }, "cli-scan");
        thread.setDaemon(true);
        thread.start();
    }

    // ------------------------------------------------------------------
    // Pemilih mode (segmented control)
    // ------------------------------------------------------------------

    private static final class ModeRadio extends JRadioButton {
        ModeRadio(String text, boolean selected) {
            super(text, selected);
            setOpaque(false);
            setContentAreaFilled(false);
            setBorderPainted(false);
            setFocusPainted(false);
            setRolloverEnabled(true);
            setRequestFocusEnabled(false);
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            setFont(Theme.BASE.deriveFont(Font.BOLD, 13f));
        }

        @Override
        public Dimension getPreferredSize() {
            return new Dimension(130, 34);
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = Theme.smooth(g);
            int w = getWidth();
            int h = getHeight();
            if (isSelected()) {
                g2.setColor(new Color(16, 24, 48, 22));
                g2.fillRoundRect(0, 1, w, h - 1, 11, 11);
                g2.setColor(Color.WHITE);
                g2.fillRoundRect(0, 0, w, h - 1, 11, 11);
            } else if (getModel().isRollover()) {
                g2.setColor(new Color(255, 255, 255, 120));
                g2.fillRoundRect(0, 0, w, h - 1, 11, 11);
            }
            g2.setFont(getFont());
            FontMetrics fm = g2.getFontMetrics();
            g2.setColor(isSelected() ? Theme.TEXT : Theme.MUTED);
            g2.drawString(getText(), (w - fm.stringWidth(getText())) / 2,
                    (h - 1 - fm.getHeight()) / 2 + fm.getAscent());
            g2.dispose();
        }
    }

    // ------------------------------------------------------------------
    // Panel brand: latar malam + ilustrasi papan kanban mini
    // ------------------------------------------------------------------

    private static final class BrandPanel extends JPanel {
        BrandPanel() {
            setOpaque(true);
            setBackground(Theme.INK);
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            int w = getWidth();
            int h = getHeight();
            g2.setPaint(new GradientPaint(0, 0, new Color(0x0A1020), w, h, new Color(0x161E45)));
            g2.fillRect(0, 0, w, h);
            glow(g2, w, h, w * 0.1f, h * 0.0f, w * 0.95f, new Color(20, 184, 166, 96));
            glow(g2, w, h, w * 1.0f, h * 1.0f, w * 0.9f, new Color(109, 93, 246, 110));
            illustration(g2, w, h);
            g2.dispose();
        }

        private static void glow(Graphics2D g2, int w, int h, float cx, float cy, float r, Color c) {
            g2.setPaint(new RadialGradientPaint(new Point2D.Float(cx, cy), r,
                    new float[] {0f, 1f}, new Color[] {c, new Color(c.getRed(), c.getGreen(), c.getBlue(), 0)}));
            g2.fillRect(0, 0, w, h);
        }

        private void illustration(Graphics2D g2, int w, int h) {
            int pad = 40;
            int gap = 12;
            int areaH = Math.min(270, h - 300);
            if (areaH < 140) {
                return;
            }
            int top = h - pad - areaH;
            int colW = (w - pad * 2 - gap * 2) / 3;
            int[] counts = {3, 2, 1};
            Color[][] accents = {
                {new Color(0xEF4444), new Color(0xF59E0B), new Color(0x3B82F6)},
                {new Color(0x3B82F6), new Color(0x8793AB), null},
                {new Color(0x2DD4BF), null, null}
            };
            for (int c = 0; c < 3; c++) {
                int x = pad + c * (colW + gap);
                g2.setColor(new Color(255, 255, 255, 20));
                g2.fillRoundRect(x, top, colW, areaH, 16, 16);
                g2.setColor(new Color(255, 255, 255, 34));
                g2.setStroke(new BasicStroke(1f));
                g2.drawRoundRect(x, top, colW - 1, areaH - 1, 16, 16);
                g2.setColor(new Color(255, 255, 255, 120));
                g2.fillRoundRect(x + 12, top + 14, colW / 3, 6, 6, 6);
                for (int i = 0; i < counts[c]; i++) {
                    drawCard(g2, x + 8, top + 32 + i * 58, colW - 16, 48, accents[c][i], 0.72f - i * 0.1f, false);
                }
            }
            // card yang sedang "diangkat" dan digeser antar kolom
            int cx = pad + colW + gap + colW / 2 + 6;
            int cy = top + 128;
            g2.rotate(Math.toRadians(6), cx, cy);
            drawCard(g2, cx - (colW - 6) / 2f, cy - 28, colW - 6, 56, Theme.ACCENT_BRIGHT, 0.8f, true);
            g2.rotate(Math.toRadians(-6), cx, cy);
        }

        private void drawCard(Graphics2D g2, float x, float y, float w, float h, Color accent,
                              float titleRatio, boolean lifted) {
            if (lifted) {
                for (int i = 4; i >= 1; i--) {
                    g2.setColor(new Color(0, 0, 0, 22));
                    g2.fill(new RoundRectangle2D.Float(x - i, y + 4 + i * 2, w + i * 2, h, 14, 14));
                }
            } else {
                g2.setColor(new Color(0, 0, 0, 40));
                g2.fill(new RoundRectangle2D.Float(x, y + 3, w, h, 12, 12));
            }
            RoundRectangle2D.Float shape = new RoundRectangle2D.Float(x, y, w, h, 12, 12);
            g2.setColor(new Color(255, 255, 255, lifted ? 255 : 232));
            g2.fill(shape);
            if (accent != null) {
                java.awt.Shape old = g2.getClip();
                g2.clip(shape);
                g2.setColor(accent);
                g2.fillRect(Math.round(x), Math.round(y), 5, Math.round(h));
                g2.setClip(old);
            }
            g2.setColor(new Color(0x1E2A44));
            g2.fill(new RoundRectangle2D.Float(x + 16, y + 12, (w - 30) * titleRatio, 7, 7, 7));
            g2.setColor(new Color(0xC9D1E3));
            g2.fill(new RoundRectangle2D.Float(x + 16, y + 26, (w - 30) * 0.42f, 6, 6, 6));
            if (lifted) {
                g2.setColor(Theme.ACCENT);
                g2.fillOval(Math.round(x + w - 30), Math.round(y + h - 24), 16, 16);
            }
        }
    }
}
