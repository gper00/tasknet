package id.tasknet.common.protocol.payload;

import java.io.Serializable;
import java.util.List;

public record BoardList(List<BoardSummary> boards) implements Serializable {
    public BoardList {
        boards = boards == null ? List.of() : List.copyOf(boards);
    }
}
