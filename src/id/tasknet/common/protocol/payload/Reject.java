package id.tasknet.common.protocol.payload;

import java.io.Serializable;

public record Reject(String reason) implements Serializable {
}
