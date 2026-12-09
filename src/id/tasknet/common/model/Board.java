package id.tasknet.common.model;

import java.io.Serializable;
import java.time.Instant;
import java.util.List;

public record Board(String id, String name, List<TaskList> lists, long revision,
                    Instant createdAt, Instant updatedAt) implements Serializable {

    public Board {
        lists = lists == null ? List.of() : List.copyOf(lists);
    }
}
