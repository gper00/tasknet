package id.tasknet.common.protocol.payload;

import java.io.Serializable;

public record RenameList(String listId, String title) implements Serializable {
}
