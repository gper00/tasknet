# TaskNet

Papan **kanban kolaboratif** desktop untuk jaringan lokal (LAN). Satu server menjadi
sumber kebenaran, banyak client terhubung lewat TCP, dan semua perubahan tersinkron
real-time.

Dibuat untuk tugas akhir mata kuliah **Pemrograman Internet** dengan fokus pada tiga
konsep: **Socket**, **Multithreading**, dan **Stream**.

---

## Kebutuhan

- **JDK 17** atau lebih baru (`java -version` untuk cek).
- Tidak perlu Maven, Gradle, database, atau library eksternal.
  Semua build memakai `javac` + `jar` bawaan JDK.
- Dua mesin (atau dua terminal) untuk demo kolaborasi.

---

## Build

Linux / macOS:

```bash
./build.sh
```

Windows:

```bat
build.bat
```

Hasilnya satu file: `build/tasknet.jar`.

---

## Menjalankan

### Cara cepat (host + client sekaligus)

```bash
./run-client.sh        # Linux/macOS
run-client.bat         # Windows
```

Isi **Nama**, pilih **Host server**, lalu klik **Mulai**.
Client akan menyalakan server di latar belakang (port `5050`) dan langsung terhubung.

### Server terpisah

```bash
./run-server.sh 5050          # server + jendela log
java -jar build/tasknet.jar server 5050 --headless   # tanpa GUI
```

Lalu di mesin lain:

```bash
./run-client.sh
```

Pilih **Join server**, isi IP server (atau klik **Scan** untuk mencari otomatis lewat
UDP broadcast), lalu **Mulai**.

Port default: **5050/TCP** (data) dan **5051/UDP** (discovery).

---

## Fitur

- **Board & list & card** — buat, ubah nama, hapus, pindah card dengan drag & drop.
- **Detail card** — judul, deskripsi, prioritas (Rendah/Sedang/Tinggi/Urgent),
  assignee, komentar, dan lampiran.
- **Lampiran file** — unggah/unduh sampai 10 MB, dikirim bertahap (chunk 32 KB).
- **Presence** — daftar user online dan jumlah client, diperbarui otomatis.
- **Identitas stabil** — nama adalah identitas; reconnect memakai id yang sama.
  Nama yang sedang online tidak bisa dipakai dua kali.
- **Persistence** — state disimpan otomatis ke `tasknet-data/boards.dat`
  (atomic write: tulis `.tmp`, lalu rename).
- **Discovery** — server mengumumkan diri lewat UDP, client bisa scan.
- **Server-authoritative** — client hanya mengirim perintah; server memvalidasi,
  menyimpan, lalu menyiarkan snapshot terbaru.

---

## Struktur proyek

```
src/id/tasknet/
├── App.java                     # entry point: server / client
├── common/
│   ├── model/                   # Board, TaskList, Card, Comment, Attachment, User, Priority
│   ├── protocol/                # Message, MessageType
│   │   └── payload/             # payload per tipe pesan (record, Serializable)
│   └── util/                    # Constants, Checks, Ids, AppLog
├── server/
│   ├── TaskNetServer.java       # accept loop, routing perintah, broadcast
│   ├── ClientSession.java       # reader/writer thread per client + out queue
│   ├── BoardService.java        # satu-satunya pemilik state board
│   ├── UserRegistry.java        # roster user (id stabil)
│   ├── PresenceService.java     # user online
│   ├── PersistenceService.java  # simpan/muat boards.dat
│   ├── AttachmentService.java   # upload chunk & download
│   ├── DiscoveryAnnouncer.java  # UDP broadcast
│   └── ui/ServerWindow.java     # log + tombol stop
└── client/
    ├── Connection.java          # socket client, reader/writer, heartbeat
    ├── TaskNetClient.java       # orkestrasi layar & koneksi
    ├── ClientStore.java         # cache state (dipakai EDT)
    ├── SocketClientApi.java     # kirim perintah
    ├── AttachmentIo.java        # streaming file di background
    ├── DiscoveryClient.java     # scan UDP
    ├── ServerProcess.java       # host mode: spawn server
    └── ui/                      # Launcher, Dashboard, Board, CardDialog, dll.
```

