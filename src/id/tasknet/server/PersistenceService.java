package id.tasknet.server;

import id.tasknet.common.model.Board;
import id.tasknet.common.model.User;
import id.tasknet.common.util.AppLog;
import id.tasknet.common.util.Constants;
import java.io.BufferedInputStream;
import java.io.BufferedOutputStream;
import java.io.IOException;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.nio.file.StandardOpenOption;
import java.util.List;

public final class PersistenceService {
    private final Path dir;
    private final Path file;
    private final Path tmp;
    private volatile boolean dirty;

    public PersistenceService(Path dataDir) {
        this.dir = dataDir;
        this.file = dataDir.resolve("boards.dat");
        this.tmp = dataDir.resolve("boards.dat.tmp");
    }

    public PersistedState load() {
        if (!Files.exists(file)) {
            return new PersistedState(Constants.FORMAT_VERSION, List.of(), List.of(), 0);
        }
        try (ObjectInputStream in = new ObjectInputStream(
                new BufferedInputStream(Files.newInputStream(file)))) {
            Object object = in.readObject();
            if (!(object instanceof PersistedState state)) {
                throw new IllegalStateException("Format file state tidak dikenal: " + file);
            }
            if (state.formatVersion() != Constants.FORMAT_VERSION) {
                throw new IllegalStateException("Versi state " + state.formatVersion()
                        + " tidak didukung (harus " + Constants.FORMAT_VERSION + "): " + file);
            }
            return state;
        } catch (IOException | ClassNotFoundException e) {
            throw new IllegalStateException("Gagal membaca " + file + ": " + e.getMessage(), e);
        }
    }

    public synchronized void save(List<Board> boards, List<User> users) {
        try {
            Files.createDirectories(dir);
            try (ObjectOutputStream out = new ObjectOutputStream(new BufferedOutputStream(
                    Files.newOutputStream(tmp, StandardOpenOption.CREATE, StandardOpenOption.TRUNCATE_EXISTING)))) {
                out.writeObject(new PersistedState(Constants.FORMAT_VERSION, boards, users,
                        System.currentTimeMillis()));
            }
            try {
                Files.move(tmp, file, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
            } catch (AtomicMoveNotSupportedException e) {
                Files.move(tmp, file, StandardCopyOption.REPLACE_EXISTING);
            }
            dirty = false;
            AppLog.info("State disimpan (" + boards.size() + " board, " + users.size() + " user)");
        } catch (IOException e) {
            AppLog.error("Gagal menyimpan state ke " + file, e);
        }
    }

    public void markDirty() {
        dirty = true;
    }

    public boolean isDirty() {
        return dirty;
    }
}
