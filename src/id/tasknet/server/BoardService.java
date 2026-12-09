package id.tasknet.server;

import id.tasknet.common.model.Attachment;
import id.tasknet.common.model.Board;
import id.tasknet.common.model.Card;
import id.tasknet.common.model.Comment;
import id.tasknet.common.model.Priority;
import id.tasknet.common.model.TaskList;
import id.tasknet.common.protocol.payload.BoardSummary;
import id.tasknet.common.protocol.payload.CardPatch;
import id.tasknet.common.util.Checks;
import id.tasknet.common.util.Ids;
import java.time.Instant;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Satu-satunya pemilik state board. Semua method disinkronkan karena autosave
 * membaca snapshot dari thread lain. Mutasi dijalankan berurutan oleh CommandExecutor.
 */
public final class BoardService {
    private final Map<String, Board> boards = new LinkedHashMap<>();

    public synchronized void restore(List<Board> restored) {
        boards.clear();
        for (Board board : restored) {
            boards.put(board.id(), board);
        }
    }

    public synchronized List<Board> snapshot() {
        return new ArrayList<>(boards.values());
    }

    public synchronized List<BoardSummary> summaries() {
        List<BoardSummary> result = new ArrayList<>();
        for (Board board : boards.values()) {
            int cards = board.lists().stream().mapToInt(list -> list.cards().size()).sum();
            result.add(new BoardSummary(board.id(), board.name(), board.lists().size(), cards));
        }
        return result;
    }

    public synchronized Board get(String boardId) {
        Board board = boards.get(boardId);
        if (board == null) {
            throw new ValidationException("Board tidak ditemukan");
        }
        return board;
    }

    public synchronized Board createBoard(String name) {
        String clean = Checks.requireText(name, "Nama board");
        Instant now = Instant.now();
        Board board = new Board(Ids.newId(), clean, List.of(), 1, now, now);
        boards.put(board.id(), board);
        return board;
    }

    public synchronized Board renameBoard(String boardId, String name) {
        Board board = get(boardId);
        String clean = Checks.requireText(name, "Nama board");
        return bump(board, board.lists(), clean);
    }

    public synchronized void deleteBoard(String boardId) {
        if (boards.remove(boardId) == null) {
            throw new ValidationException("Board tidak ditemukan");
        }
    }

    public synchronized Board createList(String boardId, String title) {
        Board board = get(boardId);
        TaskList list = new TaskList(Ids.newId(), Checks.requireText(title, "Judul list"), List.of());
        List<TaskList> lists = new ArrayList<>(board.lists());
        lists.add(list);
        return bump(board, lists, board.name());
    }

    public synchronized Board renameList(String boardId, String listId, String title) {
        Board board = get(boardId);
        int index = indexOfList(board, listId);
        List<TaskList> lists = new ArrayList<>(board.lists());
        TaskList old = lists.get(index);
        lists.set(index, new TaskList(old.id(), Checks.requireText(title, "Judul list"), old.cards()));
        return bump(board, lists, board.name());
    }

    public synchronized Board deleteList(String boardId, String listId) {
        Board board = get(boardId);
        int index = indexOfList(board, listId);
        List<TaskList> lists = new ArrayList<>(board.lists());
        lists.remove(index);
        return bump(board, lists, board.name());
    }

    public synchronized Board createCard(String boardId, String listId, String title) {
        Board board = get(boardId);
        int index = indexOfList(board, listId);
        Instant now = Instant.now();
        Card card = new Card(Ids.newId(), Checks.requireText(title, "Judul card"), "",
                Priority.MEDIUM, null, List.of(), List.of(), now, now);
        List<TaskList> lists = new ArrayList<>(board.lists());
        TaskList list = lists.get(index);
        List<Card> cards = new ArrayList<>(list.cards());
        cards.add(card);
        lists.set(index, new TaskList(list.id(), list.title(), cards));
        return bump(board, lists, board.name());
    }

    public synchronized Board updateCard(String boardId, CardPatch patch) {
        Board board = get(boardId);
        int listIndex = -1;
        int cardIndex = -1;
        Card card = null;
        for (int i = 0; i < board.lists().size(); i++) {
            int found = indexOfCard(board.lists().get(i), patch.cardId());
            if (found >= 0) {
                listIndex = i;
                cardIndex = found;
                card = board.lists().get(i).cards().get(found);
                break;
            }
        }
        if (card == null) {
            throw new ValidationException("Card tidak ditemukan");
        }
        String title = patch.title() == null ? card.title() : Checks.requireText(patch.title(), "Judul card");
        String description = patch.description() == null ? card.description() : patch.description();
        Priority priority = patch.priority() == null ? card.priority() : patch.priority();
        String assignee = patch.assigneeId() == null
                ? card.assigneeId()
                : (patch.assigneeId().isBlank() ? null : patch.assigneeId());
        Card updated = new Card(card.id(), title, description, priority, assignee,
                card.comments(), card.attachments(), card.createdAt(), Instant.now());
        List<TaskList> lists = new ArrayList<>(board.lists());
        TaskList list = lists.get(listIndex);
        List<Card> cards = new ArrayList<>(list.cards());
        cards.set(cardIndex, updated);
        lists.set(listIndex, new TaskList(list.id(), list.title(), cards));
        return bump(board, lists, board.name());
    }

