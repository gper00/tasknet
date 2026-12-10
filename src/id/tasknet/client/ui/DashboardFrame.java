package id.tasknet.client.ui;

import id.tasknet.client.ClientApi;
import id.tasknet.client.ClientStore;
import id.tasknet.common.model.User;
import id.tasknet.common.protocol.payload.BoardSummary;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.util.List;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JMenuItem;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JPopupMenu;
import javax.swing.JScrollPane;
import javax.swing.JViewport;
import javax.swing.WindowConstants;

public final class DashboardFrame extends JFrame {
    private final ClientApi api;
    private final ClientStore store;
    private final Runnable onLogout;
    private final JLabel hello = new JLabel();
    private final PresenceBar presence = new PresenceBar();
    private final JPanel boardList = new JPanel();

    public DashboardFrame(ClientApi api, ClientStore store, Runnable onLogout) {
        super("TaskNet — Dashboard");
        this.api = api;
        this.store = store;
        this.onLogout = onLogout;
        setDefaultCloseOperation(WindowConstants.DO_NOTHING_ON_CLOSE);
        setSize(920, 700);
        setLocationRelativeTo(null);
        addWindowListener(new java.awt.event.WindowAdapter() {
            @Override
            public void windowClosing(java.awt.event.WindowEvent e) {
                onLogout.run();
            }
        });

        JPanel root = Theme.backdrop(new BorderLayout(0, 20), false);
        root.setBorder(BorderFactory.createEmptyBorder(28, 34, 26, 34));

        JLabel title = new JLabel("TaskNet");
        title.setFont(Theme.TITLE);
        title.setForeground(Theme.TEXT);
        hello.setFont(Theme.SMALL);
        hello.setForeground(Theme.MUTED);

        JPanel texts = new JPanel();
        texts.setOpaque(false);
        texts.setLayout(new BoxLayout(texts, BoxLayout.Y_AXIS));
        texts.add(title);
        texts.add(Box.createVerticalStrut(2));
        texts.add(hello);

        JPanel brand = new JPanel(new BorderLayout(14, 0));
        brand.setOpaque(false);
        brand.add(Theme.logo(48), BorderLayout.WEST);
        brand.add(texts, BorderLayout.CENTER);

        JButton logout = Theme.ghostButton("Keluar");
        logout.addActionListener(e -> onLogout.run());
        JPanel right = new JPanel(new GridBagLayout());
        right.setOpaque(false);
        GridBagConstraints rc = new GridBagConstraints();
        rc.insets = new Insets(0, 0, 0, 12);
        right.add(presence, rc);
        rc.insets = new Insets(0, 0, 0, 0);
        right.add(logout, rc);

        JPanel header = new JPanel(new BorderLayout());
        header.setOpaque(false);
        header.add(brand, BorderLayout.WEST);
        header.add(right, BorderLayout.EAST);

        boardList.setLayout(new BoxLayout(boardList, BoxLayout.Y_AXIS));
        boardList.setOpaque(false);
        boardList.setBorder(BorderFactory.createEmptyBorder(6, 2, 8, 2));

        JScrollPane scroll = new JScrollPane(boardList);
        scroll.setBorder(null);
        scroll.setOpaque(false);
        scroll.getViewport().setOpaque(false);
        scroll.getViewport().setScrollMode(JViewport.SIMPLE_SCROLL_MODE);
        scroll.getVerticalScrollBar().setUnitIncrement(16);
        Theme.slim(scroll, false);

        JButton create = Theme.primaryButton("+ Board baru");
        create.addActionListener(e -> createBoard());
        JPanel footer = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));
        footer.setOpaque(false);
        footer.add(create);

        root.add(header, BorderLayout.NORTH);
        root.add(scroll, BorderLayout.CENTER);
        root.add(footer, BorderLayout.SOUTH);
        setContentPane(root);

        store.addListener(this::refresh);
        refresh();
    }

    public void refresh() {
        User self = store.self();
        hello.setText(self == null ? "" : "Halo, " + self.name()
                + " · pilih board atau buat board baru");
        presence.update(store.online(), self == null ? null : self.id());
        boardList.removeAll();
        List<BoardSummary> boards = store.boards();
        if (boards.isEmpty()) {
            boardList.add(emptyState());
        } else {
            for (BoardSummary summary : boards) {
                boardList.add(row(summary));
                boardList.add(Box.createVerticalStrut(12));
            }
        }
        boardList.add(Box.createVerticalGlue());
        boardList.revalidate();
        boardList.repaint();
    }

    private JPanel emptyState() {
        RoundedPanel panel = new RoundedPanel(null, new Color(255, 255, 255, 150), 18);
        panel.setShadow(false);
        panel.setOutline(Theme.BORDER);
        panel.setLayout(new BoxLayout(panel, BoxLayout.Y_AXIS));
        panel.setBorder(BorderFactory.createEmptyBorder(26, 28, 26, 28));
        panel.setAlignmentX(Component.LEFT_ALIGNMENT);
        panel.setMaximumSize(new Dimension(Integer.MAX_VALUE, 120));

        JLabel heading = new JLabel("Belum ada board");
        heading.setFont(Theme.HEADING);
        heading.setForeground(Theme.TEXT);
        JLabel text = new JLabel("Buat board pertama untuk mulai.");
        text.setFont(Theme.BASE);
        text.setForeground(Theme.MUTED);
        panel.add(heading);
        panel.add(Box.createVerticalStrut(4));
        panel.add(text);
        return panel;
    }

    private JPanel row(BoardSummary summary) {
        RoundedPanel row = new RoundedPanel(new BorderLayout(16, 0), Theme.SURFACE, 16);
        row.setBorder(BorderFactory.createEmptyBorder(14, 16, 19, 16));
        row.setMaximumSize(new Dimension(Integer.MAX_VALUE, 92));
        row.setAlignmentX(Component.LEFT_ALIGNMENT);

        String name = summary.name() == null ? "" : summary.name();
        JPanel tileHolder = new JPanel(new GridBagLayout());
        tileHolder.setOpaque(false);
        tileHolder.add(Theme.tile(name.isBlank() ? "?" : name.substring(0, 1), name, 46));

        JLabel nameLabel = new JLabel(name);
        nameLabel.setFont(Theme.BOLD.deriveFont(16f));
        nameLabel.setForeground(Theme.TEXT);
        nameLabel.setAlignmentX(Component.LEFT_ALIGNMENT);

        JPanel chips = new JPanel();
        chips.setOpaque(false);
        chips.setLayout(new BoxLayout(chips, BoxLayout.X_AXIS));
        chips.add(Theme.chip(summary.listCount() + " list", Theme.CHIP, Theme.MUTED));
        chips.add(Box.createHorizontalStrut(6));
        chips.add(Theme.chip(summary.cardCount() + " card", Theme.CHIP, Theme.MUTED));
        chips.setAlignmentX(Component.LEFT_ALIGNMENT);

        JPanel texts = new JPanel(new GridBagLayout());
        texts.setOpaque(false);
        JPanel stack = new JPanel();
        stack.setOpaque(false);
        stack.setLayout(new BoxLayout(stack, BoxLayout.Y_AXIS));
        stack.add(nameLabel);
        stack.add(Box.createVerticalStrut(6));
        stack.add(chips);
        GridBagConstraints tc = new GridBagConstraints();
        tc.anchor = GridBagConstraints.WEST;
        tc.weightx = 1;
        texts.add(stack, tc);

        JButton open = Theme.primaryButton("Buka");
        open.addActionListener(e -> api.openBoard(summary.id()));

        JButton more = Theme.moreButton(false);
        JPopupMenu menu = new JPopupMenu();
        JMenuItem rename = new JMenuItem("Ganti nama");
        rename.addActionListener(e -> rename(summary));
        JMenuItem delete = new JMenuItem("Hapus board");
        delete.addActionListener(e -> delete(summary));
        menu.add(rename);
        menu.add(delete);
        more.addActionListener(e -> menu.show(more, 0, more.getHeight()));

        JPanel actions = new JPanel(new GridBagLayout());
        actions.setOpaque(false);
        GridBagConstraints ac = new GridBagConstraints();
        ac.insets = new Insets(0, 0, 0, 8);
        actions.add(more, ac);
        ac.insets = new Insets(0, 0, 0, 0);
        actions.add(open, ac);

        row.add(tileHolder, BorderLayout.WEST);
        row.add(texts, BorderLayout.CENTER);
        row.add(actions, BorderLayout.EAST);
        return row;
    }

    private void createBoard() {
        String name = JOptionPane.showInputDialog(this, "Nama board:");
        if (name != null && !name.isBlank()) {
            api.createBoard(name.trim());
        }
    }

    private void rename(BoardSummary summary) {
        String name = JOptionPane.showInputDialog(this, "Nama board baru:", summary.name());
        if (name != null && !name.isBlank()) {
            api.renameBoard(summary.id(), name.trim());
        }
    }

    private void delete(BoardSummary summary) {
        int answer = JOptionPane.showConfirmDialog(this,
                "Hapus board \"" + summary.name() + "\" beserta seluruh isinya?",
                "Hapus board", JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE);
        if (answer == JOptionPane.YES_OPTION) {
            api.deleteBoard(summary.id());
        }
    }
}
