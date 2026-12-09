package id.tasknet.common.model;

import java.io.Serializable;
import java.time.Instant;
import java.util.List;

public record Card(String id, String title, String description, Priority priority,
                   String assigneeId, List<Comment> comments, List<Attachment> attachments,
                   Instant createdAt, Instant updatedAt) implements Serializable {

    public Card {
        comments = comments == null ? List.of() : List.copyOf(comments);
        attachments = attachments == null ? List.of() : List.copyOf(attachments);
        priority = priority == null ? Priority.MEDIUM : priority;
    }
}
