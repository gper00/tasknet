# ARCHITECTURE — TaskNet

Versi: 1.0 · Tanggal: 2026-11-29
Dokumen ini menjelaskan **bagaimana** TaskNet dibangun. Untuk **apa dan kenapa**, lihat `PRD.md`.

---

## 1. Gambaran sistem

TaskNet memakai topologi **client–server dengan satu server otoritatif**. Client tidak pernah menjadi sumber kebenaran; mereka mengirim command dan menampilkan state yang dikirim server.

```mermaid
flowchart LR
    subgraph LAN
        S["TaskNet Server<br/>ServerSocket :5050"]
        C1["Client A<br/>Swing"]
        C2["Client B<br/>Swing"]
        C3["Client C<br/>Swing"]
    end
    C1 -- "TCP + ObjectStream" --> S
    C2 -- "TCP + ObjectStream" --> S
    C3 -- "TCP + ObjectStream" --> S
    S --> D[("tasknet-data/<br/>boards.dat<br/>attachments/")]
    S -. "UDP broadcast :5051<br/>(opsional)" .-> C1
```

Prinsip yang dipegang:

1. **Server-authoritative.** Semua validasi dan mutasi state terjadi di server. Client hanya mengirim niat (command) dan merender hasil (snapshot).
2. **Satu penulis state.** Semua command dieksekusi oleh satu thread (`CommandExecutor`), sehingga tidak ada dua mutasi bersamaan.
3. **Broadcast lewat antrean.** Server tidak menulis ke socket client secara langsung; setiap client punya writer thread dan `BlockingQueue` sendiri.
4. **Immutable model.** `Board`, `TaskList`, `Card` adalah record. Mutasi = membuat instance baru.
5. **Batas paket yang tegas.** `common` tidak boleh tahu `server`/`client`; `server` dan `client` tidak boleh saling impor.

**Mode Host.** Launcher Swing menjalankan server sebagai **proses terpisah** (`ProcessBuilder` → `java -cp <classpath> id.tasknet.server.TaskNetServer <port>`), lalu UI host terhubung sebagai client biasa ke `127.0.0.1:<port>`. Tidak ada state yang dibagi lewat variabel statis. Saat aplikasi host ditutup, proses server dimatikan dengan rapi. `ServerWindow` hanya hidup di proses server.

## 2. Komponen server

| Komponen | Tanggung jawab | Thread |
|---|---|---|
| `TaskNetServer` | Lifecycle: buka `ServerSocket`, terima koneksi, shutdown rapi | main + accept |
| `ClientSession` | Satu koneksi client: reader thread, writer thread, queue keluar, identitas user | 2 thread per client |
| `CommandExecutor` | Mengambil command dari antrean, memanggil `BoardService`, menyusun hasil broadcast | 1 thread |
| `BoardService` | Aturan bisnis board/list/card, revision, snapshot | dipanggil executor |
| `PresenceService` | Daftar user online, siaran perubahan | dipanggil executor |
| `PersistenceService` | Serialisasi state, autosave, load, atomic write | scheduler + executor |
| `AttachmentService` | Terima/kirim chunk file, simpan ke disk | executor + I/O |
| `DiscoveryAnnouncer` | Broadcast UDP berisi nama server dan port | 1 thread (opsional) |
| `ServerWindow` | Log, jumlah client, status | EDT |

Alur command:

```mermaid
flowchart LR
    R["Reader thread<br/>(per client)"] --> Q1["commandQueue<br/>BlockingQueue"]
    Q1 --> E["CommandExecutor<br/>(single thread)"]
    E --> B["BoardService"]
    B --> S["Snapshot baru"]
    S --> Q2["outQueue client A"]
    S --> Q3["outQueue client B"]
    Q2 --> W1["Writer thread A"]
    Q3 --> W2["Writer thread B"]
```

## 3. Komponen client

| Komponen | Tanggung jawab | Thread |
|---|---|---|
| `TaskNetClient` | Lifecycle aplikasi, buka frame awal | EDT |
| `Connection` | Socket, handshake, reader & writer, antrean keluar | reader + writer |
| `ClientStore` | Cache board aktif, daftar user, revision terakhir | diakses via EDT |
| `ClientApi` | Antarmuka sempit untuk UI (`createCard`, `moveCard`, ...) | dipanggil EDT |
| `FakeClientApi` | Implementasi in-memory untuk pengembangan UI tanpa server | EDT |
| `ui/*` | Frame, panel, dialog, drag & drop | EDT |
| `AttachmentIo` | Baca/tulis file lampiran | I/O pool |

