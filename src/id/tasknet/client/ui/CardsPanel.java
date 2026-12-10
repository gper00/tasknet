package id.tasknet.client.ui;

import id.tasknet.client.ClientApi;
import javax.swing.BoxLayout;
import javax.swing.JPanel;

public final class CardsPanel extends JPanel {
    private final String listId;
    private final ClientApi api;

    public CardsPanel(String listId, ClientApi api) {
        this.listId = listId;
        this.api = api;
        setLayout(new BoxLayout(this, BoxLayout.Y_AXIS));
        setOpaque(false);
        setTransferHandler(new CardTransferHandler());
    }

    public String listId() {
        return listId;
    }

    public ClientApi api() {
        return api;
    }
}
