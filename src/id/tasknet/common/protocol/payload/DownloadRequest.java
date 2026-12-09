package id.tasknet.common.protocol.payload;

import java.io.Serializable;

public record DownloadRequest(String token, String cardId, String attachmentId)
        implements Serializable {
}
