package id.tasknet.common.protocol.payload;

import java.io.Serializable;

public record ErrorInfo(String code, String message, String correlationId) implements Serializable {
}
