package id.tasknet.server;

import id.tasknet.common.model.Board;
import id.tasknet.common.model.User;
import java.io.Serializable;
import java.util.List;

public record PersistedState(int formatVersion, List<Board> boards, List<User> knownUsers,
                             long savedAtEpochMillis) implements Serializable {
    public PersistedState {
        boards = boards == null ? List.of() : List.copyOf(boards);
        knownUsers = knownUsers == null ? List.of() : List.copyOf(knownUsers);
    }
}
