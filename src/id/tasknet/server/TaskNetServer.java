package id.tasknet.server;

import id.tasknet.common.model.Attachment;
import id.tasknet.common.model.Board;
import id.tasknet.common.model.User;
import id.tasknet.common.protocol.Message;
import id.tasknet.common.protocol.MessageType;
import id.tasknet.common.protocol.payload.AddComment;
import id.tasknet.common.protocol.payload.BoardList;
import id.tasknet.common.protocol.payload.BoardSnapshot;
import id.tasknet.common.protocol.payload.CardPatch;
import id.tasknet.common.protocol.payload.Chunk;
import id.tasknet.common.protocol.payload.CreateBoard;
import id.tasknet.common.protocol.payload.CreateCard;
import id.tasknet.common.protocol.payload.CreateList;
import id.tasknet.common.protocol.payload.DeleteCard;
import id.tasknet.common.protocol.payload.DeleteList;
import id.tasknet.common.protocol.payload.DownloadRequest;
import id.tasknet.common.protocol.payload.ErrorInfo;
import id.tasknet.common.protocol.payload.JoinAccepted;
import id.tasknet.common.protocol.payload.JoinRequest;
import id.tasknet.common.protocol.payload.MoveCard;
import id.tasknet.common.protocol.payload.Presence;
import id.tasknet.common.protocol.payload.Reject;
import id.tasknet.common.protocol.payload.RenameBoard;
import id.tasknet.common.protocol.payload.RenameList;
import id.tasknet.common.protocol.payload.UploadBegin;
import id.tasknet.common.protocol.payload.UploadEnd;
import id.tasknet.common.util.AppLog;
import id.tasknet.common.util.Checks;
import id.tasknet.common.util.Constants;
import id.tasknet.server.ui.ServerWindow;
import java.io.IOException;
import java.net.InetSocketAddress;
import java.net.ServerSocket;
import java.net.Socket;
import java.net.SocketException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.ThreadFactory;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;

public final class TaskNetServer {
    private final int requestedPort;
    private final Path dataDir;
    private final BoardService boards = new BoardService();
    private final UserRegistry users = new UserRegistry();
    private final PresenceService presence = new PresenceService();
    private final PersistenceService persistence;
    private final AttachmentService attachments;
    private final List<ClientSession> sessions = new CopyOnWriteArrayList<>();
    private final ExecutorService commandExecutor = Executors.newSingleThreadExecutor(
            daemon("srv-command"));
    private final ExecutorService fileExecutor = Executors.newFixedThreadPool(2, daemon("srv-file"));
    private final ScheduledExecutorService scheduler = Executors.newScheduledThreadPool(2,
            daemon("srv-sched"));
    private final AtomicBoolean stopped = new AtomicBoolean();
    private volatile boolean running;
    private ServerSocket serverSocket;
    private DiscoveryAnnouncer discovery;

    public TaskNetServer(int port, Path dataDir) throws IOException {
        this.requestedPort = port;
        this.dataDir = dataDir;
        this.persistence = new PersistenceService(dataDir);
        this.attachments = new AttachmentService(dataDir);
        PersistedState state = persistence.load();
        boards.restore(state.boards());
        users.restore(state.knownUsers());
        AppLog.info("State dimuat: " + state.boards().size() + " board, "
                + state.knownUsers().size() + " user");
    }

    public void start() throws IOException {
        serverSocket = new ServerSocket();
        serverSocket.setReuseAddress(true);
        serverSocket.bind(new InetSocketAddress(requestedPort));
        running = true;
        Thread accept = new Thread(this::acceptLoop, "srv-accept");
        accept.setDaemon(true);
        accept.start();
        scheduler.scheduleAtFixedRate(this::autosave, Constants.AUTOSAVE_SECONDS,
                Constants.AUTOSAVE_SECONDS, TimeUnit.SECONDS);
        discovery = new DiscoveryAnnouncer(port());
        discovery.start();
        AppLog.info("TaskNet server listening di port " + port()
                + " (data: " + dataDir.toAbsolutePath() + ")");
    }

