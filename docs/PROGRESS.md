# PROGRESS — TaskNet

Versi: 1.0 · Tanggal: 2026-11-29
Dokumen ini adalah **satu-satunya sumber kebenaran status pekerjaan**. Kalau tidak tercatat di sini, dianggap belum dikerjakan.

## Cara pakai

1. Setiap akhir sesi kerja, pemilik task mengubah statusnya sendiri.
2. Jangan mengubah status task milik orang lain tanpa memberi tahu.
3. Task baru ditambahkan ke tabel fase yang sesuai, bukan di akhir dokumen.
4. Setiap checkpoint dihadiri semua orang (maks. 15 menit): tiap lane mendemokan bagiannya, bukan sekadar bilang "sudah".
5. Kalau sebuah task melewati estimasinya lebih dari setengah hari, tandai ⛔ dan tulis hambatannya di log.

Legenda: ⬜ belum · 🟨 dikerjakan · ✅ selesai · ⛔ terhambat · ➖ dibatalkan (cut)

## 1. Peran

| Kode | Lane | Cakupan utama |
|---|---|---|
| **P1** | Network & Protocol | `common/protocol`, `ClientSession`, `CommandExecutor`, handshake, broadcast, heartbeat, lampiran (protokol) |
| **P2** | Server Domain | `BoardService`, `PresenceService`, `PersistenceService`, `ServerWindow`, config/CLI, integration test |
| **P3** | Client Core | `Connection`, `ClientStore`, `ClientApi`, `ConnectFrame`, `DashboardFrame`, presence UI, theme |
| **P4** | Board UI | `BoardFrame`, `ListPanel`, `CardPanel`, drag & drop, `CardDialog`, komentar & lampiran UI |

Setiap lane juga memiliki satu bagian laporan (lihat bagian 6).

## 2. Timeline

Asumsi: mulai hari ini, presentasi sekitar 6 hari kerja kemudian. Kalau tanggal presentasi bergeser, geser fase — jangan memotong fase 0–3.

| Hari | Fokus | Checkpoint |
|---|---|---|
| H0 | Fondasi: repo, build, skeleton `common`, `ClientApi` + fake, tema | **C0** build jalan, app kosong terbuka |
| H1 | Koneksi: accept, handshake, reader/writer, presence, log | **C1** 2 client join, saling lihat |
| H2 | CRUD + sinkronisasi board/list/card | **C2** card dibuat di A muncul di B |
| H3 | Interaksi: drag & drop, edit, komentar | **C3** move & komentar tersinkron |
| H4 | Persistence, lampiran, hardening | **C4** restart server, data utuh |
| H5 | Stabilisasi, integration test, uji 2 laptop, laporan | **C5** demo penuh |
| H6 | Buffer, latihan presentasi per orang, freeze | **C6** siap presentasi |

## 3. Task

### Fase 0 — Fondasi (H0)

| ID | Task | Owner | Dep | Status |
|---|---|---|---|---|
| T0.1 | `pom.xml` (Java 17, shade, JUnit, FlatLaf), `.gitignore`, `.gitattributes`, README | P2 | — | ⬜ |
| T0.2 | Skeleton `common`: `Message`, `MessageType`, model records, `Constants`, `Ids` | P1 | — | ⬜ |
| T0.3 | `ClientApi` (interface) + `FakeClientApi` (data in-memory) | P3 | T0.2 | ⬜ |
| T0.4 | `Theme` FlatLaf + `ConnectFrame` dummy + launcher `main` | P3 | T0.1 | ⬜ |
| T0.5 | `BoardFrame` statis (3 kolom, 5 card dummy) memakai `FakeClientApi` | P4 | T0.3 | ⬜ |
| T0.6 | Sepakati dokumen: PRD, ARCHITECTURE, CONVENTION, PROGRESS | semua | — | ⬜ |
| T0.7 | Aktifkan branch protection `main`, buat branch per lane | P2 | T0.1 | ⬜ |

**C0 (akhir H0):** `mvn clean package` lulus; `java -jar` membuka launcher; `BoardFrame` statis bisa dibuka dengan data palsu; semua branch lane sudah ada.

### Fase 1 — Koneksi & handshake (H1)

