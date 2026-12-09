package id.tasknet.common.protocol.payload;

import java.io.Serializable;

public record AddComment(String cardId, String text) implements Serializable {
}
