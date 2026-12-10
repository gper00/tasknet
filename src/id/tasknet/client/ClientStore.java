package id.tasknet.client;

import id.tasknet.common.model.Board;
import id.tasknet.common.model.Card;
import id.tasknet.common.model.TaskList;
import id.tasknet.common.model.User;
import id.tasknet.common.protocol.Message;
import id.tasknet.common.protocol.payload.BoardList;
import id.tasknet.common.protocol.payload.BoardSnapshot;
import id.tasknet.common.protocol.payload.BoardSummary;
import id.tasknet.common.protocol.payload.JoinAccepted;
import id.tasknet.common.protocol.payload.Presence;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.CopyOnWriteArrayList;

/** Cache state di sisi client. Semua method dipanggil dari EDT. */
public final class ClientStore {
    public interface Listener {
        void onChange();
    }

    private final List<Listener> listeners = new CopyOnWriteArrayList<>();
    private User self;
    private List<BoardSummary> boards = List.of();
    private Board board;
    private List<User> online = List.of();

    public void addListener(Listener listener) {
        listeners.add(listener);
    }

    public void removeListener(Listener listener) {
        listeners.remove(listener);
    }

    public void apply(Message message) {
        switch (message.type()) {
            case JOIN_ACCEPTED -> {
                JoinAccepted payload = (JoinAccepted) message.payload();
                self = payload.self();
                boards = payload.boards();
                online = payload.online();
            }
            case BOARD_LIST -> boards = ((BoardList) message.payload()).boards();
            case BOARD_SNAPSHOT -> {
                BoardSnapshot payload = (BoardSnapshot) message.payload();
                board = payload.board();
                online = payload.online();
            }
            case PRESENCE_UPDATE -> online = ((Presence) message.payload()).online();
            default -> {
                return;
            }
        }
        fire();
    }

    public void clearBoard() {
        board = null;
        fire();
    }

    public Optional<Card> findCard(String cardId) {
        if (board == null) {
            return Optional.empty();
        }
        for (TaskList list : board.lists()) {
            for (Card card : list.cards()) {
                if (card.id().equals(cardId)) {
                    return Optional.of(card);
                }
            }
        }
        return Optional.empty();
    }

    private void fire() {
        for (Listener listener : listeners) {
            listener.onChange();
        }
    }

    public User self() {
        return self;
    }

    public List<BoardSummary> boards() {
        return boards;
    }

    public Board board() {
        return board;
    }

    public List<User> online() {
        return online;
    }
}
