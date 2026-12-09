package id.tasknet.common.model;

import java.io.Serializable;
import java.util.List;

public record TaskList(String id, String title, List<Card> cards) implements Serializable {
    public TaskList {
        cards = cards == null ? List.of() : List.copyOf(cards);
    }
}
