package id.tasknet.common.util;

import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.Consumer;

/** Logger sederhana: console + listener (dipakai ServerWindow). */
public final class AppLog {
    public enum Level { INFO, WARN, ERROR }

    private static final DateTimeFormatter TIME = DateTimeFormatter.ofPattern("HH:mm:ss");
    private static final List<Consumer<String>> LISTENERS = new CopyOnWriteArrayList<>();

    private AppLog() {
    }

    public static void addListener(Consumer<String> listener) {
        LISTENERS.add(listener);
    }

    public static void info(String message) {
        write(Level.INFO, message, null);
    }

    public static void warn(String message) {
        write(Level.WARN, message, null);
    }

    public static void error(String message, Throwable t) {
        write(Level.ERROR, message, t);
    }

    private static void write(Level level, String message, Throwable t) {
        String line = "[" + LocalTime.now().format(TIME) + "] ["
                + Thread.currentThread().getName() + "] " + level + "  " + message;
        System.err.println(line);
        if (t != null) {
            t.printStackTrace(System.err);
        }
        for (Consumer<String> listener : LISTENERS) {
            try {
                listener.accept(line);
            } catch (RuntimeException ignored) {
                // listener rusak tidak boleh menjatuhkan proses
            }
        }
    }
}
