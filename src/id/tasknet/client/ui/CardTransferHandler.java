package id.tasknet.client.ui;

import java.awt.Component;
import java.awt.Point;
import java.awt.datatransfer.DataFlavor;
import java.awt.datatransfer.StringSelection;
import java.awt.datatransfer.Transferable;
import javax.swing.JComponent;
import javax.swing.SwingUtilities;
import javax.swing.TransferHandler;

public final class CardTransferHandler extends TransferHandler {
    @Override
    public int getSourceActions(JComponent component) {
        return MOVE;
    }

    @Override
    protected Transferable createTransferable(JComponent component) {
        if (component instanceof CardPanel card) {
            return new StringSelection(card.cardId());
        }
        return null;
    }

    @Override
    public boolean canImport(TransferSupport support) {
        return support.isDrop() && support.isDataFlavorSupported(DataFlavor.stringFlavor);
    }

    @Override
    public boolean importData(TransferSupport support) {
        if (!canImport(support)) {
            return false;
        }
        try {
            String cardId = (String) support.getTransferable().getTransferData(DataFlavor.stringFlavor);
            JComponent target = (JComponent) support.getComponent();
            CardsPanel panel;
            Point point;
            if (target instanceof CardsPanel cardsPanel) {
                panel = cardsPanel;
                point = support.getDropLocation().getDropPoint();
            } else if (target instanceof CardPanel cardPanel
                    && cardPanel.getParent() instanceof CardsPanel cardsPanel) {
                panel = cardsPanel;
                point = SwingUtilities.convertPoint(cardPanel,
                        support.getDropLocation().getDropPoint(), cardsPanel);
            } else {
                return false;
            }
            int index = 0;
            for (Component child : panel.getComponents()) {
                if (child instanceof CardPanel) {
                    if (point.y < child.getY() + child.getHeight() / 2) {
                        break;
                    }
                    index++;
                }
            }
            panel.api().moveCard(cardId, panel.listId(), index);
            return true;
        } catch (Exception e) {
            return false;
        }
    }
}
