package id.tasknet.common.protocol.payload;

import java.io.Serializable;

public record DownloadBegin(String token, String fileName, long size) implements Serializable {
}
