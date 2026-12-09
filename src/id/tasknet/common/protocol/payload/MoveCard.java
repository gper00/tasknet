package id.tasknet.common.protocol.payload;

import java.io.Serializable;

public record MoveCard(String cardId, String toListId, int index) implements Serializable {
}