Batas penting: `Connection` tidak pernah menyentuh Swing. Setiap pesan masuk diproses dengan:

```java
SwingUtilities.invokeLater(() -> store.apply(message));
```

## 4. Struktur package

```
id.tasknet
├── common
│   ├── protocol
│   │   ├── Message.java          // envelope serializable
│   │   ├── MessageType.java
│   │   └── payload/              // record per command/event
│   ├── model
│   │   ├── Board.java  TaskList.java  Card.java
│   │   ├── Comment.java  Attachment.java  User.java
│   │   └── Priority.java
│   └── util
│       ├── Ids.java              // UUID helper
│       ├── Constants.java        // port, ukuran chunk, versi
│       └── Checks.java           // validasi argumen
├── server
│   ├── TaskNetServer.java
│   ├── ClientSession.java
│   ├── CommandExecutor.java
│   ├── BoardService.java
│   ├── PresenceService.java
│   ├── PersistenceService.java
│   ├── AttachmentService.java
│   ├── DiscoveryAnnouncer.java
│   └── ui/ServerWindow.java
└── client
    ├── TaskNetClient.java
    ├── Connection.java
    ├── ClientStore.java
    ├── ClientApi.java
    ├── FakeClientApi.java
    ├── AttachmentIo.java
    └── ui/
        ├── ConnectFrame.java
        ├── DashboardFrame.java
        ├── BoardFrame.java
        ├── CardDialog.java
        ├── ListPanel.java
        ├── CardPanel.java
        ├── PresenceBar.java
        └── theme/Theme.java
```

Aturan dependensi:

```
common  ←  server
common  ←  client
server  ✗→ client
client  ✗→ server
```

## 5. Model data

Semua tipe adalah `record` immutable dan `Serializable`.

```java
record User(String id, String name) {}

record Board(String id, String name,
             List<TaskList> lists,
             long revision,
             Instant createdAt, Instant updatedAt) {}

record TaskList(String id, String title,
                List<Card> cards) {}

record Card(String id, String title, String description,
            Priority priority, String assigneeId,
            List<Comment> comments,
            List<Attachment> attachments,
            Instant createdAt, Instant updatedAt) {}

record CardPatch(String title, String description,
                 Priority priority, String assigneeId) {}  // null = tidak diubah

record Comment(String id, String authorId, String text, Instant createdAt) {}

record Attachment(String id, String fileName, long size,
                  String uploadedBy, Instant uploadedAt) {}

enum Priority { LOW, MEDIUM, HIGH, URGENT }
```

Catatan:
- `revision` naik setiap mutasi board. Client memakai ini untuk membuang snapshot yang datang tidak berurutan.
- **Urutan list dan card** mengikuti urutan elemen di dalam `List`; tidak ada field `position`.
- **Identitas user.** `User.id` adalah UUID stabil yang disimpan di roster berdasarkan nama ternormalisasi. Nama yang sedang online tidak boleh dipakai dua kali. Join dengan nama yang pernah ada memakai ulang id yang sama. Tidak ada autentikasi: siapa pun di LAN bisa mengklaim nama (batasan yang dicatat di laporan).
- `assigneeId` merujuk `User.id` di roster, bukan hanya user online; penugasan tetap valid saat assignee offline.
- `CARD_UPDATE` memakai `CardPatch`; `null` berarti field tidak diubah.
- Lampiran hanya menyimpan metadata; isi file ada di disk server.

## 6. Protokol

### 6.1 Envelope

```java
final class Message implements Serializable {
    private static final long serialVersionUID = 1L;
    final String id;          // UUID pesan
    final MessageType type;
    final String boardId;     // null untuk pesan non-board
    final String senderId;    // null sebelum handshake
    final long timestamp;     // epoch millis
    final Object payload;     // DTO dari common.protocol.payload
}
```

Aturan:
- `payload` hanya boleh berisi record dari `common.protocol.payload` atau tipe primitif/String/byte[].
- Dilarang menaruh objek Swing, lambda, `Thread`, atau `InputStream` di payload.
- Setiap penambahan `MessageType` wajib memperbarui tabel ini dan kedua sisi `switch`.
- Serialisasi memakai `ObjectOutputStream`/`ObjectInputStream`, dibuat **sekali** per socket saat handshake, lalu di-`flush()` setiap pesan.

### 6.2 Tabel pesan

