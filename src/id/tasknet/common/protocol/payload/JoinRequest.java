package id.tasknet.common.protocol.payload;

import java.io.Serializable;

public record JoinRequest(String name) implements Serializable {
}
