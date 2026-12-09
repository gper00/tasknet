package id.tasknet.common.model;

import java.io.Serializable;
import java.time.Instant;

public record Attachment(String id, String fileName, long size, String uploadedBy,
                         Instant uploadedAt) implements Serializable {
}
