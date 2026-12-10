package id.tasknet.client.ui;

import id.tasknet.client.ClientApi;
import id.tasknet.client.ClientStore;
import id.tasknet.common.model.Attachment;
import id.tasknet.common.model.Card;
import id.tasknet.common.model.Comment;
import id.tasknet.common.model.Priority;
import id.tasknet.common.model.User;
import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.Dialog;
import java.awt.Dimension;
import java.awt.GridLayout;
import java.awt.Font;
import java.awt.Window;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.io.File;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Optional;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.DefaultListCellRenderer;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JDialog;
import javax.swing.JFileChooser;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.JViewport;

public final class CardDialog extends JDialog {
    private record AssigneeOption(String id, String label) {
        @Override
        public String toString() {
            return label;
        }
    }

    private static final DateTimeFormatter TIME =
            DateTimeFormatter.ofPattern("dd MMM HH:mm").withZone(ZoneId.systemDefault());

    private final String cardId;
    private final ClientStore store;
    private final ClientApi api;
    private final Runnable onClose;

    private final JTextField titleField = Theme.field(26);
    private final JTextArea descArea = new JTextArea(6, 34);
    private final JComboBox<Priority> priorityCombo = new JComboBox<>(Priority.values());
    private final JComboBox<AssigneeOption> assigneeCombo = new JComboBox<>();
    private final JPanel commentsPanel = new JPanel();
    private final JPanel attachmentsPanel = new JPanel();
    private final JLabel meta = new JLabel(" ");
    private final JTextField commentField = Theme.field(24);

    private String assigneeSignature = "";
    private boolean disposed;

