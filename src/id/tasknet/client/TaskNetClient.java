package id.tasknet.client;

import id.tasknet.client.ui.BoardFrame;
import id.tasknet.client.ui.DashboardFrame;
import id.tasknet.client.ui.LauncherFrame;
import id.tasknet.client.ui.Theme;
import id.tasknet.common.protocol.Message;
import id.tasknet.common.protocol.MessageType;
import id.tasknet.common.protocol.payload.ErrorInfo;
import id.tasknet.common.protocol.payload.Reject;
import java.util.function.Consumer;
import javax.swing.JOptionPane;
import javax.swing.SwingUtilities;

public final class TaskNetClient {
    private LauncherFrame launcher;
    private Connection connection;
    private ClientStore store;
    private SocketClientApi api;
    private AttachmentIo attachmentIo;
    private DashboardFrame dashboard;
    private BoardFrame boardFrame;
    private Process hostProcess;

    public void start() {
        Theme.install();
        SwingUtilities.invokeLater(() -> {
            launcher = new LauncherFrame(this);
            launcher.setVisible(true);
        });
    }

    public void connect(String host, int port, String name, boolean hostMode,
                        Consumer<String> onError, Runnable onConnected) {
        Thread thread = new Thread(() -> {
            try {
                if (hostMode) {
                    hostProcess = ServerProcess.start(port);
                    ServerProcess.waitForPort("127.0.0.1", port, 15000);
                }
                Connection conn = new Connection();
                conn.connect(host, port, 5000);
                AttachmentIo io = new AttachmentIo(conn);
                io.setErrorHandler(message -> SwingUtilities.invokeLater(() -> showError(message)));
                ClientStore newStore = new ClientStore();
                SocketClientApi newApi = new SocketClientApi(conn, io);

                this.connection = conn;
                this.attachmentIo = io;
                this.store = newStore;
                this.api = newApi;

                conn.start(listenerFor(conn));
                newApi.join(name);
                SwingUtilities.invokeLater(onConnected);
            } catch (Exception e) {
                stopHostProcess();
                SwingUtilities.invokeLater(() -> onError.accept("Gagal terhubung: " + e.getMessage()));
            }
        }, "cli-connect");
        thread.setDaemon(true);
        thread.start();
    }

    private Connection.Listener listenerFor(Connection conn) {
        return new Connection.Listener() {
            @Override
            public void onMessage(Message message) {
                SwingUtilities.invokeLater(() -> handleMessage(conn, message));
            }

            @Override
            public void onClosed(String reason) {
                SwingUtilities.invokeLater(() -> {
                    if (connection == conn) {
                        handleDisconnect(reason);
                    }
                });
            }
        };
    }

    private void handleMessage(Connection conn, Message message) {
        if (connection != conn || store == null) {
            return;
        }
        switch (message.type()) {
            case JOIN_ACCEPTED -> {
                store.apply(message);
                openDashboard();
            }
            case JOIN_REJECTED -> {
                Reject reject = (Reject) message.payload();
                Connection current = connection;
                connection = null;
                if (current != null) {
                    current.closeQuietly();
                }
                launcher.reset();
                launcher.showError(reject.reason());
            }
            case ATTACHMENT_DOWNLOAD_BEGIN, ATTACHMENT_CHUNK -> {
                if (attachmentIo != null) {
                    attachmentIo.handle(message);
                }
            }
            case ERROR -> {
                ErrorInfo error = (ErrorInfo) message.payload();
                showError(error.message());
            }
            case SERVER_SHUTDOWN -> handleDisconnect("Server dimatikan");
            default -> {
                store.apply(message);
                if (message.type() == MessageType.BOARD_SNAPSHOT) {
                    ensureBoardFrame();
                } else if (message.type() == MessageType.BOARD_LIST) {
                    checkBoardStillExists();
                }
            }
        }
    }

    private void openDashboard() {
        if (dashboard != null) {
            return;
        }
        dashboard = new DashboardFrame(api, store, this::logout);
        dashboard.setVisible(true);
        if (launcher != null) {
            launcher.setVisible(false);
        }
    }

    private void ensureBoardFrame() {
        if (store.board() == null) {
            return;
        }
        if (boardFrame == null) {
            boardFrame = new BoardFrame(api, store, this::backToDashboard);
            boardFrame.refresh();
        }
        boardFrame.setVisible(true);
        if (dashboard != null) {
            dashboard.setVisible(false);
        }
    }

    private void checkBoardStillExists() {
        if (boardFrame == null || store.board() == null) {
            return;
        }
        String openId = store.board().id();
        boolean exists = store.boards().stream().anyMatch(board -> board.id().equals(openId));
        if (!exists) {
            backToDashboard();
        }
    }

    private void backToDashboard() {
        if (boardFrame != null) {
            boardFrame.dispose();
            boardFrame = null;
        }
        if (dashboard != null) {
            dashboard.setVisible(true);
            dashboard.refresh();
        }
    }

    public void logout() {
        handleDisconnect(null);
    }

    private void stopHostProcess() {
        Process process = hostProcess;
        hostProcess = null;
        if (process == null || !process.isAlive()) {
            return;
        }
        process.destroy();
        try {
            if (!process.waitFor(2, java.util.concurrent.TimeUnit.SECONDS)) {
                process.destroyForcibly();
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            process.destroyForcibly();
        }
    }

    private void handleDisconnect(String reason) {
        stopHostProcess();
        Connection current = connection;
        connection = null;
        if (current != null) {
            current.closeQuietly();
        }
        if (attachmentIo != null) {
            attachmentIo.shutdown();
            attachmentIo = null;
        }
        if (boardFrame != null) {
            boardFrame.dispose();
            boardFrame = null;
        }
        if (dashboard != null) {
            dashboard.dispose();
            dashboard = null;
        }
        store = null;
        api = null;
        if (launcher != null) {
            launcher.reset();
            launcher.setVisible(true);
            if (reason != null && !reason.isBlank()) {
                launcher.showError(reason);
            }
        }
    }

    private void showError(String message) {
        java.awt.Component parent = dashboard != null ? dashboard : launcher;
        JOptionPane.showMessageDialog(parent, message, "TaskNet", JOptionPane.WARNING_MESSAGE);
    }
}
