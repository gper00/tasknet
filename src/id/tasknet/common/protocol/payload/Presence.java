package id.tasknet.common.protocol.payload;

import id.tasknet.common.model.User;
import java.io.Serializable;
import java.util.List;

public record Presence(List<User> online) implements Serializable {
    public Presence {
        online = online == null ? List.of() : List.copyOf(online);
    }
}