    public CardDialog(Window owner, String cardId, ClientStore store, ClientApi api,
                      Runnable onClose) {
        super(owner, "Detail card", Dialog.ModalityType.MODELESS);
        this.cardId = cardId;
        this.store = store;
        this.api = api;
        this.onClose = onClose;

        setDefaultCloseOperation(DO_NOTHING_ON_CLOSE);
        setSize(640, 740);
        setLocationRelativeTo(owner);

        descArea.setLineWrap(true);
        descArea.setWrapStyleWord(true);
        descArea.setFont(Theme.BASE);
        descArea.setBackground(Theme.SURFACE);
        descArea.setForeground(Theme.TEXT);
        descArea.setCaretColor(Theme.TEXT);
        descArea.setBorder(BorderFactory.createEmptyBorder(8, 10, 8, 10));

        meta.setFont(Theme.SMALL);
        meta.setForeground(Theme.MUTED);

        titleField.setFont(Theme.HEADING);
        priorityCombo.setFont(Theme.BASE);
        assigneeCombo.setFont(Theme.BASE);
        priorityCombo.setRenderer(new DefaultListCellRenderer() {
            @Override
            public Component getListCellRendererComponent(JList<?> list, Object value, int index,
                                                          boolean selected, boolean focused) {
                JLabel cell = (JLabel) super.getListCellRendererComponent(list, value, index,
                        selected, focused);
                if (value instanceof Priority priority) {
                    cell.setText(priority.label());
                    cell.setIcon(Theme.dotIcon(Theme.priorityAccent(priority), 10));
                    cell.setIconTextGap(8);
                }
                return cell;
            }
        });

        JPanel heading = new JPanel();
        heading.setOpaque(false);
        heading.setLayout(new BoxLayout(heading, BoxLayout.Y_AXIS));
        JLabel titleLabel = label("Judul");
        titleLabel.setAlignmentX(Component.LEFT_ALIGNMENT);
        titleField.setAlignmentX(Component.LEFT_ALIGNMENT);
        meta.setAlignmentX(Component.LEFT_ALIGNMENT);
        heading.add(titleLabel);
        heading.add(Box.createVerticalStrut(6));
        heading.add(titleField);
        heading.add(Box.createVerticalStrut(6));
        heading.add(meta);

        JPanel content = new JPanel();
        content.setOpaque(false);
        content.setLayout(new BoxLayout(content, BoxLayout.Y_AXIS));
        content.setBorder(BorderFactory.createEmptyBorder(6, 0, 6, 6));

        content.add(section("Deskripsi"));
        RoundedPanel descBox = new RoundedPanel(new BorderLayout(), Theme.SURFACE, 14);
        descBox.setShadow(false);
        descBox.setOutline(Theme.BORDER);
        descBox.setBorder(BorderFactory.createEmptyBorder(4, 4, 4, 4));
        JScrollPane descScroll = new JScrollPane(descArea);
        descScroll.setBorder(null);
        descScroll.getViewport().setBackground(Theme.SURFACE);
        Theme.slim(descScroll, false);
        descBox.add(descScroll, BorderLayout.CENTER);
        descBox.setAlignmentX(Component.LEFT_ALIGNMENT);
        descBox.setMaximumSize(new Dimension(Integer.MAX_VALUE, 150));
        content.add(descBox);
        content.add(Box.createVerticalStrut(18));

        JPanel props = new JPanel(new GridLayout(1, 2, 14, 0));
        props.setOpaque(false);
        props.setAlignmentX(Component.LEFT_ALIGNMENT);
        props.setMaximumSize(new Dimension(Integer.MAX_VALUE, 64));
        props.add(labeledCombo("Prioritas", priorityCombo));
        props.add(labeledCombo("Assignee", assigneeCombo));
        content.add(props);
        content.add(Box.createVerticalStrut(20));

        content.add(section("Komentar"));
        commentsPanel.setOpaque(false);
        commentsPanel.setLayout(new BoxLayout(commentsPanel, BoxLayout.Y_AXIS));
        commentsPanel.setAlignmentX(Component.LEFT_ALIGNMENT);
        content.add(commentsPanel);
        content.add(Box.createVerticalStrut(6));

        JPanel commentRow = new JPanel(new BorderLayout(8, 0));
        commentRow.setOpaque(false);
        commentRow.setAlignmentX(Component.LEFT_ALIGNMENT);
        commentRow.setMaximumSize(new Dimension(Integer.MAX_VALUE, 44));
        JButton sendComment = Theme.primaryButton("Kirim");
        commentField.setMaximumSize(new Dimension(Integer.MAX_VALUE, 38));
        commentRow.add(commentField, BorderLayout.CENTER);
        commentRow.add(sendComment, BorderLayout.EAST);
        content.add(commentRow);
        content.add(Box.createVerticalStrut(22));

        content.add(section("Lampiran"));
        attachmentsPanel.setOpaque(false);
        attachmentsPanel.setLayout(new BoxLayout(attachmentsPanel, BoxLayout.Y_AXIS));
        attachmentsPanel.setAlignmentX(Component.LEFT_ALIGNMENT);
        content.add(attachmentsPanel);
        content.add(Box.createVerticalStrut(6));

        JButton upload = Theme.ghostButton("+ Unggah file (maks 10 MB)");
        upload.setAlignmentX(Component.LEFT_ALIGNMENT);
        upload.setMaximumSize(new Dimension(260, 36));
        content.add(upload);
        content.add(Box.createVerticalGlue());

        JScrollPane scroll = new JScrollPane(content);
        scroll.setBorder(null);
        scroll.setOpaque(false);
        scroll.getViewport().setOpaque(false);
        scroll.getViewport().setScrollMode(JViewport.SIMPLE_SCROLL_MODE);
        scroll.getVerticalScrollBar().setUnitIncrement(16);
        Theme.slim(scroll, false);

        JButton save = Theme.primaryButton("Simpan");
        JButton delete = Theme.dangerButton("Hapus card");
        JButton close = Theme.ghostButton("Tutup");
        JPanel rightButtons = new JPanel(new java.awt.FlowLayout(java.awt.FlowLayout.RIGHT, 8, 0));
        rightButtons.setOpaque(false);
        rightButtons.add(close);
        rightButtons.add(save);
        JPanel buttons = new JPanel(new BorderLayout());
        buttons.setOpaque(false);
        buttons.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(1, 0, 0, 0, Theme.BORDER),
                BorderFactory.createEmptyBorder(14, 0, 0, 0)));
        buttons.add(delete, BorderLayout.WEST);
        buttons.add(rightButtons, BorderLayout.EAST);

        JPanel root = Theme.backdrop(new BorderLayout(0, 14), false);
        root.setBorder(BorderFactory.createEmptyBorder(22, 26, 18, 20));
        root.add(heading, BorderLayout.NORTH);
        root.add(scroll, BorderLayout.CENTER);
        root.add(buttons, BorderLayout.SOUTH);
        setContentPane(root);

        save.addActionListener(e -> save());
        delete.addActionListener(e -> delete());
        close.addActionListener(e -> closeDialog());
        upload.addActionListener(e -> upload());
        sendComment.addActionListener(e -> sendComment());
        commentField.addActionListener(e -> sendComment());
        addWindowListener(new WindowAdapter() {
            @Override
            public void windowClosing(WindowEvent e) {
                closeDialog();
            }
        });

        refresh();
    }

    public String cardId() {
        return cardId;
    }

    public void refresh() {
        if (disposed) {
            return;
        }
        Optional<Card> found = store.findCard(cardId);
        if (found.isEmpty()) {
            closeDialog();
            return;
        }
        Card card = found.get();
        meta.setText("Dibuat " + TIME.format(card.createdAt())
                + (card.updatedAt() == null ? "" : "  ·  diubah " + TIME.format(card.updatedAt())));
        if (!titleField.hasFocus()) {
            titleField.setText(card.title());
        }
        if (!descArea.hasFocus()) {
            descArea.setText(card.description());
        }
        if (!priorityCombo.hasFocus()) {
            priorityCombo.setSelectedItem(card.priority());
        }
        rebuildAssignees(card.assigneeId());
        rebuildComments(card);
        rebuildAttachments(card);
    }

    private void rebuildAssignees(String selectedId) {
        StringBuilder signature = new StringBuilder();
        for (User user : store.online()) {
            signature.append(user.id()).append(';');
        }
        String newSignature = signature.toString();
        boolean missingCurrent = selectedId != null && !selectedId.isBlank()
                && !containsAssignee(selectedId);
        if (!newSignature.equals(assigneeSignature) || missingCurrent) {
            assigneeSignature = newSignature;
            assigneeCombo.removeAllItems();
            assigneeCombo.addItem(new AssigneeOption("", "— Tidak ada —"));
            for (User user : store.online()) {
                assigneeCombo.addItem(new AssigneeOption(user.id(), user.name()));
            }
            if (selectedId != null && !selectedId.isBlank() && !containsAssignee(selectedId)) {
                assigneeCombo.addItem(new AssigneeOption(selectedId, "Assignee saat ini"));
            }
        }
        String target = selectedId == null ? "" : selectedId;
        for (int i = 0; i < assigneeCombo.getItemCount(); i++) {
            if (assigneeCombo.getItemAt(i).id().equals(target)) {
                assigneeCombo.setSelectedIndex(i);
                return;
            }
        }
        assigneeCombo.setSelectedIndex(0);
    }

    private boolean containsAssignee(String id) {
        for (int i = 0; i < assigneeCombo.getItemCount(); i++) {
            if (assigneeCombo.getItemAt(i).id().equals(id)) {
                return true;
            }
        }
        return false;
    }

    private void rebuildComments(Card card) {
        commentsPanel.removeAll();
        List<Comment> comments = card.comments();
        if (comments.isEmpty()) {
            commentsPanel.add(hint("Belum ada komentar."));
        } else {
            for (Comment comment : comments) {
                RoundedPanel row = new RoundedPanel(new BorderLayout(10, 0), Theme.SURFACE, 14);
                row.setShadow(false);
                row.setOutline(Theme.BORDER);
                row.setBorder(BorderFactory.createEmptyBorder(10, 12, 11, 12));
                row.setAlignmentX(Component.LEFT_ALIGNMENT);
                row.setMaximumSize(new Dimension(Integer.MAX_VALUE, 400));

                String author = authorName(comment.authorId());
                JPanel avatarHolder = new JPanel(new BorderLayout());
                avatarHolder.setOpaque(false);
                avatarHolder.add(Theme.avatar(author, 30), BorderLayout.NORTH);

                JLabel name = new JLabel(author);
                name.setFont(Theme.BASE.deriveFont(Font.BOLD, 13f));
                name.setForeground(Theme.TEXT);
                JLabel time = new JLabel(TIME.format(comment.createdAt()));
                time.setFont(Theme.SMALL);
                time.setForeground(Theme.MUTED);
                JPanel head = new JPanel();
                head.setOpaque(false);
                head.setLayout(new BoxLayout(head, BoxLayout.X_AXIS));
                head.add(name);
                head.add(Box.createHorizontalStrut(8));
                head.add(time);
                head.add(Box.createHorizontalGlue());

                JLabel text = new JLabel("<html><body style='width:350px'>"
                        + escape(comment.text()) + "</body></html>");
                text.setFont(Theme.BASE);
                text.setForeground(Theme.TEXT);

                JPanel body = new JPanel(new BorderLayout(0, 3));
                body.setOpaque(false);
                body.add(head, BorderLayout.NORTH);
                body.add(text, BorderLayout.CENTER);

                row.add(avatarHolder, BorderLayout.WEST);
                row.add(body, BorderLayout.CENTER);
                commentsPanel.add(row);
                commentsPanel.add(Box.createVerticalStrut(8));
            }
        }
        commentsPanel.revalidate();
        commentsPanel.setMaximumSize(new Dimension(Integer.MAX_VALUE,
                Math.max(22, commentsPanel.getPreferredSize().height)));
        commentsPanel.repaint();
    }

    private void rebuildAttachments(Card card) {
        attachmentsPanel.removeAll();
        List<Attachment> attachments = card.attachments();
        if (attachments.isEmpty()) {
            attachmentsPanel.add(hint("Belum ada lampiran."));
        } else {
            for (Attachment attachment : attachments) {
                RoundedPanel row = new RoundedPanel(new BorderLayout(12, 0), Theme.SURFACE, 14);
                row.setShadow(false);
                row.setOutline(Theme.BORDER);
                row.setBorder(BorderFactory.createEmptyBorder(8, 10, 8, 10));
                row.setAlignmentX(Component.LEFT_ALIGNMENT);
                row.setMaximumSize(new Dimension(Integer.MAX_VALUE, 62));

                JPanel tileHolder = new JPanel(new java.awt.GridBagLayout());
                tileHolder.setOpaque(false);
                tileHolder.add(Theme.tile(extension(attachment.fileName()), attachment.fileName(), 38));

                JLabel name = new JLabel(attachment.fileName());
                name.setFont(Theme.BASE);
                name.setForeground(Theme.TEXT);
                JLabel size = Theme.muted(formatBytes(attachment.size()));
                JPanel texts = new JPanel();
                texts.setOpaque(false);
                texts.setLayout(new BoxLayout(texts, BoxLayout.Y_AXIS));
                texts.add(name);
                texts.add(size);
                JPanel textHolder = new JPanel(new java.awt.GridBagLayout());
                textHolder.setOpaque(false);
                java.awt.GridBagConstraints tc = new java.awt.GridBagConstraints();
                tc.anchor = java.awt.GridBagConstraints.WEST;
                tc.weightx = 1;
                textHolder.add(texts, tc);

                JButton download = Theme.ghostButton("Unduh");
                download.addActionListener(e -> download(attachment));
                JPanel downloadHolder = new JPanel(new java.awt.GridBagLayout());
                downloadHolder.setOpaque(false);
                downloadHolder.add(download);

                row.add(tileHolder, BorderLayout.WEST);
                row.add(textHolder, BorderLayout.CENTER);
                row.add(downloadHolder, BorderLayout.EAST);
                attachmentsPanel.add(row);
                attachmentsPanel.add(Box.createVerticalStrut(8));
            }
        }
        attachmentsPanel.revalidate();
        attachmentsPanel.setMaximumSize(new Dimension(Integer.MAX_VALUE,
                Math.max(22, attachmentsPanel.getPreferredSize().height)));
        attachmentsPanel.repaint();
    }

    private void save() {
        String title = titleField.getText().trim();
        if (title.isEmpty()) {
            JOptionPane.showMessageDialog(this, "Judul card tidak boleh kosong.",
                    "TaskNet", JOptionPane.WARNING_MESSAGE);
            return;
        }
        AssigneeOption option = (AssigneeOption) assigneeCombo.getSelectedItem();
        Priority priority = (Priority) priorityCombo.getSelectedItem();
        api.updateCard(cardId, title, descArea.getText(), priority,
                option == null ? "" : option.id());
    }

    private void delete() {
        int answer = JOptionPane.showConfirmDialog(this,
                "Hapus card \"" + titleField.getText().trim() + "\"?",
                "Hapus card", JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE);
        if (answer == JOptionPane.YES_OPTION) {
            api.deleteCard(cardId);
            closeDialog();
        }
    }

    private void sendComment() {
        String text = commentField.getText().trim();
        if (text.isEmpty()) {
            return;
        }
        api.addComment(cardId, text);
        commentField.setText("");
    }

    private void upload() {
        JFileChooser chooser = new JFileChooser();
        chooser.setDialogTitle("Pilih file untuk diunggah");
        if (chooser.showOpenDialog(this) == JFileChooser.APPROVE_OPTION) {
            File file = chooser.getSelectedFile();
            api.uploadAttachment(cardId, file.toPath());
        }
    }

    private void download(Attachment attachment) {
        JFileChooser chooser = new JFileChooser();
        chooser.setDialogTitle("Simpan lampiran");
        chooser.setSelectedFile(new File(attachment.fileName()));
        if (chooser.showSaveDialog(this) == JFileChooser.APPROVE_OPTION) {
            api.downloadAttachment(cardId, attachment.id(), attachment.fileName(),
                    chooser.getSelectedFile().toPath());
        }
    }

    private String authorName(String userId) {
        for (User user : store.online()) {
            if (user.id().equals(userId)) {
                return user.name();
            }
        }
        return "User";
    }

    private void closeDialog() {
        if (disposed) {
            return;
        }
        disposed = true;
        dispose();
        if (onClose != null) {
            onClose.run();
        }
    }

    private static JLabel label(String text) {
        JLabel label = new JLabel(text);
        label.setFont(new Font(Theme.BASE.getName(), Font.BOLD, 13));
        label.setForeground(Theme.MUTED);
        return label;
    }

    private static JPanel labeledCombo(String text, JComboBox<?> combo) {
        JLabel label = label(text);
        label.setAlignmentX(Component.LEFT_ALIGNMENT);
        combo.setAlignmentX(Component.LEFT_ALIGNMENT);
        combo.setPreferredSize(new Dimension(160, 36));
        combo.setMaximumSize(new Dimension(Integer.MAX_VALUE, 36));
        JPanel panel = new JPanel();
        panel.setOpaque(false);
        panel.setLayout(new BoxLayout(panel, BoxLayout.Y_AXIS));
        panel.add(label);
        panel.add(Box.createVerticalStrut(6));
        panel.add(combo);
        return panel;
    }

    private static JLabel section(String text) {
        JLabel label = new JLabel(text);
        label.setFont(Theme.BOLD.deriveFont(15f));
        label.setForeground(Theme.TEXT);
        label.setAlignmentX(Component.LEFT_ALIGNMENT);
        label.setBorder(BorderFactory.createEmptyBorder(0, 0, 8, 0));
        return label;
    }

    private static String extension(String fileName) {
        int dot = fileName.lastIndexOf('.');
        if (dot < 0 || dot == fileName.length() - 1) {
            return "FILE";
        }
        return fileName.substring(dot + 1);
    }

    private static JLabel hint(String text) {
        JLabel label = new JLabel(text);
        label.setFont(Theme.SMALL);
        label.setForeground(Theme.MUTED);
        label.setAlignmentX(Component.LEFT_ALIGNMENT);
        return label;
    }

    private static String formatBytes(long bytes) {
        if (bytes < 1024) {
            return bytes + " B";
        }
        if (bytes < 1024 * 1024) {
            return String.format("%.1f KB", bytes / 1024.0);
        }
        return String.format("%.1f MB", bytes / (1024.0 * 1024.0));
    }

    private static String escape(String text) {
        return text.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;");
    }
}
