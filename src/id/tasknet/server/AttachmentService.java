package id.tasknet.server;

import id.tasknet.common.model.Attachment;
import id.tasknet.common.protocol.Message;
import id.tasknet.common.protocol.MessageType;
import id.tasknet.common.protocol.payload.Chunk;
import id.tasknet.common.protocol.payload.DownloadBegin;
import id.tasknet.common.util.AppLog;
import id.tasknet.common.util.Constants;
import id.tasknet.common.util.Ids;
import java.io.BufferedInputStream;
import java.io.BufferedOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.InvalidPathException;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.nio.file.StandardOpenOption;
import java.time.Instant;
import java.util.Arrays;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;

public final class AttachmentService {
    private final Path root;
    private final Map<String, UploadSlot> uploads = new ConcurrentHashMap<>();

    public AttachmentService(Path dataDir) throws IOException {
        this.root = dataDir.resolve("attachments");
        Files.createDirectories(root);
    }

    public void begin(String token, String boardId, String cardId, String fileName,
                      long size, String uploadedBy) throws IOException {
        if (token == null || token.isBlank()) {
            throw new IOException("Token upload tidak valid");
        }
        if (size < 0 || size > Constants.MAX_FILE_SIZE) {
            throw new IOException("Ukuran file melebihi batas 10 MB");
        }
        String safe = sanitize(fileName);
        Path dir = root.resolve(cardId);
        Files.createDirectories(dir);
        Path temp = dir.resolve(token + ".part");
        OutputStream out = new BufferedOutputStream(Files.newOutputStream(temp,
                StandardOpenOption.CREATE, StandardOpenOption.TRUNCATE_EXISTING));
        UploadSlot slot = new UploadSlot(boardId, cardId, fileName, safe, size, uploadedBy, temp, out);
        UploadSlot previous = uploads.put(token, slot);
        if (previous != null) {
            previous.closeQuietly();
        }
        AppLog.info("Upload mulai: " + fileName + " (" + size + " byte) untuk card " + cardId);
    }

    public void writeChunk(String token, byte[] data, boolean last) throws IOException {
        UploadSlot slot = uploads.get(token);
        if (slot == null) {
            throw new IOException("Upload tidak dikenal");
        }
        synchronized (slot) {
            if (slot.closed) {
                throw new IOException("Upload sudah ditutup");
            }
            if (data != null && data.length > 0) {
                long total = slot.received.addAndGet(data.length);
                if (total > slot.size || total > Constants.MAX_FILE_SIZE) {
                    throw new IOException("Data melebihi ukuran yang diumumkan");
                }
                slot.out.write(data);
            }
            if (last) {
                slot.out.close();
                slot.closed = true;
            }
        }
    }

    public Finished finish(String token) throws IOException {
        UploadSlot slot = uploads.remove(token);
        if (slot == null) {
            throw new IOException("Upload tidak dikenal");
        }
        synchronized (slot) {
            if (!slot.closed) {
                slot.out.close();
                slot.closed = true;
            }
        }
        String id = Ids.newId();
        Path finalPath = root.resolve(slot.cardId).resolve(id + "__" + slot.safeName);
        Files.move(slot.temp, finalPath, StandardCopyOption.REPLACE_EXISTING);
        Attachment attachment = new Attachment(id, slot.fileName, slot.received.get(),
                slot.uploadedBy, Instant.now());
        AppLog.info("Upload selesai: " + slot.fileName + " -> " + finalPath.getFileName());
        return new Finished(slot.boardId, slot.cardId, attachment);
    }

    public void download(ClientSession session, String token, String cardId,
                         String attachmentId, String fileName) throws IOException {
        Path path = root.resolve(cardId).resolve(attachmentId + "__" + sanitize(fileName));
        if (!Files.exists(path)) {
            throw new IOException("File lampiran tidak ditemukan di server");
        }
        long size = Files.size(path);
        session.enqueueBlocking(Message.of(MessageType.ATTACHMENT_DOWNLOAD_BEGIN, null, null,
                new DownloadBegin(token, fileName, size)));
        try (InputStream in = new BufferedInputStream(Files.newInputStream(path))) {
            byte[] buffer = new byte[Constants.CHUNK_SIZE];
            int read;
            while ((read = in.read(buffer)) > 0) {
                byte[] data = Arrays.copyOf(buffer, read);
                session.enqueueBlocking(Message.of(MessageType.ATTACHMENT_CHUNK, null, null,
                        new Chunk(token, data, false)));
            }
        }
        session.enqueueBlocking(Message.of(MessageType.ATTACHMENT_CHUNK, null, null,
                new Chunk(token, new byte[0], true)));
        AppLog.info("Download terkirim: " + fileName + " (" + size + " byte)");
    }

    public record Finished(String boardId, String cardId, Attachment attachment) {
    }

    static String sanitize(String name) {
        if (name == null || name.isBlank()) {
            return "file";
        }
        String base;
        try {
            base = Paths.get(name).getFileName().toString();
        } catch (InvalidPathException e) {
            base = name;
        }
        base = base.replaceAll("[^A-Za-z0-9._-]", "_");
        base = base.replaceAll("^\\.+", "");
        if (base.isBlank()) {
            base = "file";
        }
        if (base.length() > 100) {
            base = base.substring(base.length() - 100);
        }
        return base;
    }

    private static final class UploadSlot {
        final String boardId;
        final String cardId;
        final String fileName;
        final String safeName;
        final long size;
        final String uploadedBy;
        final Path temp;
        final OutputStream out;
        final AtomicLong received = new AtomicLong();
        boolean closed;

        UploadSlot(String boardId, String cardId, String fileName, String safeName, long size,
                   String uploadedBy, Path temp, OutputStream out) {
            this.boardId = boardId;
            this.cardId = cardId;
            this.fileName = fileName;
            this.safeName = safeName;
            this.size = size;
            this.uploadedBy = uploadedBy;
            this.temp = temp;
            this.out = out;
        }

        void closeQuietly() {
            try {
                out.close();
            } catch (IOException ignored) {
                // abaikan
            }
        }
    }
}
