package id.tasknet.common.protocol.payload;

import java.io.Serializable;

public record Chunk(String token, byte[] data, boolean last) implements Serializable {
}