| ID | Task | Owner | Dep | Status |
|---|---|---|---|---|
| T1.1 | `TaskNetServer`: `ServerSocket`, accept loop, lifecycle, port dari argumen | P1 | T0.2 | ⬜ |
| T1.2 | `ClientSession`: reader thread + writer thread + `outQueue` + close rapi | P1 | T1.1 | ⬜ |
| T1.3 | Handshake: `JOIN_REQUEST` → validasi → `JOIN_ACCEPTED`/`JOIN_REJECTED` | P1 | T1.2 | ⬜ |
| T1.4 | `PresenceService` + broadcast `PRESENCE_UPDATE` saat join/keluar | P1 | T1.3 | ⬜ |
| T1.5 | `PING`/`PONG` + deteksi timeout di client | P1 | T1.3 | ⬜ |
| T1.6 | `BoardService` skeleton (map board, revision, snapshot) | P2 | T0.2 | ⬜ |
| T1.7 | `PersistenceService`: load/save kosong + atomic write | P2 | T1.6 | ⬜ |
| T1.8 | `ServerWindow`: log, jumlah client, tombol stop | P2 | T1.2 | ⬜ |
| T1.9 | `Connection` client: socket, reader/writer thread, antrean kirim | P3 | T0.2 | ⬜ |
| T1.10 | `ConnectFrame` fungsional (nama, Host/Join, IP, port) + validasi input | P3 | T0.4, T1.9 | ⬜ |
| T1.11 | `ClientStore` + routing pesan masuk ke `invokeLater` | P3 | T1.9 | ⬜ |
| T1.12 | `DashboardFrame` kosong + `PresenceBar` | P3 | T1.11 | ⬜ |
| T1.13 | Ganti `FakeClientApi` → `ClientApi` asli di `BoardFrame` (tanpa fungsionalitas baru) | P4 | T1.9, T0.5 | ⬜ |
| T1.14 | Launcher mode Host: spawn proses server (`ProcessBuilder`) + connect ke `127.0.0.1` | P3 | T1.10, T1.1 | ⬜ |
| T1.15 | Roster user: identitas stabil per nama, tolak nama online ganda | P2 | T1.3 | ⬜ |

**C1:** dua client di satu mesin join; keduanya melihat satu sama lain di presence; server log menampilkan connect/disconnect; menutup satu client tidak mengganggu yang lain.

### Fase 2 — CRUD & sinkronisasi (H2)

| ID | Task | Owner | Dep | Status |
|---|---|---|---|---|
| T2.1 | `CommandExecutor` single-thread: ambil command, dispatch, susun broadcast | P1 | T1.2 | ⬜ |
| T2.2 | Broadcast `BOARD_SNAPSHOT` ke client yang membuka board | P1 | T2.1 | ⬜ |
| T2.3 | `BOARD_LIST_REQUEST`/`BOARD_LIST` + `BOARD_CREATE` | P1 | T2.1 | ⬜ |
| T2.4 | `BoardService`: create/rename/delete board, create/rename/delete list | P2 | T1.6 | ⬜ |
| T2.5 | `BoardService`: create/update/delete card, validasi assignee | P2 | T2.4 | ⬜ |
| T2.6 | Aturan urutan & index list/card + revision | P2 | T2.4 | ⬜ |
| T2.7 | `ClientStore`: apply snapshot, buang revision usang | P3 | T1.11 | ⬜ |
| T2.8 | Dashboard: tampilkan board dari server, buat board, buka board | P3 | T2.3, T2.7 | ⬜ |
| T2.9 | `BoardFrame` render snapshot (kolom + card) | P4 | T2.7 | ⬜ |
| T2.10 | Form tambah list & card, dialog edit card | P4 | T2.9 | ⬜ |
| T2.11 | `BOARD_CLOSE` + langganan satu `openBoardId` per session | P1 | T2.2 | ⬜ |

**C2:** A membuat board dan card; B melihat card yang sama tanpa refresh; edit judul di B terlihat di A; server log menampilkan command dan broadcast.

### Fase 3 — Interaksi (H3)

| ID | Task | Owner | Dep | Status |
|---|---|---|---|---|
| T3.1 | `CARD_MOVE` end-to-end + penanganan index tidak valid | P1 | T2.2 | ⬜ |
| T3.2 | `COMMENT_ADD` + `ACTIVITY_ADD` (opsional) | P1 | T2.2 | ⬜ |
| T3.3 | `ERROR` terstruktur + cabang default untuk tipe tak dikenal | P1 | T2.1 | ⬜ |
| T3.4 | `BoardService`: move card (antar/dalam list), delete cascade, komentar | P2 | T2.6 | ⬜ |
| T3.5 | Presence UI lengkap (inisial, jumlah online) + dialog error | P3 | T2.7 | ⬜ |
| T3.6 | Reconnect manual (tombol kembali ke Connect) | P3 | T3.5 | ⬜ |
| T3.7 | Drag & drop card (`TransferHandler` + `DataFlavor` lokal) | P4 | T2.9 | ⬜ |
| T3.8 | UI komentar di `CardDialog` | P4 | T3.7 | ⬜ |
| T3.9 | Umpan balik saat command ditolak (card kembali ke posisi server) | P4 | T3.7 | ⬜ |
| T3.10 | Indikator pending + pembersihan via snapshot/`correlationId`/timeout 5 dtk | P4 | T3.3, T3.7 | ⬜ |

