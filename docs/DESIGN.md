# Desain Teknis — Aplikasi Peminjaman Aset Kantor

Dokumen ini menjelaskan *mengapa* sistem dibangun seperti ini. Cara menjalankan, akun demo,
dan daftar endpoint ada di [README](../README.md).

## 1. Arsitektur

```
React (Vite) :5173 ──/api (proxy)──> Spring Boot :8080 ──JDBC──> MySQL 8.4 :3306 (Docker, 127.0.0.1)
```

Backend dibagi per fitur (`auth`, `asset`, `loan`, `user`), masing-masing berlapis
`controller → service → repository`. Aturan bisnis dan transaksi hanya ada di service dan entity;
controller memetakan HTTP ke DTO, dan entity JPA tidak pernah dikirim langsung sebagai response.

## 2. Skema database

Dikelola Flyway (`backend/src/main/resources/db/migration`). Hibernate hanya memvalidasi
(`ddl-auto=validate`), sehingga skema tidak pernah berubah diam-diam.

| Tabel | Kolom penting | Constraint |
|---|---|---|
| `users` | `username`, `password` (BCrypt), `full_name`, `role` | `username` unik; `role IN (ADMIN, USER)` |
| `assets` | `code`, `name`, `category`, `status` | `code` unik; `status IN (AVAILABLE, UNAVAILABLE)` |
| `loan_requests` | `user_id`, `asset_id`, `borrow_date`, `return_date`, `purpose`, `status`, `admin_note`, `decided_by`, `decided_at`, `returned_at` | FK ke `users` dan `assets`; `CHECK (return_date >= borrow_date)`; `status IN (PENDING, APPROVED, REJECTED, RETURNED)` |

Index `(asset_id, status, borrow_date, return_date)` melayani query bentrok tanggal;
index `(user_id, created_at)` melayani riwayat milik user.

### Status aset: disimpan vs diturunkan

`assets.status` hanya ketersediaan yang diatur admin: `AVAILABLE`, atau `UNAVAILABLE` bila aset
rusak atau sedang diperbaiki. **"Sedang dipinjam" tidak disimpan.** Nilainya (`onLoan` di response)
diturunkan dari peminjaman `APPROVED` yang tanggal pinjamnya sudah tiba. Dengan begitu hanya ada
satu sumber kebenaran: aset yang disetujui untuk bulan depan tidak tampil "dipinjam" hari ini, dan
tidak ada status yang perlu disinkronkan setiap kali ada persetujuan atau pengembalian.

## 3. Siklus hidup pengajuan

```
PENDING ──approve──> APPROVED ──return──> RETURNED
   ├─────reject────> REJECTED
   └─────cancel────> CANCELLED   (oleh peminjamnya sendiri)
```

Perpindahan status hanya lewat method domain di `LoanRequest`. Transisi lain ditolak dengan 409
dan pesan yang menyebut status saat ini.

## 4. Aturan bisnis

Semua ditegakkan di backend. Frontend mengulang aturan yang sama hanya untuk umpan balik cepat.

| Kode | Aturan | Tempat | Respons |
|---|---|---|---|
| BR-1 | Tanggal kembali ≥ tanggal pinjam | DTO `@AssertTrue`, service, `CHECK` di database | 400 |
| BR-2 | Tanggal pinjam tidak boleh sebelum hari ini (zona Asia/Jakarta) | service | 400 |
| BR-3 | Tidak boleh beririsan dengan pengajuan `PENDING`/`APPROVED` lain pada aset yang sama | service | 409 |
| BR-4 | Aset `UNAVAILABLE` tidak bisa diajukan atau disetujui | service | 409 |
| BR-5 | Saat disetujui, bentrok dicek ulang terhadap pengajuan `APPROVED` lain | service | 409 |
| BR-6 | Pengajuan yang periodenya sudah lewat tidak bisa disetujui | service | 409 |
| BR-7 | Penolakan wajib disertai catatan; persetujuan boleh tanpa catatan | DTO | 400 |
| BR-8 | Keperluan 5–255 karakter, diukur setelah spasi di tepi dibuang | DTO, service | 400 |
| BR-9 | Aset yang punya riwayat peminjaman tidak bisa dihapus | service | 409 |
| BR-10 | Kode aset unik tanpa membedakan huruf besar/kecil, disimpan dalam huruf besar | service, `UNIQUE` | 409 |
| BR-11 | Kategori yang sama dengan kategori aset lain (tanpa membedakan huruf besar/kecil) memakai ejaan yang sudah ada; kategori baru dirapikan spasinya dan dikapitalkan huruf pertamanya | service | — |
| BR-12 | Hanya peminjam yang bisa membatalkan pengajuannya, dan hanya selama masih `PENDING`. Pengajuan milik orang lain dijawab 404 agar keberadaannya tidak terungkap | service, entity | 404 / 409 |
| BR-13 | "Terlambat" = `APPROVED` dengan tanggal kembali sebelum hari ini. Diturunkan saat dibaca, tidak disimpan | entity | — |

