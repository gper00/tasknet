# PRD — TaskNet

Versi: 1.0 · Tanggal: 2026-11-29 · Status: draft untuk disepakati tim
Produk: aplikasi desktop Java untuk manajemen proyek kanban di jaringan lokal (LAN).

---

## 1. Ringkasan

TaskNet adalah papan kanban kolaboratif yang berjalan sepenuhnya di jaringan lokal. Satu anggota menjalankan **server** dari laptopnya, anggota lain **join** lewat IP di jaringan yang sama, dan semua perubahan papan (tambah kartu, pindah kartu, komentar) terlihat real-time di semua layar.

Dibuat sebagai tugas akhir mata kuliah **Pemrograman Internet** dengan fokus implementasi **Socket, Multithreading, dan Stream** dalam Java.

## 2. Latar belakang

Kerja kelompok — di lab, kelas, atau kantor kecil — sering terkendala jaringan internet yang lambat atau tidak tersedia, sementara kebutuhan untuk membagi dan memantau tugas tetap ada. Solusi berbasis cloud (Trello, Notion) bergantung pada internet dan akun, sementara solusi lokal yang ada umumnya berupa file spreadsheet yang tidak bisa dikerjakan bersama secara langsung.

TaskNet menjawab hal itu: satu aplikasi desktop yang cukup dijalankan di jaringan lokal, tanpa internet, tanpa database, tanpa akun. Server menyimpan state proyek dan menyiarkan setiap perubahan ke semua client yang terhubung.

Dari sisi akademik, kasus ini dipilih karena **kolaborasi real-time memang membutuhkan koneksi persisten**. Socket bukan tempelan: tanpa socket tidak ada sinkronisasi, tanpa thread satu client macet akan membekukan yang lain, dan tanpa stream tidak ada pertukaran objek maupun penyimpanan state.

## 3. Target pengguna

| Persona | Kebutuhan utama |
|---|---|
| Ketua kelompok tugas kampus | Membagi tugas, melihat progres, memindahkan kartu saat status berubah |
| Anggota kelompok | Melihat tugasnya, menambah komentar, melampirkan file |
| Pengguna di lab/kantor tanpa internet stabil | Tetap bisa berkolaborasi tanpa cloud |

Tidak ada peran admin/member di MVP: semua yang terhubung punya hak yang sama.

## 4. Tujuan dan metrik keberhasilan

**Tujuan**
1. Dua atau lebih client dapat bekerja pada papan yang sama secara real-time.
2. State tetap ada setelah server restart.
3. Semua materi mata kuliah (socket, multithreading, stream) terlihat dan bisa dijelaskan dari kode.
4. Demo berjalan tanpa internet dan tanpa instalasi database.

**Metrik keberhasilan**
- Perubahan dari satu client terlihat di client lain < 1 detik di LAN.
- 4 client aktif bersamaan tanpa error.
- Server tetap melayani client lain saat satu client ditutup paksa.
- State utuh setelah server dimatikan dan dinyalakan lagi.
- Demo 7 menit selesai tanpa intervensi manual di luar skrip.

## 5. Ruang lingkup

### 5.1 MVP (wajib)

| Area | Isi |
|---|---|
| Sesi | Host server, join dengan nama, daftar user online |
| Board | Daftar board, buat board, buka board |
| List | Tambah, ganti nama, hapus |
| Card | Tambah, edit (judul, deskripsi, prioritas, assignee), hapus, pindah |
| Sinkronisasi | Semua perubahan tersiar ke semua client yang membuka board |
| Kolaborasi | Komentar per card, indikator user online |
| Persistence | Autosave ke file, load saat server start |
| Operasional | Jendela log server, konfigurasi port |

### 5.2 Stretch (kalau waktu cukup)

- Lampiran file per card (upload/download lewat socket).
- Discovery server via UDP (tombol "Scan").
- Activity log per board.
- Reconnect otomatis setelah koneksi putus.

### 5.3 Di luar lingkup

Autentikasi/password, role & izin, akses internet/TLS, client web/mobile, database, rich text, notifikasi OS, multi-server.

## 6. User stories

| ID | Sebagai | Saya ingin | Agar |
|---|---|---|---|
| US-01 | Host | menjalankan server dari laptop saya | anggota lain bisa terhubung tanpa server terpisah |
| US-02 | Anggota | join dengan nama dan IP server | saya masuk ke papan yang sama |
| US-03 | Anggota | melihat siapa saja yang online | tahu siapa yang sedang mengerjakan |
| US-04 | Anggota | membuat board proyek | pekerjaan kelompok punya satu tempat |
| US-05 | Anggota | membuat list (Todo/Doing/Done) | tugas terbagi per status |
| US-06 | Anggota | menambah kartu tugas | pekerjaan tercatat |
| US-07 | Anggota | menggeser kartu antar list | status tugas berubah secara visual |
| US-08 | Anggota | membuka detail kartu dan menulis komentar | diskusi menempel pada tugasnya |
| US-09 | Anggota | melihat perubahan orang lain tanpa refresh | semua orang selalu melihat state terbaru |
| US-10 | Host | mematikan lalu menyalakan server tanpa kehilangan data | pekerjaan tidak hilang |
| US-11 | Anggota | melampirkan file ke kartu | dokumen pendukung ada di tempatnya |
| US-12 | Host | melihat log koneksi dan aktivitas | bisa memantau dan mendemokan sistem |

