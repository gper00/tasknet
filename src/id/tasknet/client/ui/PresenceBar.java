package id.tasknet.client.ui;

import id.tasknet.common.model.User;
import java.awt.Color;
import java.awt.FlowLayout;
import java.util.List;
import javax.swing.JComponent;
import javax.swing.JPanel;

public final class PresenceBar extends JPanel {
    private static final int MAX_AVATARS = 5;

    private final boolean dark;

    public PresenceBar() {
        this(false);
    }

    /** dark=true untuk dipakai di atas latar gelap (papan). */
    public PresenceBar(boolean dark) {
        super(new FlowLayout(FlowLayout.LEFT, 6, 0));
        this.dark = dark;
        setOpaque(false);
    }

    public void update(List<User> online, String selfId) {
        removeAll();
        Color pillBg = dark ? new Color(255, 255, 255, 30) : new Color(0xDDF7EC);
        Color pillFg = dark ? new Color(255, 255, 255, 235) : new Color(0x0B5D41);
        Color pillDot = dark ? Theme.ACCENT_BRIGHT : Theme.SUCCESS;
        add(Theme.chip(online.size() + " online", pillBg, pillFg, pillDot));

        int shown = 0;
        for (User user : online) {
            if (shown == MAX_AVATARS) {
                break;
            }
            boolean self = user.id().equals(selfId);
            JComponent avatar = self
                    ? Theme.avatar(user.name(), 30, dark ? Theme.ACCENT_BRIGHT : Theme.ACCENT)
                    : Theme.avatar(user.name(), 30);
            avatar.setToolTipText(user.name() + (self ? " (kamu)" : ""));
            add(avatar);
            shown++;
        }
        if (online.size() > MAX_AVATARS) {
            add(Theme.chip("+" + (online.size() - MAX_AVATARS),
                    dark ? new Color(255, 255, 255, 30) : Theme.CHIP,
                    dark ? new Color(255, 255, 255, 220) : Theme.MUTED));
        }
        revalidate();
        repaint();
    }
}