    private void acceptLoop() {
        while (running) {
            try {
                Socket socket = serverSocket.accept();
                socket.setTcpNoDelay(true);
                ClientSession session = new ClientSession(this, socket);
                try {
                    session.start();
                } catch (java.io.EOFException | SocketException e) {
                    // koneksi probe (cek port) menutup socket sebelum handshake
                    session.close();
                    continue;
                }
                sessions.add(session);
                AppLog.info("Client terhubung: " + socket.getRemoteSocketAddress());
            } catch (SocketException e) {
                if (running) {
                    AppLog.warn("Accept berhenti: " + e.getMessage());
                }
                break;
            } catch (IOException e) {
                if (running) {
                    AppLog.error("Gagal menerima client", e);
                }
            }
        }
    }

    void handle(ClientSession session, Message message) {
        try {
            if (message.type() == MessageType.PING) {
                session.enqueue(Message.of(MessageType.PONG, null, null, null));
                return;
            }
            if (message.type() == MessageType.JOIN_REQUEST) {
                handleJoin(session, message);
                return;
            }
            if (session.getUser() == null) {
                error(session, message, "NOT_JOINED", "Silakan join terlebih dahulu");
                return;
            }

            switch (message.type()) {
                case BOARD_LIST_REQUEST -> sendBoardList(session);
                case BOARD_CREATE -> {
                    CreateBoard payload = payload(message, CreateBoard.class);
                    Board board = boards.createBoard(payload.name());
                    persistence.markDirty();
                    broadcastBoardList();
                    AppLog.info("Board dibuat: " + board.name());
                }
                case BOARD_OPEN -> {
                    requireBoard(message);
                    session.setOpenBoardId(message.boardId());
                    sendSnapshot(session, message.boardId());
                }
                case BOARD_CLOSE -> session.setOpenBoardId(null);
                case BOARD_RENAME -> {
                    requireBoard(message);
                    RenameBoard payload = payload(message, RenameBoard.class);
                    boards.renameBoard(message.boardId(), payload.name());
                    persistence.markDirty();
                    broadcastBoardList();
                    broadcastSnapshot(message.boardId());
                }
                case BOARD_DELETE -> {
                    requireBoard(message);
                    boards.deleteBoard(message.boardId());
                    persistence.markDirty();
                    for (ClientSession other : sessions) {
                        if (message.boardId().equals(other.getOpenBoardId())) {
                            other.setOpenBoardId(null);
                            sendBoardList(other);
                        }
                    }
                    broadcastBoardList();
                    AppLog.info("Board dihapus: " + message.boardId());
                }
                case LIST_CREATE -> {
                    requireBoard(message);
                    CreateList payload = payload(message, CreateList.class);
                    boards.createList(message.boardId(), payload.title());
                    afterBoardChange(message.boardId());
                }
                case LIST_RENAME -> {
                    requireBoard(message);
                    RenameList payload = payload(message, RenameList.class);
                    boards.renameList(message.boardId(), payload.listId(), payload.title());
                    afterBoardChange(message.boardId());
                }
                case LIST_DELETE -> {
                    requireBoard(message);
                    DeleteList payload = payload(message, DeleteList.class);
                    boards.deleteList(message.boardId(), payload.listId());
                    afterBoardChange(message.boardId());
                }
                case CARD_CREATE -> {
                    requireBoard(message);
                    CreateCard payload = payload(message, CreateCard.class);
                    boards.createCard(message.boardId(), payload.listId(), payload.title());
                    afterBoardChange(message.boardId());
                }
                case CARD_UPDATE -> {
                    requireBoard(message);
                    CardPatch payload = payload(message, CardPatch.class);
                    if (payload.assigneeId() != null && !payload.assigneeId().isBlank()
                            && !users.exists(payload.assigneeId())) {
                        throw new ValidationException("Assignee tidak dikenal");
                    }
                    boards.updateCard(message.boardId(), payload);
                    afterBoardChange(message.boardId());
                }
                case CARD_DELETE -> {
                    requireBoard(message);
                    DeleteCard payload = payload(message, DeleteCard.class);
                    boards.deleteCard(message.boardId(), payload.cardId());
                    afterBoardChange(message.boardId());
                }
                case CARD_MOVE -> {
                    requireBoard(message);
                    MoveCard payload = payload(message, MoveCard.class);
                    boards.moveCard(message.boardId(), payload.cardId(), payload.toListId(), payload.index());
                    afterBoardChange(message.boardId());
                }
                case COMMENT_ADD -> {
                    requireBoard(message);
                    AddComment payload = payload(message, AddComment.class);
                    boards.addComment(message.boardId(), payload.cardId(),
                            session.getUser().id(), payload.text());
                    afterBoardChange(message.boardId());
                }
                case ATTACHMENT_UPLOAD_BEGIN -> {
                    requireBoard(message);
                    UploadBegin payload = payload(message, UploadBegin.class);
                    boards.get(message.boardId());
                    attachments.begin(payload.token(), message.boardId(), payload.cardId(),
                            payload.fileName(), payload.size(), session.getUser().id());
                }
                case ATTACHMENT_END -> {
                    UploadEnd payload = payload(message, UploadEnd.class);
                    AttachmentService.Finished finished = attachments.finish(payload.token());
                    boards.addAttachment(finished.boardId(), finished.cardId(), finished.attachment());
                    persistence.markDirty();
                    broadcastSnapshot(finished.boardId());
                }
                case ATTACHMENT_DOWNLOAD_REQUEST -> {
                    requireBoard(message);
                    DownloadRequest payload = payload(message, DownloadRequest.class);
                    Optional<Attachment> found = boards.findAttachment(message.boardId(),
                            payload.cardId(), payload.attachmentId());
                    if (found.isEmpty()) {
                        throw new ValidationException("Lampiran tidak ditemukan");
                    }
                    Attachment attachment = found.get();
                    fileExecutor.submit(() -> {
                        try {
                            attachments.download(session, payload.token(), payload.cardId(),
                                    payload.attachmentId(), attachment.fileName());
                        } catch (Exception e) {
                            AppLog.warn("Download gagal: " + e.getMessage());
                            error(session, message, "DOWNLOAD", e.getMessage());
                        }
                    });
                }
                default -> error(session, message, "UNKNOWN_TYPE",
                        "Tipe pesan tidak dikenal: " + message.type());
            }
        } catch (ValidationException | IllegalArgumentException e) {
            error(session, message, "VALIDATION", e.getMessage());
        } catch (IOException e) {
            error(session, message, "IO", e.getMessage());
        } catch (Exception e) {
            AppLog.error("Command gagal: " + message.type(), e);
            error(session, message, "SERVER", "Terjadi kesalahan di server");
        }
    }

