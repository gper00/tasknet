package id.tasknet.client;

import id.tasknet.common.util.Constants;
import java.io.File;
import java.io.IOException;
import java.net.InetSocketAddress;
import java.net.Socket;
import java.nio.file.Files;
import java.nio.file.Path;

public final class ServerProcess {
    private ServerProcess() {
    }

    public static Process start(int port) throws IOException {
        String javaBin = Path.of(System.getProperty("java.home"), "bin", "java").toString();
        String classpath = System.getProperty("java.class.path");
        Path dataDir = Path.of(Constants.DATA_DIR);
        Files.createDirectories(dataDir);
        ProcessBuilder builder = new ProcessBuilder(javaBin, "-cp", classpath,
                "id.tasknet.server.TaskNetServer", String.valueOf(port));
        builder.redirectErrorStream(true);
        builder.redirectOutput(ProcessBuilder.Redirect.appendTo(
                dataDir.resolve("server.log").toFile()));
        builder.directory(new File("."));
        return builder.start();
    }

    public static void waitForPort(String host, int port, int timeoutMs) throws IOException {
        long deadline = System.currentTimeMillis() + timeoutMs;
        IOException last = null;
        while (System.currentTimeMillis() < deadline) {
            try (Socket socket = new Socket()) {
                socket.connect(new InetSocketAddress(host, port), 400);
                return;
            } catch (IOException e) {
                last = e;
                try {
                    Thread.sleep(150);
                } catch (InterruptedException interrupted) {
                    Thread.currentThread().interrupt();
                    throw new IOException("Interrupted", interrupted);
                }
            }
        }
        throw new IOException("Server tidak siap di port " + port + ": "
                + (last == null ? "timeout" : last.getMessage()));
    }
}