| MessageType | Payload | Arah | Efek |
|---|---|---|---|
| `JOIN_REQUEST` | `JoinRequest(name)` | C→S | Server validasi nama |
| `JOIN_ACCEPTED` | `JoinAccepted(self, boards, online)` | S→C | Client masuk dashboard |
| `JOIN_REJECTED` | `Reject(reason)` | S→C | Client menampilkan alasan |
| `PING` / `PONG` | `null` | C↔S | Deteksi koneksi mati |
| `BOARD_LIST_REQUEST` | `null` | C→S | Minta ringkasan board |
| `BOARD_LIST` | `BoardList(List<BoardSummary>)` | S→C | Isi dashboard |
| `BOARD_CREATE` | `CreateBoard(name)` | C→S | Board baru; broadcast `BOARD_LIST` |
| `BOARD_OPEN` | `OpenBoard(boardId)` | C→S | Client berlangganan board |
| `BOARD_CLOSE` | `null` | C→S | Client berhenti berlangganan (kembali ke dashboard) |
| `BOARD_SNAPSHOT` | `BoardSnapshot(board, online)` | S→C | State penuh terbaru |
| `BOARD_RENAME` | `RenameBoard(boardId, name)` | C→S | Broadcast snapshot |
| `BOARD_DELETE` | `DeleteBoard(boardId)` | C→S | Broadcast `BOARD_LIST` + close |
| `LIST_CREATE` | `CreateList(boardId, title)` | C→S | Broadcast snapshot |
| `LIST_RENAME` | `RenameList(boardId, listId, title)` | C→S | Broadcast snapshot |
| `LIST_DELETE` | `DeleteList(boardId, listId)` | C→S | Broadcast snapshot |
| `CARD_CREATE` | `CreateCard(boardId, listId, title)` | C→S | Broadcast snapshot |
| `CARD_UPDATE` | `UpdateCard(boardId, cardId, title, desc, priority, assigneeId)` | C→S | Broadcast snapshot |
| `CARD_DELETE` | `DeleteCard(boardId, cardId)` | C→S | Broadcast snapshot |
| `CARD_MOVE` | `MoveCard(boardId, cardId, fromListId, toListId, index)` | C→S | Broadcast snapshot |
| `COMMENT_ADD` | `AddComment(boardId, cardId, text)` | C→S | Broadcast snapshot |
| `PRESENCE_UPDATE` | `Presence(List<User>)` | S→C | Update indikator online |
| `ATTACHMENT_UPLOAD_BEGIN` | `UploadBegin(boardId, cardId, fileName, size)` | C→S | Server buat slot, balas `UploadReady(token)` |
| `ATTACHMENT_CHUNK` | `Chunk(token, byte[] data, boolean last)` | C↔S | Upload: server tulis ke disk. Download: server kirim chunk, `last=true` menutup |
| `ATTACHMENT_END` | `UploadEnd(token)` | C→S | Server simpan metadata, broadcast snapshot |
| `ATTACHMENT_DOWNLOAD_REQUEST` | `DownloadRequest(boardId, cardId, attachmentId)` | C→S | Server mulai mengirim `ATTACHMENT_CHUNK` |
| `ERROR` | `ErrorInfo(code, message, correlationId)` | S→C | Client menampilkan pesan dan membersihkan indikator pending |
| `SERVER_SHUTDOWN` | `null` | S→C | Client kembali ke layar connect |

### 6.2.1 Aturan eksekusi

- Command board dieksekusi berurutan oleh satu `CommandExecutor`. `ATTACHMENT_CHUNK` **tidak** lewat antrean ini; reader thread menyerahkannya ke pool I/O lampiran agar upload besar tidak menahan edit board.
- Setiap session menyimpan satu `openBoardId`. `BOARD_OPEN` mengisi, `BOARD_CLOSE`/disconnect mengosongkan. Snapshot hanya dikirim ke session dengan board yang cocok; `BOARD_LIST` dikirim ke semua session saat daftar board berubah.
- Setiap command gagal dibalas `ERROR` dengan `correlationId` = `Message.id` pengirim. Client membersihkan indikator pending saat menerima snapshot dengan `revision` lebih baru, `ERROR` yang cocok, atau timeout 5 detik.

### 6.3 Contoh alur: memindahkan card

```
Client A                        Server
   |  CARD_MOVE(card=42,            |
   |    from=todo, to=doing, i=0)   |
   |------------------------------->|
   |                     validasi id |
   |                     mutasi Board (revision++)
   |                     simpan dirty flag
   |<-------------------------------|
   |  BOARD_SNAPSHOT(revision=8)     |
   |                                |----> Client B: BOARD_SNAPSHOT
   |                                |----> Client C: BOARD_SNAPSHOT
```

