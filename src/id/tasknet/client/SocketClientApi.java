package id.tasknet.client;

import id.tasknet.common.model.Priority;
import id.tasknet.common.protocol.Message;
import id.tasknet.common.protocol.MessageType;
import id.tasknet.common.protocol.payload.AddComment;
import id.tasknet.common.protocol.payload.CardPatch;
import id.tasknet.common.protocol.payload.CreateBoard;
import id.tasknet.common.protocol.payload.CreateCard;
import id.tasknet.common.protocol.payload.CreateList;
import id.tasknet.common.protocol.payload.DeleteCard;
import id.tasknet.common.protocol.payload.DeleteList;
import id.tasknet.common.protocol.payload.DownloadRequest;
import id.tasknet.common.protocol.payload.JoinRequest;
import id.tasknet.common.protocol.payload.MoveCard;
import id.tasknet.common.protocol.payload.RenameBoard;
import id.tasknet.common.protocol.payload.RenameList;
import id.tasknet.common.util.Ids;
import java.nio.file.Path;

public final class SocketClientApi implements ClientApi {
    private final Connection connection;
    private final AttachmentIo attachments;
    private volatile String boardId;

    public SocketClientApi(Connection connection, AttachmentIo attachments) {
        this.connection = connection;
        this.attachments = attachments;
    }

    private void send(MessageType type, Object payload) {
        connection.send(Message.of(type, boardId, null, payload));
    }

    @Override
    public void join(String name) {
        connection.send(Message.of(MessageType.JOIN_REQUEST, null, null, new JoinRequest(name)));
    }

    @Override
    public void requestBoards() {
        connection.send(Message.of(MessageType.BOARD_LIST_REQUEST, null, null, null));
    }

    @Override
    public void createBoard(String name) {
        connection.send(Message.of(MessageType.BOARD_CREATE, null, null, new CreateBoard(name)));
    }

    @Override
    public void openBoard(String id) {
        boardId = id;
        connection.send(Message.of(MessageType.BOARD_OPEN, id, null, null));
    }

    @Override
    public void closeBoard() {
        connection.send(Message.of(MessageType.BOARD_CLOSE, boardId, null, null));
        boardId = null;
    }

    @Override
    public void renameBoard(String id, String name) {
        connection.send(Message.of(MessageType.BOARD_RENAME, id, null, new RenameBoard(name)));
    }

    @Override
    public void deleteBoard(String id) {
        connection.send(Message.of(MessageType.BOARD_DELETE, id, null, null));
    }

    @Override
    public void createList(String title) {
        send(MessageType.LIST_CREATE, new CreateList(title));
    }

    @Override
    public void renameList(String listId, String title) {
        send(MessageType.LIST_RENAME, new RenameList(listId, title));
    }

    @Override
    public void deleteList(String listId) {
        send(MessageType.LIST_DELETE, new DeleteList(listId));
    }

    @Override
    public void createCard(String listId, String title) {
        send(MessageType.CARD_CREATE, new CreateCard(listId, title));
    }

    @Override
    public void updateCard(String cardId, String title, String description,
                           Priority priority, String assigneeId) {
        send(MessageType.CARD_UPDATE, new CardPatch(cardId, title, description, priority, assigneeId));
    }

    @Override
    public void deleteCard(String cardId) {
        send(MessageType.CARD_DELETE, new DeleteCard(cardId));
    }

    @Override
    public void moveCard(String cardId, String toListId, int index) {
        send(MessageType.CARD_MOVE, new MoveCard(cardId, toListId, index));
    }

    @Override
    public void addComment(String cardId, String text) {
        send(MessageType.COMMENT_ADD, new AddComment(cardId, text));
    }

    @Override
    public void uploadAttachment(String cardId, Path file) {
        attachments.upload(boardId, cardId, file);
    }

    @Override
    public void downloadAttachment(String cardId, String attachmentId, String fileName, Path target) {
        String token = Ids.newId();
        attachments.expectDownload(token, target);
        connection.send(Message.of(MessageType.ATTACHMENT_DOWNLOAD_REQUEST, boardId, null,
                new DownloadRequest(token, cardId, attachmentId)));
    }
}
