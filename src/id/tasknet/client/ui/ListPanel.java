package id.tasknet.client.ui;

import id.tasknet.client.ClientApi;
import id.tasknet.client.ClientStore;
import id.tasknet.common.model.Card;
import id.tasknet.common.model.TaskList;
import id.tasknet.common.model.User;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.util.function.Consumer;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JMenuItem;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JPopupMenu;
import javax.swing.JScrollPane;
import javax.swing.JViewport;

public final class ListPanel extends JPanel {
    private static final Color GLASS = new Color(255, 255, 255, 22);
    private static final Color GLASS_EDGE = new Color(255, 255, 255, 38);
    private static final Color ON_DARK = new Color(0xF4F7FF);

    public ListPanel(TaskList list, ClientApi api, ClientStore store, Consumer<Card> openCard) {
        super(new BorderLayout());
        setOpaque(false);
        setPreferredSize(new Dimension(304, 560));
        setMaximumSize(new Dimension(304, Integer.MAX_VALUE));

        RoundedPanel column = new RoundedPanel(new BorderLayout(0, 8), GLASS, 18);
        column.setShadow(false);
        column.setOutline(GLASS_EDGE);
        column.setBorder(BorderFactory.createEmptyBorder(14, 12, 12, 12));

        JLabel title = new JLabel(list.title());
        title.setFont(Theme.BOLD);
        title.setForeground(ON_DARK);
        JPanel titleRow = new JPanel();
        titleRow.setOpaque(false);
        titleRow.setLayout(new BoxLayout(titleRow, BoxLayout.X_AXIS));
        titleRow.setBorder(BorderFactory.createEmptyBorder(0, 4, 0, 0));
        titleRow.add(title);
        titleRow.add(Box.createHorizontalStrut(8));
        titleRow.add(Theme.chip(String.valueOf(list.cards().size()),
                new Color(255, 255, 255, 36), new Color(255, 255, 255, 225)));

        JButton more = Theme.moreButton(true);
        JPopupMenu menu = new JPopupMenu();
        JMenuItem rename = new JMenuItem("Ganti nama list");
        rename.addActionListener(e -> rename(api, list));
        JMenuItem delete = new JMenuItem("Hapus list");
        delete.addActionListener(e -> delete(api, list));
        menu.add(rename);
        menu.add(delete);
        more.addActionListener(e -> menu.show(more, 0, more.getHeight()));

        JPanel header = new JPanel(new BorderLayout(6, 0));
        header.setOpaque(false);
        header.add(titleRow, BorderLayout.CENTER);
        header.add(more, BorderLayout.EAST);

        CardsPanel cards = new CardsPanel(list.id(), api);
        cards.setBorder(BorderFactory.createEmptyBorder(4, 0, 4, 0));
        if (list.cards().isEmpty()) {
            JLabel empty = new JLabel("<html><body style='width:160px'>Belum ada card. "
                    + "Seret card ke sini atau tambah baru.</body></html>");
            empty.setFont(Theme.SMALL);
            empty.setForeground(new Color(255, 255, 255, 150));
            empty.setAlignmentX(Component.LEFT_ALIGNMENT);
            empty.setBorder(BorderFactory.createEmptyBorder(6, 6, 0, 0));
            cards.add(empty);
        }
        for (Card card : list.cards()) {
            cards.add(new CardPanel(card, list.id(), assigneeName(store, card.assigneeId()),
                    () -> openCard.accept(card)));
            cards.add(Box.createVerticalStrut(8));
        }
        cards.add(Box.createVerticalGlue());

        JScrollPane scroll = new JScrollPane(cards);
        scroll.setBorder(null);
        scroll.setOpaque(false);
        scroll.getViewport().setOpaque(false);
        scroll.getViewport().setScrollMode(JViewport.SIMPLE_SCROLL_MODE);
        scroll.setHorizontalScrollBarPolicy(JScrollPane.HORIZONTAL_SCROLLBAR_NEVER);
        scroll.getVerticalScrollBar().setUnitIncrement(16);
        Theme.slim(scroll, true);

        JButton addCard = Theme.subtleButton("+ Tambah card");
        addCard.setHorizontalAlignment(JButton.LEFT);
        addCard.addActionListener(e -> addCard(api, list));

        column.add(header, BorderLayout.NORTH);
        column.add(scroll, BorderLayout.CENTER);
        column.add(addCard, BorderLayout.SOUTH);
        add(column, BorderLayout.CENTER);
    }

    private static String assigneeName(ClientStore store, String assigneeId) {
        if (assigneeId == null) {
            return null;
        }
        for (User user : store.online()) {
            if (user.id().equals(assigneeId)) {
                return user.name();
            }
        }
        return null;
    }

    private static void rename(ClientApi api, TaskList list) {
        String value = JOptionPane.showInputDialog(null, "Nama list baru:", list.title());
        if (value != null && !value.isBlank()) {
            api.renameList(list.id(), value.trim());
        }
    }

    private static void delete(ClientApi api, TaskList list) {
        int answer = JOptionPane.showConfirmDialog(null,
                "Hapus list \"" + list.title() + "\" beserta " + list.cards().size() + " card?",
                "Hapus list", JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE);
        if (answer == JOptionPane.YES_OPTION) {
            api.deleteList(list.id());
        }
    }

    private static void addCard(ClientApi api, TaskList list) {
        String title = JOptionPane.showInputDialog(null, "Judul card:");
        if (title != null && !title.isBlank()) {
            api.createCard(list.id(), title.trim());
        }
    }
}
