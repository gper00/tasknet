package id.tasknet.server.ui;

import id.tasknet.common.util.AppLog;
import id.tasknet.common.util.Constants;
import id.tasknet.server.TaskNetServer;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;
import javax.swing.SwingUtilities;
import javax.swing.Timer;
import javax.swing.WindowConstants;

public final class ServerWindow extends JFrame {
    private static final Color INK = new Color(0x0A1020);
    private static final Color BAR = new Color(0x111A33);
    private static final Color LINE = new Color(255, 255, 255, 28);
    private static final Color LOG_TEXT = new Color(0xC9D6F2);
    private static final Color GREEN = new Color(0x2DD4BF);

    // Latar digambar manual agar warna gelap tidak ditimpa Look & Feel
    private final JTextArea logArea = new JTextArea(20, 96) {
        @Override
        protected void paintComponent(Graphics g) {
            g.setColor(getBackground());
            g.fillRect(0, 0, getWidth(), getHeight());
            getUI().paint(g, this);
        }
    };
    private final JLabel status = new StatusLabel();

    public static void open(TaskNetServer server) {
        SwingUtilities.invokeLater(() -> new ServerWindow(server).setVisible(true));
    }

    private ServerWindow(TaskNetServer server) {
        super(Constants.APP_NAME + " Server — port " + server.port());
        setDefaultCloseOperation(WindowConstants.DO_NOTHING_ON_CLOSE);

        logArea.setEditable(false);
        logArea.setFont(new Font(Font.MONOSPACED, Font.PLAIN, 13));
        logArea.setBackground(INK);
        logArea.setForeground(LOG_TEXT);
        logArea.setCaretColor(GREEN);
        logArea.setSelectionColor(new Color(45, 212, 191, 90));
        logArea.setSelectedTextColor(Color.WHITE);
        logArea.setBorder(BorderFactory.createEmptyBorder(12, 16, 12, 16));

        status.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 13));
        status.setForeground(new Color(0xE6ECFA));

        JButton stop = new StopButton("Stop server");
        stop.addActionListener(e -> {
            server.shutdown();
            dispose();
            System.exit(0);
        });

        JPanel top = new JPanel(new BorderLayout());
        top.setBackground(BAR);
        top.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 0, 1, 0, LINE),
                BorderFactory.createEmptyBorder(12, 16, 12, 16)));
        top.add(status, BorderLayout.WEST);
        top.add(stop, BorderLayout.EAST);

        JScrollPane scroll = new JScrollPane(logArea);
        scroll.setBorder(null);
        scroll.getViewport().setBackground(INK);

        setLayout(new BorderLayout());
        add(top, BorderLayout.NORTH);
        add(scroll, BorderLayout.CENTER);
        setSize(920, 460);
        setLocationRelativeTo(null);

        AppLog.addListener(line -> SwingUtilities.invokeLater(() -> {
            logArea.append(line + "\n");
            logArea.setCaretPosition(logArea.getDocument().getLength());
        }));

        Timer timer = new Timer(2000, e -> status.setText("Port " + server.port()
                + "  ·  " + server.clientCount() + " client  ·  "
                + server.onlineCount() + " online  ·  " + server.boardCount() + " board"));
        timer.start();
        status.setText("Port " + server.port());

        addWindowListener(new WindowAdapter() {
            @Override
            public void windowClosing(WindowEvent e) {
                server.shutdown();
                dispose();
                System.exit(0);
            }
        });
    }

    /** Label status dengan titik hijau "server hidup" di kiri. */
    private static final class StatusLabel extends JLabel {
        StatusLabel() {
            super(" ");
            setBorder(BorderFactory.createEmptyBorder(0, 20, 0, 0));
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setColor(new Color(45, 212, 191, 70));
            g2.fillOval(0, getHeight() / 2 - 8, 16, 16);
            g2.setColor(GREEN);
            g2.fillOval(4, getHeight() / 2 - 4, 8, 8);
            g2.dispose();
            super.paintComponent(g);
        }
    }

    private static final class StopButton extends JButton {
        StopButton(String text) {
            super(text);
            setContentAreaFilled(false);
            setBorderPainted(false);
            setFocusPainted(false);
            setOpaque(false);
            setRolloverEnabled(true);
            setRequestFocusEnabled(false);
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            setFont(new Font(Font.SANS_SERIF, Font.BOLD, 13));
            setBorder(BorderFactory.createEmptyBorder(8, 16, 8, 16));
        }

        @Override
        public Dimension getPreferredSize() {
            FontMetrics fm = getFontMetrics(getFont());
            return new Dimension(fm.stringWidth(getText()) + 32, fm.getHeight() + 16);
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
            Color fill = getModel().isPressed() ? new Color(0xA82E2E)
                    : getModel().isRollover() ? new Color(0xE04848) : new Color(0xD13B3B);
            g2.setColor(fill);
            g2.fillRoundRect(0, 0, getWidth(), getHeight(), 12, 12);
            g2.setFont(getFont());
            FontMetrics fm = g2.getFontMetrics();
            g2.setColor(Color.WHITE);
            g2.drawString(getText(), (getWidth() - fm.stringWidth(getText())) / 2,
                    (getHeight() - fm.getHeight()) / 2 + fm.getAscent());
            g2.dispose();
        }
    }
}
