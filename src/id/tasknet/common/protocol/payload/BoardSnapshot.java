package id.tasknet.common.protocol.payload;

import id.tasknet.common.model.Board;
import id.tasknet.common.model.User;
import java.io.Serializable;
import java.util.List;

public record BoardSnapshot(Board board, List<User> online) implements Serializable {
    public BoardSnapshot {
        online = online == null ? List.of() : List.copyOf(online);
    }
}
