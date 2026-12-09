package id.tasknet.common.protocol.payload;

import java.io.Serializable;

public record UploadBegin(String token, String cardId, String fileName, long size)
        implements Serializable {
}
