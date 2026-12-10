package id.tasknet.client;

import id.tasknet.common.protocol.Message;
import id.tasknet.common.protocol.MessageType;
import id.tasknet.common.util.Constants;
import java.io.BufferedInputStream;
import java.io.BufferedOutputStream;
import java.io.IOException;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import java.net.InetSocketAddress;
import java.net.Socket;
import java.util.concurrent.ArrayBlockingQueue;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;

public final class Connection implements AutoCloseable {
    public interface Listener {
        void onMessage(Message message);

        void onClosed(String reason);
    }

    private final BlockingQueue<Message> outQueue = new ArrayBlockingQueue<>(Constants.OUT_QUEUE_CAPACITY);
    private final AtomicBoolean closed = new AtomicBoolean();
    private Socket socket;
    private ObjectOutputStream out;
    private ObjectInputStream in;
    private Listener listener;
    private Thread readerThread;
    private Thread writerThread;
    private ScheduledExecutorService pinger;
    private volatile long lastPong = System.currentTimeMillis();

    public void connect(String host, int port, int timeoutMs) throws IOException {
        socket = new Socket();
        socket.connect(new InetSocketAddress(host, port), timeoutMs);
        socket.setTcpNoDelay(true);
        out = new ObjectOutputStream(new BufferedOutputStream(socket.getOutputStream()));
        out.flush();
        in = new ObjectInputStream(new BufferedInputStream(socket.getInputStream()));
        lastPong = System.currentTimeMillis();
    }

    public void start(Listener newListener) {
        this.listener = newListener;
        readerThread = new Thread(this::readLoop, "cli-read");
        writerThread = new Thread(this::writeLoop, "cli-write");
        readerThread.setDaemon(true);
        writerThread.setDaemon(true);
        readerThread.start();
        writerThread.start();
        pinger = Executors.newSingleThreadScheduledExecutor(runnable -> {
            Thread thread = new Thread(runnable, "cli-ping");
            thread.setDaemon(true);
            return thread;
        });
        pinger.scheduleAtFixedRate(this::ping, Constants.PING_SECONDS, Constants.PING_SECONDS,
                TimeUnit.SECONDS);
    }

    private void readLoop() {
        try {
            while (!closed.get()) {
                Object object = in.readObject();
                if (!(object instanceof Message message)) {
                    continue;
                }
                if (message.type() == MessageType.PONG) {
                    lastPong = System.currentTimeMillis();
                    continue;
                }
                if (message.type() == MessageType.PING) {
                    send(Message.of(MessageType.PONG, null, null, null));
                    continue;
                }
                if (listener != null) {
                    listener.onMessage(message);
                }
            }
        } catch (Exception e) {
            closeInternal("Koneksi terputus: " + e.getMessage());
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
        } catch (Exception e) {
            closeInternal("Gagal mengirim data: " + e.getMessage());
        }
    }

    private void ping() {
        if (closed.get()) {
            return;
        }
        send(Message.of(MessageType.PING, null, null, null));
        long silence = System.currentTimeMillis() - lastPong;
        if (silence > Constants.PING_TIMEOUT_SECONDS * 1000L) {
            closeInternal("Koneksi ke server timeout");
        }
    }

    public boolean send(Message message) {
        if (closed.get()) {
            return false;
        }
        if (!outQueue.offer(message)) {
            closeInternal("Antrean keluar penuh");
            return false;
        }
        return true;
    }

    public void closeQuietly() {
        closeInternal(null);
    }

    @Override
    public void close() {
        closeInternal("Koneksi ditutup");
    }

    private void closeInternal(String reason) {
        if (!closed.compareAndSet(false, true)) {
            return;
        }
        try {
            if (socket != null) {
                socket.close();
            }
        } catch (IOException ignored) {
            // abaikan
        }
        if (readerThread != null) {
            readerThread.interrupt();
        }
        if (writerThread != null) {
            writerThread.interrupt();
        }
        if (pinger != null) {
            pinger.shutdownNow();
        }
        if (listener != null) {
            listener.onClosed(reason);
        }
    }
}