### Protokol singkat

Semua pesan adalah `Message(id, type, boardId, senderId, timestamp, payload)` yang
dikirim lewat `ObjectOutputStream` / `ObjectInputStream`. Tipe pesan mencakup
`JOIN_*`, `BOARD_*`, `LIST_*`, `CARD_*`, `COMMENT_ADD`, `PRESENCE_UPDATE`,
`ATTACHMENT_*`, `ERROR`, `SERVER_SHUTDOWN`, `PING`/`PONG`.

### Threading

| Thread | Tugas |
| --- | --- |
| `srv-accept` | menerima koneksi baru |
| `srv-read-*` | membaca pesan per client |
| `srv-write-*` | menulis pesan per client (satu penulis per socket) |
| `srv-command` | mengeksekusi perintah secara berurutan |
| `srv-file-*` | upload/download chunk |
| `srv-sched` | autosave tiap 30 detik |
| `cli-read` / `cli-write` | I/O socket client |
| `cli-ping` | heartbeat 10 detik |
| `cli-io` | streaming lampiran |
| EDT | semua komponen Swing |

Aturan keras: tidak ada akses Swing di luar EDT, tidak ada I/O jaringan/file di EDT,
dan setiap socket hanya punya satu thread penulis.

---

## Demo (2 mesin, 1 jaringan)

1. Mesin A: jalankan `./run-client.sh`, isi nama **Budi**, pilih **Host server**, **Mulai**.
2. Mesin B: jalankan `./run-client.sh`, isi nama **Siti**, pilih **Join server**,
   klik **Scan** (atau isi IP mesin A), **Mulai**.
3. Budi membuat board **Sprint 1**, menambah list **Todo / Progress / Done** dan beberapa card.
4. Siti membuka board yang sama — perubahan muncul langsung di layarnya.
5. Budi menggeser card antar list; Siti melihat card berpindah.
6. Siti membuka detail card, menulis komentar dan mengunggah file; Budi melihat keduanya.
7. Tutup salah satu client — daftar online berkurang otomatis.
8. Tutup client host — server ikut berhenti dan state tersimpan.

> Jika memakai dua mesin, pastikan firewall mengizinkan TCP `5050` dan UDP `5051`.

---

## Test

```bash
./test.sh        # Linux/macOS
test.bat         # Windows
```

Mencakup:

- `BoardService` — CRUD board/list/card, patch, move, komentar, validasi.
- `UserRegistry` — identitas stabil per nama.
- `PersistenceService` — simpan/muat round-trip.
- `AttachmentService` — upload chunk sampai file tersimpan.
- Integrasi — server sungguhan + dua client: join, tolak nama duplikat, buat board,
  buka board, buat list/card, patch, komentar, move, rename, presence, dan
  persistensi saat shutdown.

Output akhir: `SEMUA TEST LULUS: 5`.

---

## Data & reset

Semua data tersimpan di `tasknet-data/` (diabaikan git):

- `boards.dat` — board, list, card, komentar, metadata lampiran, roster user.
- `attachments/<cardId>/` — file lampiran.
- `server.log` — output server yang dijalankan host mode.

Untuk memulai dari nol, hentikan server lalu hapus folder `tasknet-data/`.

---

## Troubleshooting

| Masalah | Solusi |
| --- | --- |
| `Address already in use` | Port 5050 dipakai proses lain/server lama. Hentikan server lama atau pakai port lain. |
| Client host tidak bisa connect | Pastikan server selesai start (client menunggu sampai 15 detik). Cek `tasknet-data/server.log`. |
| Scan tidak menemukan server | Jaringan memblokir broadcast UDP. Isi IP server manual. |
| Nama ditolak | Nama itu sedang dipakai client lain yang masih online. |
| Lampiran gagal | Maksimal 10 MB per file. |

---

## Catatan build

Proyek ini sengaja memakai **Java murni** (`javac` + `jar`) agar bisa dikerjakan dan
didemokan tanpa instalasi alat tambahan. Dokumen desain ada di `docs/`.
