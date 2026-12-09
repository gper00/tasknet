package id.tasknet.common.protocol.payload;

import id.tasknet.common.model.User;
import java.io.Serializable;
import java.util.List;

public record JoinAccepted(User self, List<BoardSummary> boards, List<User> online)
        implements Serializable {
    public JoinAccepted {
        boards = boards == null ? List.of() : List.copyOf(boards);
        online = online == null ? List.of() : List.copyOf(online);
    }
}
