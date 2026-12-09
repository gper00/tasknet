package id.tasknet.common.protocol.payload;

import java.io.Serializable;

public record DeleteCard(String cardId) implements Serializable {
}