**C3:** A menggeser card; B dan C melihat posisi baru; dua orang menggeser card yang sama bersamaan menghasilkan posisi identik di semua client; komentar muncul dengan nama penulis.

### Fase 4 — Persistence & lampiran (H4)

| ID | Task | Owner | Dep | Status |
|---|---|---|---|---|
| T4.1 | Autosave 30 detik + simpan saat shutdown + load saat start | P2 | T1.7, T2.6 | ⬜ |
| T4.2 | Format `PersistedState` + penolakan versi tak dikenal | P2 | T4.1 | ⬜ |
| T4.3 | `AttachmentService` server: slot upload, chunk 8 KB, sanitasi nama | P2 | T2.5 | ⬜ |
| T4.4 | Protokol lampiran: begin/chunk/end/download | P1 | T3.3 | ⬜ |
| T4.5 | Client upload/download lampiran di I/O pool | P3 | T4.4 | ⬜ |
| T4.6 | UI daftar lampiran + progress + tombol download | P4 | T4.5 | ⬜ |
| T4.7 | Hardening: batas ukuran pesan/file, antrean penuh, exception per session | P1 | T4.4 | ⬜ |
| T4.8 | Integration test: server ephemeral + 2 client (join, CRUD, move) | P2 | T3.4 | ⬜ |
| T4.9 | Bounded `outQueue` (256) + kebijakan putuskan session saat penuh | P1 | T1.2 | ⬜ |

**C4:** server dimatikan dan dinyalakan kembali; board/list/card/komentar utuh; upload lampiran dari B bisa diunduh di A dengan isi identik; satu client diputus paksa, server tetap melayani.

### Fase 5 — Stabilisasi & demo (H5)

| ID | Task | Owner | Dep | Status |
|---|---|---|---|---|
| T5.1 | Uji dua laptop di LAN (bukan localhost), catat IP dan firewall | P1 | C4 | ⬜ |
| T5.2 | Perbaikan bug hasil uji | semua | T5.1 | ⬜ |
| T5.3 | Laporan: latar belakang, perancangan, implementasi, pengujian | semua | — | ⬜ |
| T5.4 | Diagram usecase + arsitektur untuk laporan | P3 | — | ⬜ |
| T5.5 | README final: cara build, cara run, akun/port, troubleshooting | P2 | — | ⬜ |
| T5.6 | Rekam video backup demo (opsional, pengaman kalau jaringan lab bermasalah) | P4 | C5 | ⬜ |

**C5:** demo penuh sesuai skrip di bagian 7 berjalan di dua laptop tanpa intervensi di luar skrip.

### Fase 6 — Buffer & presentasi (H6)

| ID | Task | Owner | Dep | Status |
|---|---|---|---|---|
| T6.1 | Latihan presentasi per orang (masing-masing 2 menit menjelaskan lane-nya) | semua | C5 | ⬜ |
| T6.2 | Freeze kode; hanya perbaikan bug kritis | semua | T6.1 | ⬜ |
| T6.3 | Siapkan lingkungan presentasi: jar, script, IP statis, cadangan hotspot | P2 | T6.1 | ⬜ |

**C6:** setiap anggota bisa menjelaskan modulnya tanpa membaca kode; jar dan script siap di kedua laptop.

## 4. Cut list

Kalau waktu mepet, potong dari atas ke bawah. Jangan pernah memotong item di bawah garis.

1. ➖ UDP discovery (Tidak masuk task wajib; input IP manual sudah cukup)
2. ➖ Activity log per board
3. ➖ Reconnect otomatis (cukup tombol kembali ke Connect)
4. ➖ Lampiran file (stream tetap terbukti lewat object stream + persistence)
5. ➖ Assignee & prioritas (card tetap berfungsi dengan judul + deskripsi)
6. ➖ Komentar (sinkronisasi card sudah cukup)