**Rumus bentrok (BR-3, BR-5).** Rentang A dan B beririsan bila
`A.borrow ≤ B.return AND A.return ≥ B.borrow`. Kedua ujung inklusif, jadi peminjaman yang
dikembalikan tanggal 21 bentrok dengan peminjaman yang mulai tanggal 21: pada hari itu aset belum
tentu sudah kembali. `PENDING` ikut dihitung agar dua karyawan tidak mengantre di slot yang sama.

**Konkurensi.** Pengajuan mengunci baris aset (`SELECT ... FOR UPDATE`) sebelum memeriksa bentrok
lalu menyimpan, dalam satu transaksi. Persetujuan, penolakan, dan pengembalian mengunci baris
pengajuan, sehingga dua admin tidak bisa memutuskan pengajuan yang sama bersamaan. Urutan
penguncian selalu pengajuan lalu aset, untuk menghindari deadlock. `LoanConcurrencyTest`
membuktikannya: dari 8 pengajuan serentak untuk rentang yang sama, tepat satu yang lolos
(tanpa penguncian, kedelapannya lolos).

## 5. Keamanan

- **Autentikasi.** JWT HS256 diterbitkan sendiri (`oauth2-resource-server` bawaan Spring), berlaku
  8 jam, dengan claim `sub`, `role`, `jti`, dan `iss` yang divalidasi. Kunci dari `JWT_SECRET`; bila
  tidak diset, kunci acak dibuat setiap startup, sehingga tidak ada kunci yang bisa ditebak dari repo.
- **Logout.** `jti` token dimasukkan ke denylist sampai token kedaluwarsa, jadi token yang sudah
  logout langsung ditolak (401), bukan hanya dihapus di browser.
- **Otorisasi dua lapis.** Aturan per path di `SecurityFilterChain` (diakhiri `denyAll`) ditambah
  `@PreAuthorize` di setiap method controller. Endpoint baru yang lupa didaftarkan tetap tertutup.
- **Kepemilikan data.** Riwayat user diambil dari subject token, bukan dari parameter request.
  Endpoint jadwal aset mengembalikan rentang tanggal tanpa identitas peminjam.
- **Login.** Password BCrypt. Pesan galat sama untuk username tak dikenal dan password salah.
  Lima kegagalan dalam 15 menit mengunci kombinasi username + IP selama 15 menit (429). Dikunci per
  IP agar orang lain tidak bisa sengaja mengunci akun sah; entri kedaluwarsa dibuang otomatis.
- **Galat.** Semua galat memakai format `{ success, data, message, errors }`. Detail teknis hanya
  dicatat di log server.
- **Database lokal.** Port MySQL hanya di-bind ke `127.0.0.1`.

## 6. Frontend

- **Penjaga rute.** `RequireRole` mengalihkan pengunjung tanpa sesi ke login, dan role yang salah ke
  halamannya sendiri. Ini kenyamanan tampilan; penegakan sebenarnya di backend.
- **Sesi.** Token di `localStorage` agar bertahan saat refresh. Sesi berakhir otomatis tepat saat
  token kedaluwarsa, dan setiap respons 401 mengeluarkan user dari aplikasi.
- **Kategori aset** disimpan sebagai teks, bukan tabel master. Form menampilkannya sebagai dropdown berisi
  kategori yang sudah dipakai aset lain (diambil dari daftar aset), ditambah pilihan "+ Kategori baru…"
  yang membuka field teks. Backend tetap menyeragamkan ejaannya (BR-11), sehingga "kamera" tidak menjadi
  kategori kedua di samping "Kamera", termasuk untuk data yang masuk langsung lewat API.
- **Validasi.** Skema Zod di `lib/validation.js` mencerminkan validasi backend dengan pesan yang sama.
  Galat per-field dari server dipetakan kembali ke field form.
- **Pop-up pengajuan** menampilkan tanggal yang sudah terpakai dan memperingatkan bentrok sebelum
  dikirim, dengan rumus yang sama dengan backend. Bila server tetap menolak dengan 409 (misalnya
  orang lain baru saja mengajukan), daftar tanggal dimuat ulang.

## 7. Batasan yang disadari

| Batasan | Alasan / jalan keluar |
|---|---|
| Denylist token dan penguncian login di memori | Cukup untuk satu instance; untuk banyak instance pindahkan ke Redis. Hilang saat restart. |
| Role diambil dari token selama masa berlakunya | Tidak ada fitur ubah role; bila ditambah, cocokkan dengan database atau perpendek masa token. |
| Lewat proxy Vite, semua request terlihat dari `127.0.0.1` | Penguncian login praktis menjadi per username saat dev; di produksi baca IP dari reverse proxy tepercaya. |
| Token di `localStorage` | Lebih tahan XSS dengan cookie `httpOnly` + proteksi CSRF. |
| Aset bisa diubah ke Tidak Tersedia saat masih ada pinjaman aktif | Persetujuan berikutnya ditolak (BR-4); bisa ditambah peringatan di form admin. |
| Tabel aset dicari dan dipaginasi di browser | Jumlah aset kantor terbatas dan daftar lengkap dipakai untuk dropdown kategori; tabel pengajuan, yang terus bertambah, dipaginasi di server. |
| Belum ada notifikasi dan log audit | Di luar cakupan soal. |
