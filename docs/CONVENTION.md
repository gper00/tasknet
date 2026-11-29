# CONVENTION — TaskNet

Versi: 1.0 · Tanggal: 2026-11-29
Aturan main teknis untuk semua anggota. Tujuannya satu: kode dari empat orang harus terasa seperti ditulis satu orang, dan integrasi tidak memakan waktu.

Kalau ada aturan di sini yang menghambat, **bicarakan dulu**, jangan dilanggar diam-diam.

---

## 1. Toolchain

| Item | Versi/ketentuan |
|---|---|
| JDK | 17 (LTS). Jangan memakai fitur di atas 17 |
| Build | Maven (`mvn`) |
| Encoding | UTF-8 |
| Baris baru | LF (diatur `.gitattributes`) |
| Dependensi runtime | FlatLaf saja |
| Dependensi test | JUnit 5 |
| IDE | Bebas (IntelliJ/VS Code/NetBeans), tapi hasil `mvn package` harus jalan di terminal |

Menambah dependensi baru wajib dibicarakan di grup dulu. Aturan: kalau bisa ditulis sendiri < 50 baris, tulis sendiri.

## 2. Struktur repositori

```
tasknet/
├── pom.xml
├── README.md
├── docs/                  # PRD, ARCHITECTURE, CONVENTION, PROGRESS
├── src/main/java/id/tasknet/{common,server,client}
├── src/main/resources/    # ikon, tema
├── src/test/java/id/tasknet/...
├── run-server.sh / .bat
└── run-client.sh / .bat
```

- Tidak ada file `.class`, `target/`, atau data runtime yang di-commit.
- `tasknet-data/` masuk `.gitignore`.
- File besar (video, jar, installer) tidak masuk repo.

## 3. Git

### 3.1 Branch

| Branch | Fungsi |
|---|---|
| `main` | Selalu bisa di-build. Hanya menerima merge dari PR |
| `feat/<lane>-<ringkas>` | Fitur, contoh: `feat/p1-client-session` |
| `fix/<ringkas>` | Perbaikan |
| `docs/<ringkas>` | Dokumen saja |

Lane: `p1` (network/protocol), `p2` (server domain), `p3` (client core), `p4` (board UI).

Aturan:
- Mulai hari ke-2, **dilarang push langsung ke `main`**.
- Satu branch = satu tujuan. Jangan campur refactor besar dengan fitur.
- Rebase/merge `main` ke branch sendiri sebelum minta review.

### 3.2 Commit

Format Conventional Commits:

```
<tipe>(<scope>): <ringkasan imperatif>

<opsional: kenapa, bukan apa>
```

Tipe: `feat`, `fix`, `refactor`, `test`, `docs`, `chore`, `style`.
Scope: `protocol`, `server`, `client`, `ui`, `persistence`, `docs`.

Contoh:
```
feat(protocol): tambah CARD_MOVE dan payload MoveCard
fix(server): tutup session saat readObject EOF
docs(progress): update status lane P4
```

Satu commit = satu perubahan logis yang bisa di-revert.

### 3.3 Pull request

- Judul jelas, deskripsi berisi: apa yang berubah, cara mengetes, screenshot (untuk UI).
- Minimal **1 reviewer** dari lane lain. Reviewer mengecek bagian "Review checklist" di bawah.
- PR tidak boleh lebih dari ~400 baris perubahan bersih; kalau lebih, pecah.
- Merge: squash merge ke `main`, hapus branch.

## 4. Gaya kode Java

- Indentasi 4 spasi, tanpa tab.
- Panjang baris maksimal 110 karakter.
- Nama kelas `PascalCase`, method/field `camelCase`, konstanta `UPPER_SNAKE_CASE`.
- Nama harus menjelaskan maksud: `moveCardTo`, bukan `mct`. Singkatan hanya yang lazim (`id`, `dto`, `ui`, `io`).
- Import eksplisit; dilarang `import *`.
- Field `final` bila tidak berubah. Parameter method juga `final` bila memungkinkan (opsional, konsisten per kelas).
- Dilarang meninggalkan `System.out.println` untuk logika aplikasi. Pakai logger (bagian 8).
- Dilarang `catch (Exception e) {}` kosong. Minimal log + komentar alasan.
- Kode mati, `TODO` tanpa nama, dan komentar hasil generate yang tidak dimengerti **tidak boleh masuk `main`**.
- Komentar menjelaskan **kenapa**, bukan **apa**. Kode yang butuh komentar "apa" berarti perlu diganti nama.

## 5. Aturan paket dan dependensi

```
common  ←  server
common  ←  client
server  ✗→ client
client  ✗→ server
```

- `common` hanya berisi model, protokol, dan util murni. **Tidak boleh** mengimpor Swing, socket, atau file I/O.
- `server` tidak boleh mengimpor `javax.swing` kecuali di `server/ui`.
- `client` tidak boleh mengimpor apa pun dari `id.tasknet.server`.
- DTO protokol tinggal di `common.protocol.payload`, bukan di `server`/`client`.
- Interface `ClientApi` adalah satu-satunya pintu UI ke jaringan. UI tidak boleh menyentuh `Connection` langsung.

## 6. Aturan threading dan UI

Ini bagian yang paling sering bikin bug. Aturannya tidak negotiable.

