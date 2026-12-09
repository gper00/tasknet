package id.tasknet.common.protocol.payload;

import java.io.Serializable;

public record UploadEnd(String token) implements Serializable {
}