Client yang mengirim pun **tidak** mengubah posisi kartu secara lokal sampai snapshot kembali. Ini yang membuat dua orang yang menggeser kartu bersamaan tetap konsisten: urutan command di server menentukan hasil akhir, dan semua client menerima hasil yang sama.

## 7. Model threading

### 7.1 Server

```mermaid
flowchart TB
    A["Accept thread"] -->|"socket masuk"| S1["ClientSession A"]
    A --> S2["ClientSession B"]
    S1 --> R1["Reader A"] --> CQ["commandQueue"]
    R1 --> R2["Reader B"] --> CQ
    CQ --> CE["CommandExecutor"]
    CE --> BQ1["outQueue A"] --> W1["Writer A"]
    CE --> BQ2["outQueue B"] --> W2["Writer B"]
    T["Autosave scheduler"] --> P["PersistenceService"]
    U["UDP announcer"] --> LAN["255.255.255.255:5051"]
```

| Thread | Nama | Blocking pada | Catatan |
|---|---|---|---|
| Accept | `srv-accept` | `accept()` | Satu per server |
| Reader | `srv-read-<user>` | `readObject()` | Satu per client |
| Writer | `srv-write-<user>` | `queue.take()` | Satu per client |
| Command | `srv-command` | `commandQueue.take()` | Satu per server |
| Attachment I/O | `srv-file-*` | disk I/O | Pool 2–4 thread |
| Autosave | `srv-save` | `sleep(30s)` | Satu per server |
| UDP | `srv-discovery` | `sleep(3s)` | Opsional |

Kenapa writer terpisah: `ObjectOutputStream.writeObject()` bisa memblokir jika buffer TCP penuh (client lambat). Kalau broadcast menulis langsung, satu client lambat akan membekukan `CommandExecutor` dan semua client lain. Dengan antrean per client, dampaknya terkurung di client itu saja.

Antrean keluar **bounded** (256 pesan). Saat penuh, session ditutup dan dicatat `WARN`. Membuang snapshot akan membuat client desync tanpa sadar; memblokir akan mengembalikan stall yang justru ingin dihindari.

### 7.2 Client

| Thread | Nama | Tugas |
|---|---|---|
| Reader | `cli-read` | `readObject()` → `invokeLater` |
| Writer | `cli-write` | Kirim dari `outQueue` |
| EDT | `AWT-EventQueue-0` | Semua Swing |
| Heartbeat | `cli-ping` | `PING` tiap 10 detik |
| I/O | `cli-io-*` | Baca/tulis lampiran |

Aturan keras (dicek saat review):
- Tidak ada `new Thread(...)` di kode UI.
- Tidak ada `readObject()`, `writeObject()`, `Files.*`, atau `Socket` di EDT.
- Tidak ada `synchronized` pada objek Swing.

## 8. Persistence

### 8.1 Format

```
tasknet-data/
├── boards.dat              # ObjectOutputStream(PersistedState)
├── boards.dat.tmp          # file sementara saat menulis
└── attachments/
    └── <cardId>/
        └── <attachmentId>__<namaAsli>
```

```java
record PersistedState(int formatVersion,
                      List<Board> boards,
                      List<User> knownUsers,
                      long savedAtEpochMillis) implements Serializable {}
```

- `formatVersion = 1`. Versi lain → server menolak start dengan pesan yang jelas (tidak ada migrasi otomatis).
- Penulisan: tulis ke `.tmp`, `flush`, `close`, lalu `Files.move(tmp, target, ATOMIC_MOVE, REPLACE_EXISTING)`.
- Autosave hanya jika `dirty == true`, tiap 30 detik.
- Saat shutdown: hentikan accept, tutup session, simpan sekali lagi.

### 8.2 Lampiran

