package id.tasknet.common.protocol.payload;

import java.io.Serializable;

public record CreateBoard(String name) implements Serializable {
}