    private void handleJoin(ClientSession session, Message message) {
        if (session.getUser() != null) {
            error(session, message, "ALREADY_JOINED", "Session ini sudah join");
            return;
        }
        JoinRequest request = payload(message, JoinRequest.class);
        String name = Checks.requireText(request.name(), "Nama");
        if (presence.isNameOnline(name)) {
            session.enqueue(Message.of(MessageType.JOIN_REJECTED, null, null,
                    new Reject("Nama \"" + name + "\" sedang dipakai")));
            return;
        }
        User user = users.resolve(name);
        session.setUser(user);
        presence.add(session);
        session.enqueue(Message.of(MessageType.JOIN_ACCEPTED, null, null,
                new JoinAccepted(user, boards.summaries(), presence.online())));
        broadcastPresence();
        persistence.markDirty();
        AppLog.info("Join: " + user.name() + " dari " + session.getRemote());
    }

    void handleChunk(ClientSession session, Message message) {
        try {
            Chunk chunk = payload(message, Chunk.class);
            attachments.writeChunk(chunk.token(), chunk.data(), chunk.last());
        } catch (Exception e) {
            AppLog.warn("Chunk upload gagal: " + e.getMessage());
            error(session, message, "UPLOAD", e.getMessage());
        }
    }

    void onSessionClosed(ClientSession session) {
        boolean removed = sessions.remove(session);
        presence.remove(session);
        if (removed) {
            String who = session.getUser() == null ? session.getRemote() : session.getUser().name();
            AppLog.info("Client keluar: " + who);
            broadcastPresence();
        }
    }

    private void afterBoardChange(String boardId) {
        persistence.markDirty();
        broadcastSnapshot(boardId);
    }

    private void sendSnapshot(ClientSession session, String boardId) {
        Board board = boards.get(boardId);
        session.enqueue(Message.of(MessageType.BOARD_SNAPSHOT, boardId, null,
                new BoardSnapshot(board, presence.online())));
    }

