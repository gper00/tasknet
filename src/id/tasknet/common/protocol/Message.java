package id.tasknet.common.protocol;

import id.tasknet.common.util.Ids;
import java.io.Serializable;

public record Message(String id, MessageType type, String boardId, String senderId,
                      long timestamp, Object payload) implements Serializable {

    private static final long serialVersionUID = 1L;

    public static Message of(MessageType type, String boardId, String senderId, Object payload) {
        return new Message(Ids.newId(), type, boardId, senderId, System.currentTimeMillis(), payload);
    }

    public Message withSender(String newSenderId) {
        return new Message(id, type, boardId, newSenderId, timestamp, payload);
    }

    @Override
    public String toString() {
        return "Message{" + type + ", board=" + boardId + ", from=" + senderId + '}';
    }
}
