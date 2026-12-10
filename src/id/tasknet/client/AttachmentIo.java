package id.tasknet.client;

import id.tasknet.common.protocol.Message;
import id.tasknet.common.protocol.MessageType;
import id.tasknet.common.protocol.payload.Chunk;
import id.tasknet.common.protocol.payload.DownloadBegin;
import id.tasknet.common.protocol.payload.UploadBegin;
import id.tasknet.common.protocol.payload.UploadEnd;
import id.tasknet.common.util.Constants;
import id.tasknet.common.util.Ids;
import java.io.BufferedInputStream;
import java.io.BufferedOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.util.Arrays;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.function.Consumer;

public final class AttachmentIo {
    private final Connection connection;
    private final ExecutorService io = Executors.newFixedThreadPool(2, runnable -> {
        Thread thread = new Thread(runnable, "cli-io");
        thread.setDaemon(true);
        return thread;
    });
    private final Map<String, Path> targets = new ConcurrentHashMap<>();
    private final Map<String, OutputStream> downloads = new ConcurrentHashMap<>();
    private volatile Consumer<String> errorHandler = message -> {
    };

    public AttachmentIo(Connection connection) {
        this.connection = connection;
    }

    public void setErrorHandler(Consumer<String> handler) {
        this.errorHandler = handler;
    }

    public void shutdown() {
        io.shutdownNow();
    }

    public void expectDownload(String token, Path target) {
        targets.put(token, target);
    }

    public void upload(String boardId, String cardId, Path file) {
        io.submit(() -> doUpload(boardId, cardId, file));
    }

    private void doUpload(String boardId, String cardId, Path file) {
        try {
            long size = Files.size(file);
            if (size > Constants.MAX_FILE_SIZE) {
                throw new IOException("Ukuran file melebihi 10 MB");
            }
            String token = Ids.newId();
            connection.send(Message.of(MessageType.ATTACHMENT_UPLOAD_BEGIN, boardId, null,
                    new UploadBegin(token, cardId, file.getFileName().toString(), size)));
            try (InputStream in = new BufferedInputStream(Files.newInputStream(file))) {
                byte[] buffer = new byte[Constants.CHUNK_SIZE];
                int read;
                while ((read = in.read(buffer)) > 0) {
                    byte[] data = Arrays.copyOf(buffer, read);
                    connection.send(Message.of(MessageType.ATTACHMENT_CHUNK, boardId, null,
                            new Chunk(token, data, false)));
                }
            }
            connection.send(Message.of(MessageType.ATTACHMENT_END, boardId, null, new UploadEnd(token)));
        } catch (Exception e) {
            errorHandler.accept("Upload gagal: " + e.getMessage());
        }
    }

    public void handle(Message message) {
        io.submit(() -> {
            try {
                if (message.type() == MessageType.ATTACHMENT_DOWNLOAD_BEGIN) {
                    DownloadBegin begin = (DownloadBegin) message.payload();
                    Path target = targets.remove(begin.token());
                    if (target == null) {
                        return;
                    }
                    Path parent = target.toAbsolutePath().getParent();
                    if (parent != null) {
                        Files.createDirectories(parent);
                    }
                    downloads.put(begin.token(), new BufferedOutputStream(Files.newOutputStream(target,
                            StandardOpenOption.CREATE, StandardOpenOption.TRUNCATE_EXISTING)));
                } else if (message.type() == MessageType.ATTACHMENT_CHUNK) {
                    Chunk chunk = (Chunk) message.payload();
                    OutputStream out = downloads.get(chunk.token());
                    if (out == null) {
                        return;
                    }
                    if (chunk.data() != null && chunk.data().length > 0) {
                        out.write(chunk.data());
                    }
                    if (chunk.last()) {
                        out.close();
                        downloads.remove(chunk.token());
                    }
                }
            } catch (Exception e) {
                errorHandler.accept("Download gagal: " + e.getMessage());
            }
        });
    }
}
