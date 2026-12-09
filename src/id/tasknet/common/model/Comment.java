package id.tasknet.common.model;

import java.io.Serializable;
import java.time.Instant;

public record Comment(String id, String authorId, String text, Instant createdAt) implements Serializable {
}