    public synchronized Board deleteCard(String boardId, String cardId) {
        Board board = get(boardId);
        for (int i = 0; i < board.lists().size(); i++) {
            TaskList list = board.lists().get(i);
            int found = indexOfCard(list, cardId);
            if (found >= 0) {
                List<TaskList> lists = new ArrayList<>(board.lists());
                List<Card> cards = new ArrayList<>(list.cards());
                cards.remove(found);
                lists.set(i, new TaskList(list.id(), list.title(), cards));
                return bump(board, lists, board.name());
            }
        }
        throw new ValidationException("Card tidak ditemukan");
    }

    public synchronized Board moveCard(String boardId, String cardId, String toListId, int index) {
        Board board = get(boardId);
        int sourceIndex = -1;
        int cardIndex = -1;
        Card card = null;
        for (int i = 0; i < board.lists().size(); i++) {
            int found = indexOfCard(board.lists().get(i), cardId);
            if (found >= 0) {
                sourceIndex = i;
                cardIndex = found;
                card = board.lists().get(i).cards().get(found);
                break;
            }
        }
        if (card == null) {
            throw new ValidationException("Card tidak ditemukan");
        }
        int targetIndex = indexOfList(board, toListId);
        List<TaskList> lists = new ArrayList<>(board.lists());

        TaskList source = lists.get(sourceIndex);
        List<Card> sourceCards = new ArrayList<>(source.cards());
        sourceCards.remove(cardIndex);
        lists.set(sourceIndex, new TaskList(source.id(), source.title(), sourceCards));

        TaskList target = lists.get(targetIndex);
        List<Card> targetCards = new ArrayList<>(target.cards());
        int insertAt = Math.max(0, Math.min(index, targetCards.size()));
        targetCards.add(insertAt, card);
        lists.set(targetIndex, new TaskList(target.id(), target.title(), targetCards));

        return bump(board, lists, board.name());
    }

    public synchronized Board addComment(String boardId, String cardId, String authorId, String text) {
        Board board = get(boardId);
        Comment comment = new Comment(Ids.newId(), authorId, Checks.requireText(text, "Komentar"), Instant.now());
        return updateCardInternal(board, cardId, card -> new Card(card.id(), card.title(), card.description(),
                card.priority(), card.assigneeId(), append(card.comments(), comment), card.attachments(),
                card.createdAt(), Instant.now()));
    }

    public synchronized Board addAttachment(String boardId, String cardId, Attachment attachment) {
        Board board = get(boardId);
        return updateCardInternal(board, cardId, card -> new Card(card.id(), card.title(), card.description(),
                card.priority(), card.assigneeId(), card.comments(), append(card.attachments(), attachment),
                card.createdAt(), Instant.now()));
    }

    public synchronized Optional<Attachment> findAttachment(String boardId, String cardId, String attachmentId) {
        Board board = get(boardId);
        for (TaskList list : board.lists()) {
            for (Card card : list.cards()) {
                if (card.id().equals(cardId)) {
                    return card.attachments().stream()
                            .filter(a -> a.id().equals(attachmentId))
                            .findFirst();
                }
            }
        }
        return Optional.empty();
    }

    private Board updateCardInternal(Board board, String cardId, java.util.function.UnaryOperator<Card> change) {
        for (int i = 0; i < board.lists().size(); i++) {
            TaskList list = board.lists().get(i);
            int found = indexOfCard(list, cardId);
            if (found >= 0) {
                List<TaskList> lists = new ArrayList<>(board.lists());
                List<Card> cards = new ArrayList<>(list.cards());
                cards.set(found, change.apply(cards.get(found)));
                lists.set(i, new TaskList(list.id(), list.title(), cards));
                return bump(board, lists, board.name());
            }
        }
        throw new ValidationException("Card tidak ditemukan");
    }

    private static <T> List<T> append(List<T> source, T item) {
        List<T> copy = new ArrayList<>(source);
        copy.add(item);
        return copy;
    }

    private Board bump(Board board, List<TaskList> lists, String name) {
        Board updated = new Board(board.id(), name, lists, board.revision() + 1,
                board.createdAt(), Instant.now());
        boards.put(board.id(), updated);
        return updated;
    }

    private static int indexOfList(Board board, String listId) {
        for (int i = 0; i < board.lists().size(); i++) {
            if (board.lists().get(i).id().equals(listId)) {
                return i;
            }
        }
        throw new ValidationException("List tidak ditemukan");
    }

    private static int indexOfCard(TaskList list, String cardId) {
        for (int i = 0; i < list.cards().size(); i++) {
            if (list.cards().get(i).id().equals(cardId)) {
                return i;
            }
        }
        return -1;
    }
}
