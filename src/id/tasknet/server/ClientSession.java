package id.tasknet.server;

import id.tasknet.common.model.User;
import id.tasknet.common.protocol.Message;
import id.tasknet.common.protocol.MessageType;
import id.tasknet.common.util.AppLog;
import id.tasknet.common.util.Constants;
import java.io.BufferedInputStream;
import java.io.BufferedOutputStream;
import java.io.EOFException;
import java.io.IOException;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import java.net.Socket;
import java.net.SocketException;
import java.util.concurrent.ArrayBlockingQueue;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;

public final class ClientSession {
    private final TaskNetServer server;
    private final Socket socket;
    private final String remote;
    private final BlockingQueue<Message> outQueue = new ArrayBlockingQueue<>(Constants.OUT_QUEUE_CAPACITY);
    private final AtomicBoolean closed = new AtomicBoolean();
    private ObjectOutputStream out;
    private ObjectInputStream in;
    private Thread readerThread;
    private Thread writerThread;
    private volatile User user;
    private volatile String openBoardId;

    ClientSession(TaskNetServer server, Socket socket) {
        this.server = server;
        this.socket = socket;
        this.remote = String.valueOf(socket.getRemoteSocketAddress());
    }

    void start() throws IOException {
        out = new ObjectOutputStream(new BufferedOutputStream(socket.getOutputStream()));
        out.flush();
        in = new ObjectInputStream(new BufferedInputStream(socket.getInputStream()));
        writerThread = new Thread(this::writeLoop, "srv-write-" + shortRemote());
        readerThread = new Thread(this::readLoop, "srv-read-" + shortRemote());
        writerThread.setDaemon(true);
        readerThread.setDaemon(true);
        writerThread.start();
        readerThread.start();
    }

    private void readLoop() {
        try {
            while (!closed.get()) {
                Object object = in.readObject();
                if (!(object instanceof Message message)) {
                    continue;
                }
                if (message.type() == MessageType.ATTACHMENT_CHUNK) {
                    server.fileExecutor().submit(() -> server.handleChunk(this, message));
                } else {
                    server.commandExecutor().submit(() -> server.handle(this, message));
                }
            }
        } catch (EOFException | SocketException e) {
            // disconnect normal
        } catch (Exception e) {
            if (!closed.get()) {
                AppLog.warn("Session " + remote + " terputus: " + e.getMessage());
            }
        } finally {
            close();
        }
    }

    private void writeLoop() {
        try {
            while (!closed.get()) {
                Message message = outQueue.take();
                out.writeObject(message);
                out.reset();
                out.flush();
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        } catch (IOException e) {
            if (!closed.get()) {
                AppLog.warn("Gagal mengirim ke " + remote + ": " + e.getMessage());
            }
        } finally {
            close();
        }
    }

    public boolean enqueue(Message message) {
        if (closed.get()) {
            return false;
        }
        if (!outQueue.offer(message)) {
            AppLog.warn("Antrean keluar penuh untuk " + remote + ", session ditutup");
            close();
            return false;
        }
        return true;
    }

    public void enqueueBlocking(Message message) throws IOException {
        if (closed.get()) {
            throw new IOException("Session sudah tertutup");
        }
        try {
            if (!outQueue.offer(message, 15, TimeUnit.SECONDS)) {
                close();
                throw new IOException("Antrean keluar penuh");
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IOException("Interrupted", e);
        }
    }

    public void close() {
        if (!closed.compareAndSet(false, true)) {
            return;
        }
        try {
            socket.close();
        } catch (IOException ignored) {
            // abaikan
        }
        if (readerThread != null) {
            readerThread.interrupt();
        }
        if (writerThread != null) {
            writerThread.interrupt();
        }
        server.onSessionClosed(this);
    }

    public User getUser() {
        return user;
    }

    public void setUser(User user) {
        this.user = user;
    }

    public String getOpenBoardId() {
        return openBoardId;
    }

    public void setOpenBoardId(String openBoardId) {
        this.openBoardId = openBoardId;
    }

    public String getRemote() {
        return remote;
    }

    private String shortRemote() {
        String value = remote;
        int slash = value.lastIndexOf('/');
        if (slash >= 0) {
            value = value.substring(slash + 1);
        }
        return value.replace(':', '-');
    }
}
