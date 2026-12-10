package id.tasknet.client.ui;

import id.tasknet.client.ClientApi;
import id.tasknet.client.ClientStore;
import id.tasknet.common.model.Board;
import id.tasknet.common.model.Card;
import id.tasknet.common.model.TaskList;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.FlowLayout;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JViewport;
import javax.swing.WindowConstants;

public final class BoardFrame extends JFrame {
    private final ClientApi api;
    private final ClientStore store;
    private final Runnable onBack;
    private final JLabel nameLabel = new JLabel();
    private final PresenceBar presence = new PresenceBar(true);
    private final JPanel columns = new JPanel();
    private final ClientStore.Listener refreshListener = this::refresh;
    private CardDialog activeDialog;

    public BoardFrame(ClientApi api, ClientStore store, Runnable onBack) {
        super("TaskNet — Board");
        this.api = api;
        this.store = store;
        this.onBack = onBack;
        setDefaultCloseOperation(WindowConstants.DO_NOTHING_ON_CLOSE);
        setSize(1180, 720);
        setLocationRelativeTo(null);
        addWindowListener(new WindowAdapter() {
            @Override
            public void windowClosing(WindowEvent e) {
                back();
            }
        });

        JPanel root = Theme.backdrop(new BorderLayout(0, 16), true);
        root.setBorder(BorderFactory.createEmptyBorder(16, 20, 18, 20));

        JButton back = Theme.glassButton("← Dashboard");
        back.addActionListener(e -> back());
        nameLabel.setFont(Theme.HEADING);
        nameLabel.setForeground(Color.WHITE);
        JPanel left = new JPanel(new FlowLayout(FlowLayout.LEFT, 14, 0));
        left.setOpaque(false);
        left.add(back);
        left.add(nameLabel);

        JButton addList = Theme.brightButton("+ List");
        addList.addActionListener(e -> createList());

        JPanel right = new JPanel(new FlowLayout(FlowLayout.RIGHT, 12, 0));
        right.setOpaque(false);
        right.add(presence);
        right.add(addList);

        JPanel header = new JPanel(new BorderLayout());
        header.setOpaque(false);
        RoundedPanel headerSurface = new RoundedPanel(new BorderLayout(),
                new Color(255, 255, 255, 22), 18);
        headerSurface.setShadow(false);
        headerSurface.setOutline(new Color(255, 255, 255, 40));
        headerSurface.setBorder(BorderFactory.createEmptyBorder(9, 12, 9, 12));
        headerSurface.add(left, BorderLayout.WEST);
        headerSurface.add(right, BorderLayout.EAST);
        header.add(headerSurface, BorderLayout.CENTER);

        columns.setLayout(new BoxLayout(columns, BoxLayout.X_AXIS));
        columns.setOpaque(false);
        columns.setBorder(BorderFactory.createEmptyBorder(0, 0, 8, 0));

        JScrollPane scroll = new JScrollPane(columns,
                JScrollPane.VERTICAL_SCROLLBAR_AS_NEEDED,
                JScrollPane.HORIZONTAL_SCROLLBAR_AS_NEEDED);
        scroll.setBorder(null);
        scroll.setOpaque(false);
        scroll.getViewport().setOpaque(false);
        scroll.getViewport().setScrollMode(JViewport.SIMPLE_SCROLL_MODE);
        scroll.getHorizontalScrollBar().setUnitIncrement(18);
        Theme.slim(scroll, true);

        root.add(header, BorderLayout.NORTH);
        root.add(scroll, BorderLayout.CENTER);
        setContentPane(root);

        store.addListener(refreshListener);
    }

    @Override
    public void dispose() {
        store.removeListener(refreshListener);
        super.dispose();
    }

    public void refresh() {
        Board board = store.board();
        if (board == null) {
            return;
        }
        nameLabel.setText(board.name());
        setTitle("TaskNet — " + board.name());
        presence.update(store.online(), store.self() == null ? null : store.self().id());
        columns.removeAll();
        for (TaskList list : board.lists()) {
            columns.add(new ListPanel(list, api, store, this::openCard));
            columns.add(Box.createHorizontalStrut(14));
        }
        columns.add(Box.createHorizontalGlue());
        columns.revalidate();
        columns.repaint();
        if (activeDialog != null) {
            activeDialog.refresh();
        }
    }

    private void openCard(Card card) {
        if (activeDialog != null) {
            activeDialog.dispose();
        }
        activeDialog = new CardDialog(this, card.id(), store, api, () -> activeDialog = null);
        activeDialog.setVisible(true);
    }

    private void createList() {
        String title = JOptionPane.showInputDialog(this, "Nama list:");
        if (title != null && !title.isBlank()) {
            api.createList(title.trim());
        }
    }

    private void back() {
        api.closeBoard();
        store.clearBoard();
        dispose();
        onBack.run();
    }
}
