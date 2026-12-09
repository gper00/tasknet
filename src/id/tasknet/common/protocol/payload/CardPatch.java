package id.tasknet.common.protocol.payload;

import id.tasknet.common.model.Priority;
import java.io.Serializable;

/** Field null berarti tidak diubah. assigneeId string kosong berarti dikosongkan. */
public record CardPatch(String cardId, String title, String description,
                        Priority priority, String assigneeId) implements Serializable {
}