    private void broadcastSnapshot(String boardId) {
        Board board;
        try {
            board = boards.get(boardId);
        } catch (ValidationException e) {
            return;
        }
        Message message = Message.of(MessageType.BOARD_SNAPSHOT, boardId, null,
                new BoardSnapshot(board, presence.online()));
        for (ClientSession session : sessions) {
            if (boardId.equals(session.getOpenBoardId())) {
                session.enqueue(message);
            }
        }
    }

    private void sendBoardList(ClientSession session) {
        session.enqueue(Message.of(MessageType.BOARD_LIST, null, null,
                new BoardList(boards.summaries())));
    }

    private void broadcastBoardList() {
        Message message = Message.of(MessageType.BOARD_LIST, null, null,
                new BoardList(boards.summaries()));
        for (ClientSession session : sessions) {
            if (session.getUser() != null) {
                session.enqueue(message);
            }
        }
    }

    private void broadcastPresence() {
        Message message = Message.of(MessageType.PRESENCE_UPDATE, null, null,
                new Presence(presence.online()));
        for (ClientSession session : sessions) {
            if (session.getUser() != null) {
                session.enqueue(message);
            }
        }
    }

    private void autosave() {
        if (!persistence.isDirty()) {
            return;
        }
        persistence.save(boards.snapshot(), users.snapshot());
    }

    public void shutdown() {
        if (!stopped.compareAndSet(false, true)) {
            return;
        }
        running = false;
        AppLog.info("Server berhenti...");
        Message bye = Message.of(MessageType.SERVER_SHUTDOWN, null, null, null);
        for (ClientSession session : sessions) {
            session.enqueue(bye);
        }
        try {
            Thread.sleep(150);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
        persistence.save(boards.snapshot(), users.snapshot());
        for (ClientSession session : new ArrayList<>(sessions)) {
            session.close();
        }
        if (serverSocket != null) {
            try {
                serverSocket.close();
            } catch (IOException ignored) {
                // abaikan
            }
        }
        if (discovery != null) {
            discovery.stop();
        }
        scheduler.shutdownNow();
        commandExecutor.shutdown();
        fileExecutor.shutdown();
    }

    public int port() {
        return serverSocket == null ? requestedPort : serverSocket.getLocalPort();
    }

    public int clientCount() {
        return sessions.size();
    }

    public int boardCount() {
        return boards.snapshot().size();
    }

    public int onlineCount() {
        return presence.count();
    }

    ExecutorService commandExecutor() {
        return commandExecutor;
    }

    ExecutorService fileExecutor() {
        return fileExecutor;
    }

    private static void requireBoard(Message message) {
        if (message.boardId() == null || message.boardId().isBlank()) {
            throw new ValidationException("boardId wajib diisi");
        }
    }

    private static <T> T payload(Message message, Class<T> type) {
        Object payload = message.payload();
        if (!type.isInstance(payload)) {
            throw new ValidationException("Payload tidak valid untuk " + message.type());
        }
        return type.cast(payload);
    }

    private static void error(ClientSession session, Message message, String code, String text) {
        session.enqueue(Message.of(MessageType.ERROR, message.boardId(), null,
                new ErrorInfo(code, text, message.id())));
    }

    private static ThreadFactory daemon(String name) {
        return runnable -> {
            Thread thread = new Thread(runnable, name);
            thread.setDaemon(true);
            return thread;
        };
    }

    public static void main(String[] args) {
        int port = Constants.DEFAULT_PORT;
        boolean headless = false;
        for (String arg : args) {
            if ("--headless".equals(arg)) {
                headless = true;
            } else if (arg.matches("\\d+")) {
                port = Integer.parseInt(arg);
            }
        }
        try {
            TaskNetServer server = new TaskNetServer(port, Path.of(Constants.DATA_DIR));
            server.start();
            Runtime.getRuntime().addShutdownHook(new Thread(server::shutdown, "srv-shutdown"));
            if (!headless) {
                ServerWindow.open(server);
            }
            new CountDownLatch(1).await();
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        } catch (Exception e) {
            AppLog.error("Server gagal start", e);
            System.exit(1);
        }
    }
}