- Upload: `ATTACHMENT_UPLOAD_BEGIN` → server membuat `UploadSlot` (token, path sementara, sisa byte) → client mengirim `ATTACHMENT_CHUNK` 8 KB → `ATTACHMENT_END` → server memindahkan file ke lokasi final dan menambahkan metadata ke card.
- Batas ukuran: 10 MB per file (dapat dikonfigurasi di `Constants`).
- Download: client meminta, server mengirim chunk dengan tipe `ATTACHMENT_CHUNK` yang sama, diakhiri `last=true`.
- Nama file disanitasi (buang `..`, `/`, `\`) dan disimpan dengan prefix id agar tidak bertabrakan.

## 9. Discovery (opsional)

- Server mengirim datagram UDP ke `255.255.255.255:5051` tiap 3 detik:
  `TASKNET|1|nama-server|5050`
- Client mendengarkan port 5051 selama 3 detik saat tombol **Scan** ditekan, lalu menampilkan server yang ditemukan.
- Jika jaringan memblokir broadcast, client tetap bisa join dengan IP manual. Fitur ini tidak boleh menjadi satu-satunya jalan masuk.

## 10. Error handling, disconnect, shutdown

| Situasi | Perilaku |
|---|---|
| Payload tidak valid / id tidak ditemukan | Server kirim `ERROR`, state tidak berubah |
| Nama sudah dipakai user online | `JOIN_REJECTED` dengan alasan jelas |
| Command gagal | `ERROR` membawa `correlationId`; client membersihkan indikator pending |
| Client mengirim pesan sebelum handshake | Server kirim `ERROR` lalu tutup session |
| `readObject` melempar `EOFException`/`IOException` | Anggap client disconnect: tutup socket, hapus dari presence, broadcast |
| Client lambat | Antrean keluar penuh → putuskan session tersebut, jangan blokir server |
| Server mati mendadak | Client mendeteksi lewat `PING` timeout, tampilkan dialog, kembali ke layar connect |
| Shutdown normal | Server kirim `SERVER_SHUTDOWN`, simpan state, tutup semua socket |
| File state korup | Server menolak start, menampilkan path file dan saran backup |

Prinsip: **satu client bermasalah tidak boleh menjatuhkan server**. Semua kode per-session dibungkus try/catch yang menutup session, bukan menghentikan proses.

## 11. Keamanan dan batasan

TaskNet tidak dirancang untuk jaringan publik.

- Tidak ada autentikasi; siapa pun di LAN bisa join.
- Tidak ada enkripsi; jangan gunakan untuk data sensitif.
- Serialisasi Java tidak aman untuk input dari pihak tak dikenal. Karena itu server hanya menerima koneksi dari LAN dan hanya mendeserialisasi kelas di paket `id.tasknet`.
- Ukuran pesan dan file dibatasi untuk mencegah kehabisan memori/disk.

Batasan ini harus disebutkan di laporan sebagai ruang pengembangan.

## 12. Testing

| Level | Yang diuji | Alat |
|---|---|---|
| Unit | `BoardService`: buat/pindah/hapus card, urutan list, revision | JUnit 5 |
| Unit | Round-trip serialisasi `Message` untuk semua tipe payload | JUnit 5 |
| Unit | Sanitasi nama file, validasi input | JUnit 5 |
| Integrasi | Server ephemeral + 2 client in-process: join, create board, create card, move, snapshot | JUnit 5 |
| Manual | Dua client satu mesin, lalu dua laptop di LAN, sesuai skrip demo | Checklist `PROGRESS.md` |

Server untuk test memakai port `0` (ephemeral) dan direktori data sementara agar tidak mengganggu data asli.

## 13. Keputusan dan trade-off

| Keputusan | Alternatif | Alasan |
|---|---|---|
| Object stream | Protokol teks manual | Lebih cepat jadi, lebih sedikit bug; protokol tetap eksplisit lewat `Message` |
| Full snapshot per event | Delta/operasi per field | Tahan bug, mudah dijelaskan; bandwidth tidak masalah pada skala 4–8 user |
| Single-thread command executor | Lock per board | Menghilangkan race tanpa deadlock; mudah dijelaskan |
| Writer queue per client | Tulis langsung dari executor | Client lambat tidak memblokir server |
| File serialization | SQLite/MySQL | Memperkuat materi stream, tanpa setup database di lab |
| Swing + FlatLaf | JavaFX | Tanpa setup modul, sesuai kebiasaan materi kuliah |
| Host = proses server terpisah | Server in-process | Menjaga batas peran dan memastikan data lewat socket |
| Nama = identitas (id stabil di roster) | Id per koneksi | Komentar/assignee lama tetap valid setelah restart |
| Patch field untuk update card | DTO penuh | Menghindari lost update dari client yang tertinggal |
| Satu `openBoardId` per session | Multi-board subscription | Broadcast tepat sasaran, state client sederhana |
| Chunk lampiran di luar command queue | Semua lewat satu executor | Upload tidak menahan edit board |
