package id.tasknet.common.util;

public final class Constants {
    public static final String APP_NAME = "TaskNet";
    public static final int PROTOCOL_VERSION = 1;
    public static final int DEFAULT_PORT = 5050;
    public static final int DISCOVERY_PORT = 5051;
    public static final int OUT_QUEUE_CAPACITY = 256;
    public static final int CHUNK_SIZE = 32 * 1024;
    public static final long MAX_FILE_SIZE = 10L * 1024 * 1024;
    public static final int FORMAT_VERSION = 1;
    public static final String DATA_DIR = "tasknet-data";
    public static final int PING_SECONDS = 10;
    public static final int PING_TIMEOUT_SECONDS = 35;
    public static final int AUTOSAVE_SECONDS = 30;

    private Constants() {
    }
}
