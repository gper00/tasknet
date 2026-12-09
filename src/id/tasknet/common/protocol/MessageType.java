package id.tasknet.common.protocol;

public enum MessageType {
    // sesi
    JOIN_REQUEST,
    JOIN_ACCEPTED,
    JOIN_REJECTED,
    PING,
    PONG,
    // board
    BOARD_LIST_REQUEST,
    BOARD_LIST,
    BOARD_CREATE,
    BOARD_OPEN,
    BOARD_CLOSE,
    BOARD_SNAPSHOT,
    BOARD_RENAME,
    BOARD_DELETE,
    // struktur
    LIST_CREATE,
    LIST_RENAME,
    LIST_DELETE,
    CARD_CREATE,
    CARD_UPDATE,
    CARD_DELETE,
    CARD_MOVE,
    COMMENT_ADD,
    // kolaborasi
    PRESENCE_UPDATE,
    // lampiran
    ATTACHMENT_UPLOAD_BEGIN,
    ATTACHMENT_CHUNK,
    ATTACHMENT_END,
    ATTACHMENT_DOWNLOAD_REQUEST,
    ATTACHMENT_DOWNLOAD_BEGIN,
    // sistem
    ERROR,
    SERVER_SHUTDOWN
}
