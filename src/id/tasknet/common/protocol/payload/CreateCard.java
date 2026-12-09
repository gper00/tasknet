package id.tasknet.common.protocol.payload;

import java.io.Serializable;

public record CreateCard(String listId, String title) implements Serializable {
}
