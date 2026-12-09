package id.tasknet.common.protocol.payload;

import java.io.Serializable;

public record BoardSummary(String id, String name, int listCount, int cardCount)
        implements Serializable {
}