## 7. Kebutuhan fungsional

Prioritas: **P0** = wajib demo, **P1** = target, **P2** = stretch.

| ID | Kebutuhan | Prio | Kriteria terima |
|---|---|---|---|
| FR-01 | Server dapat dijalankan dari aplikasi (mode Host) atau CLI | P0 | Server listen di port (default 5050), log menampilkan "listening" |
| FR-02 | Client dapat join dengan nama + IP + port | P0 | Nama tampil di daftar online semua client; identitas (id) stabil meski reconnect/restart |
| FR-03 | Server menolak join dengan nama kosong atau nama yang sedang online | P0 | Client menerima pesan error yang jelas; nama lama yang offline boleh dipakai ulang |
| FR-04 | Semua client menerima daftar user online terbaru | P0 | Join/keluar user langsung terlihat di semua client |
| FR-05 | Client dapat meminta daftar board | P0 | Dashboard menampilkan board yang ada di server |
| FR-06 | Client dapat membuat board | P0 | Board baru muncul di dashboard semua client |
| FR-07 | Client dapat membuka board dan menerima snapshot penuh | P0 | Isi board identik di semua client |
| FR-08 | Client dapat membuat/mengganti nama/menghapus list | P0 | Perubahan tersiar dan persisten |
| FR-09 | Client dapat membuat card pada list | P0 | Card muncul di semua client tanpa refresh |
| FR-10 | Client dapat mengedit card (judul, deskripsi, prioritas, assignee) | P0 | Perubahan tersiar; assignee hanya dari user yang dikenal |
| FR-11 | Client dapat menghapus card | P0 | Card hilang di semua client |
| FR-12 | Client dapat memindahkan card antar list dan mengubah urutan | P0 | Posisi akhir sama di semua client |
| FR-13 | Perubahan state hanya berasal dari server | P0 | Client yang mencoba memaksa state lokal akan diselaraskan oleh snapshot berikutnya |
| FR-14 | Client dapat menambah komentar pada card | P1 | Komentar tampil dengan nama penulis dan waktu |
| FR-15 | Server menyimpan state ke file secara berkala dan saat shutdown | P0 | Restart server mempertahankan board/list/card |
| FR-16 | Jendela server menampilkan log koneksi dan command | P1 | Log memuat waktu, thread, dan jenis pesan |
| FR-17 | Client dapat mengunggah lampiran ke card | P2 | File tersimpan di server; client lain bisa mengunduh isi yang sama |
| FR-18 | Client dapat menemukan server via UDP broadcast | P2 | Tombol Scan menemukan server dalam < 5 detik |
| FR-19 | Client dapat reconnect setelah koneksi putus | P2 | Setelah server hidup lagi, client dapat join ulang tanpa restart aplikasi |
| FR-20 | Board memiliki activity log | P2 | Aksi terakhir tampil dengan pelaku dan waktu |

## 8. Kebutuhan non-fungsional

| ID | Kebutuhan |
|---|---|
| NFR-01 | Latensi sinkronisasi < 1 detik pada LAN untuk papan < 500 card |
| NFR-02 | Mendukung minimal 8 client bersamaan tanpa error |
| NFR-03 | Tidak ada operasi I/O jaringan atau file yang berjalan di EDT |
| NFR-04 | Satu client yang disconnect/macet tidak menghentikan server atau client lain |
| NFR-05 | Server tidak crash karena input tidak valid dari client |
| NFR-06 | Berjalan dengan JDK 17+ tanpa database dan tanpa internet |
| NFR-07 | Dapat dijalankan lewat satu jar + script di Windows dan Linux |
| NFR-08 | Setiap modul dapat dijelaskan oleh minimal dua anggota tim |

## 9. Skenario demo (7 menit)

1. Laptop A menjalankan server; jendela log terbuka.
2. Laptop B dan C join; keduanya muncul di indikator online.
3. B membuat board "Tugas Akhir" dan tiga list.
4. B membuat card; A dan C melihat card muncul seketika.
5. A menggeser card dari Todo ke Doing; posisi berubah di semua layar.
6. C membuka detail card dan menambah komentar; terlihat di A dan B.
7. C mengunggah lampiran; A mengunduhnya (stretch).
8. B menutup aplikasi paksa; server mencatat disconnect, A dan C tetap berjalan.
9. Server di-restart; state board tetap utuh.
10. Tim menjelaskan alur pesan, thread yang terlibat, dan stream yang dipakai dengan bantuan log server.

## 10. Pertanyaan terbuka

- Nama aplikasi final dan branding (default: TaskNet).
- Apakah laporan perlu format khusus dari kampus (bab, sitasi)?
- Apakah presentasi memakai satu laptop host + satu client, atau dua laptop nyata? (disarankan dua laptop untuk membuktikan jaringan)
