package id.tasknet.client;

import id.tasknet.common.model.Priority;
import java.nio.file.Path;

public interface ClientApi {
    void join(String name);

    void requestBoards();

    void createBoard(String name);

    void openBoard(String boardId);

    void closeBoard();

    void renameBoard(String boardId, String name);

    void deleteBoard(String boardId);

    void createList(String title);

    void renameList(String listId, String title);

    void deleteList(String listId);

    void createCard(String listId, String title);

    void updateCard(String cardId, String title, String description,
                    Priority priority, String assigneeId);

    void deleteCard(String cardId);

    void moveCard(String cardId, String toListId, int index);

    void addComment(String cardId, String text);

    void uploadAttachment(String cardId, Path file);

    void downloadAttachment(String cardId, String attachmentId, String fileName, Path target);
}