**Wajib**
1. Semua manipulasi komponen Swing di EDT.
2. Pesan jaringan masuk diproses dengan `SwingUtilities.invokeLater(...)`.
3. Operasi file dan jaringan di thread non-EDT.
4. Satu socket hanya boleh ditulis oleh **satu** thread (writer thread-nya).
5. Thread diberi nama sesuai pola: `srv-accept`, `srv-read-<user>`, `srv-write-<user>`, `srv-command`, `srv-save`, `cli-read`, `cli-write`, `cli-ping`, `cli-io-*`.
6. Antrean antar-thread memakai `BlockingQueue`, bukan `wait/notify` manual.

**Dilarang**
1. `Thread.sleep` di EDT.
2. `synchronized` pada objek Swing.
3. Memanggil `dispose()`/`setVisible()` dari thread non-EDT.
4. Menulis langsung ke `ObjectOutputStream` dari `CommandExecutor` (harus lewat `outQueue`).
5. `new Thread(...)` tersebar; buat lewat satu tempat (factory/komponen yang jelas).

**Pola yang dipakai**

```java
// client: terima pesan
while ((msg = in.readObject()) != null) {
    SwingUtilities.invokeLater(() -> handler.accept(msg));
}

// server: broadcast
for (ClientSession s : sessions) {
    if (s.isSubscribedTo(boardId)) s.enqueue(snapshot);
}
```

## 7. Protokol dan DTO

- Semua payload adalah `record` immutable yang `implements Serializable`.
- `Message` memiliki `serialVersionUID`. Setiap perubahan bentuk `Message` harus disepakati tim.
- Jangan pernah menaruh objek non-serializable, lambda, `Thread`, `InputStream`, atau komponen Swing di payload.
- Setiap `MessageType` baru wajib:
  1. ditambahkan ke enum,
  2. ditambahkan ke tabel di `ARCHITECTURE.md`,
  3. ditangani di `switch` server **dan** client (termasuk cabang default yang mengirim `ERROR`).
- Pesan yang tidak dikenal tidak boleh membuat server crash: balas `ERROR` dan lanjut.
- Setiap `ERROR` wajib membawa `correlationId` dari `Message.id` pengirim (null jika bukan respons command).
- `CARD_UPDATE` memakai `CardPatch` (field `null` = tidak berubah), bukan `Card` penuh.
- Urutan list/card adalah urutan elemen `List`; jangan menambahkan field `position`.
- Antrean keluar per client **bounded**; saat penuh, putuskan session. Jangan pernah menulis ke socket dari `CommandExecutor`.

## 8. Logging dan error

- Gunakan satu logger sederhana (`AppLog`) yang menulis ke `System.err` dan, di server, ke `ServerWindow`.
- Format: `[HH:mm:ss] [thread-name] LEVEL  pesan`
- Level: `INFO` untuk lifecycle, `WARN` untuk input tidak valid, `ERROR` untuk exception.
- Exception yang ditangkap wajib menyertakan stack trace di level `ERROR` (kecuali disconnect normal).
- Pesan error ke pengguna harus bisa ditindaklanjuti: "Server tidak ditemukan di 192.168.1.5:5050" bukan "Error".

## 9. Build dan menjalankan

```bash
mvn clean package            # menghasilkan target/tasknet.jar
java -jar target/tasknet.jar             # launcher Swing
java -jar target/tasknet.jar server 5050 # server headless + log window
java -jar target/tasknet.jar client      # client
mvn test                     # unit + integration test
```

Script lab:
```bash
./run-server.sh    # atau run-server.bat
./run-client.sh    # atau run-client.bat
```

Sebelum push:
```bash
mvn -q clean package && mvn -q test
```

## 10. Review checklist

Reviewer menolak PR jika salah satu gagal:

- [ ] `mvn clean package` dan `mvn test` lulus.
- [ ] Tidak ada panggilan Swing di luar EDT.
- [ ] Tidak ada I/O jaringan/file di EDT.
- [ ] `common` tidak mengimpor `server`/`client`/Swing.
- [ ] Pesan baru tercatat di `ARCHITECTURE.md` dan ditangani dua sisi.
- [ ] Tidak ada `System.out.println` atau `catch` kosong.
- [ ] Nama variabel/kelas bisa dipahami tanpa membuka isi method.
- [ ] Fitur sudah dicoba manual (sebutkan caranya di deskripsi PR).
- [ ] Status di `PROGRESS.md` diperbarui.

## 11. Definition of Done

Sebuah task dianggap selesai jika:

1. Kode sudah di-merge ke `main`.
2. Test terkait lulus.
3. Sudah dicoba manual sesuai kriteria terima di `PRD.md`.
4. Dokumentasi yang terdampak diperbarui (protokol, progress).
5. Pemilik task bisa menjelaskan alurnya ke anggota lain tanpa membaca kode.
6. Tidak menambah warning baru saat build.

## 12. Yang tidak boleh dilakukan

- Menambah dependensi tanpa diskusi.
- Mengubah `Message`/`MessageType` tanpa memberi tahu lane lain.
- Commit langsung ke `main` setelah hari ke-2.
- Menyimpan data runtime, build output, atau file rahasia di repo.
- "Sementara" yang tidak pernah dirapikan. Kalau menulis `// sementara`, sertakan nama dan tanggal.