**Garis keras — tidak boleh dipotong:**
host/join, presence, board/list/card CRUD, move card, sinkronisasi real-time, persistence, log server, demo dua mesin.

## 5. Ketergantungan antar-lane

```mermaid
flowchart LR
    T02["T0.2 common skeleton"] --> T03["T0.3 ClientApi"]
    T03 --> T05["T0.5 BoardFrame statis"]
    T01["T0.1 pom"] --> T04["T0.4 tema"]
    T11["T1.1 server socket"] --> T12["T1.2 session"]
    T12 --> T21["T2.1 executor"]
    T21 --> T22["T2.2 broadcast"]
    T06["T1.6 BoardService"] --> T24["T2.4 CRUD"]
    T19["T1.9 Connection"] --> T28["T2.8 dashboard"]
    T29["T2.9 render board"] --> T37["T3.7 drag & drop"]
```

Aturan: kalau lane lain menunggu, **jangan menunggu diam**. Pakai `FakeClientApi` (P4) atau tulis test terhadap interface (P3/P2). Blocking hanya boleh terjadi pada T0.2, maksimal setengah hari.

## 6. Pembagian laporan

| Bagian laporan | Penanggung jawab | Bantuan |
|---|---|---|
| Bab 1 Latar belakang & tujuan | P3 | semua (masukan) |
| Bab 2 Perancangan sistem (usecase, arsitektur, skenario) | P3 | P2 (server), P1 (protokol) |
| Bab 3 Implementasi — Socket & protokol | P1 | — |
| Bab 3 Implementasi — State, persistence, threading server | P2 | — |
| Bab 3 Implementasi — Client core & sinkronisasi | P3 | — |
| Bab 3 Implementasi — UI/UX & interaksi | P4 | — |
| Bab 4 Pengujian & hasil | P2 | semua (hasil uji) |
| Bab 5 Kesimpulan & saran | semua | — |

Setiap orang wajib bisa menjelaskan bab yang bukan miliknya pada level alur, karena penilaian bersifat individu.

## 7. Skrip demo (7 menit)

| Waktu | Aksi | Pelaku | Yang dijelaskan |
|---|---|---|---|
| 0:00 | Buka slide 1 halaman: masalah & solusi | P3 | Latar belakang |
| 0:30 | Laptop A: jalankan `run-server`; tunjukkan log | P2 | ServerSocket, accept thread |
| 1:00 | Laptop B & C: join; tunjukkan presence | P3 | Handshake, join, presence broadcast |
| 1:45 | B buat board + 3 list | P4 | Command → server → snapshot |
| 2:30 | B buat 3 card; A dan C melihat seketika | P4 | Broadcast, writer queue |
| 3:15 | A geser card Todo → Doing; semua berubah | P4 | CARD_MOVE, server-authoritative |
| 4:00 | Dua orang geser card yang sama bersamaan | P1 | Urutan command, konsistensi |
| 4:45 | C buka detail, tulis komentar; A melihat | P3 | Sinkronisasi state |
| 5:15 | C upload lampiran; A download | P2 | Byte stream, chunk |
| 5:45 | Tutup paksa client B; server tetap jalan | P1 | Exception per session, thread isolation |
| 6:15 | Restart server; state utuh | P2 | Object stream ke file, atomic write |
| 6:40 | Tutup: materi yang tercakup | P3 | Ringkasan socket/thread/stream |

## 8. Log progres

Tambahkan baris di bawah setiap akhir sesi. Format: tanggal · lane · ringkasan · hambatan.

```
2026-11-29 · semua · dokumen PRD/ARCHITECTURE/CONVENTION/PROGRESS disepakati · -
```

## 9. Risiko aktif

| Risiko | Pemicu | Rencana |
|---|---|---|
| Drag & drop lebih lama dari estimasi | T3.7 belum selesai di C3 | Fallback: pindah card lewat menu "Move to…" (tetap memakai CARD_MOVE) |
| Firewall lab memblokir 5050 | C5 gagal konek | Uji di H1, siapkan port alternatif + izin firewall |
| Anggota tidak paham modul lain | Pertanyaan saat presentasi | Walkthrough 10 menit tiap checkpoint, bukan hanya demo |
| Laporan dikerjakan di akhir | H5 penuh | Setiap lane menulis bagiannya sejak H2, sekalian saat coding |
| Object stream corrupt saat disconnect | Exception di reader | Sudah dirancang: tutup session, jangan server |
