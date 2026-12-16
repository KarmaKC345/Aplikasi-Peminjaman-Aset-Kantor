# Aplikasi Peminjaman Aset Kantor

Aplikasi web untuk mengelola peminjaman aset kantor (laptop, proyektor, kamera, dan lainnya).
Karyawan mengajukan peminjaman; admin menyetujui, menolak, dan menandai aset yang sudah kembali.

| Login | Dashboard admin |
|---|---|
| ![Halaman login](docs/screenshots/login.png) | ![Dashboard admin](docs/screenshots/admin.png) |
| **Halaman karyawan** | **Pop-up pengajuan** |
| ![Halaman karyawan](docs/screenshots/user.png) | ![Pop-up pengajuan dengan tanggal yang sudah dipesan](docs/screenshots/request-modal.png) |

<details>
<summary>Form aset dengan dropdown kategori</summary>

![Form tambah aset](docs/screenshots/asset-form.png)

</details>

| Lapisan  | Teknologi |
|----------|-----------|
| Frontend | React 19, Vite 8, React Router, React Hook Form + Zod, Axios; font Plus Jakarta Sans dan Barlow Condensed (self-hosted lewat Fontsource) |
| Backend  | Spring Boot 4.2 (Java 21), Spring Security (JWT), Spring Data JPA, Bean Validation, Flyway, springdoc (Swagger UI) |
| Database | MySQL 8.4 (lewat Docker Compose) |
| Test     | JUnit 5, Mockito, MockMvc + H2, Testcontainers MySQL (backend) · Vitest + Testing Library (frontend) · Playwright (end-to-end) |

---

## Menjalankan di lokal

### Prasyarat

- **JDK 21** atau lebih baru
- **Node.js** 20.19+ atau 22.12+
- **Docker** (untuk MySQL). Tanpa Docker, siapkan MySQL 8 sendiri dengan database `asset_loan` dan sesuaikan variabel di `backend/src/main/resources/application.properties`.

Maven tidak perlu diinstal; proyek memakai Maven Wrapper (`mvnw`).

### Langkah

```bash
# 1. Database
docker compose up -d

# 2. Backend — http://localhost:8080
cd backend
./mvnw spring-boot:run          # Windows: mvnw.cmd spring-boot:run

# 3. Frontend — http://localhost:5173 (terminal lain)
cd frontend
npm install
npm run dev
```

Buka **http://localhost:5173**. Saat backend pertama kali jalan, Flyway membuat skema dan data contoh otomatis terisi.

### Akun demo

| Role  | Username | Password   |
|-------|----------|------------|
| Admin | `admin`  | `admin123` |
| User  | `budi`   | `user123`  |
| User  | `siti`   | `user123`  |

Akun demo dan 6 aset contoh dibuat oleh `DataSeeder` hanya bila tabelnya masih kosong.
Untuk mengosongkan database dan mulai dari awal: `docker compose down -v`.

### Konfigurasi

Nilai default sudah cocok untuk lokal. Untuk menggantinya, salin `.env.example` menjadi `.env`
(dibaca Docker Compose) dan set variabel yang sama sebagai environment variable untuk backend:
`DB_HOST`, `DB_PORT`, `DB_NAME`, `DB_USERNAME`, `DB_PASSWORD`, dan `JWT_SECRET` (minimal 32 karakter).
Bila `JWT_SECRET` tidak diset, backend membuat kunci acak setiap kali start, jadi tidak ada kunci yang
bisa ditebak dari repo; konsekuensinya, semua user perlu login ulang setelah backend di-restart.

> Akun demo hanya untuk pengujian lokal. Matikan pembuatannya dengan `app.seed.enabled=false`.

---

## Menjalankan test

```bash
cd backend && ./mvnw test        # 87 test: unit, integrasi (MockMvc + H2), konkurensi, dan MySQL (Testcontainers)
cd frontend && npm test          # 54 test: validasi, komponen, tabel admin, riwayat, route guard
cd frontend && npm run test:e2e  # 5 skenario end-to-end di browser (Playwright)
```

- **Backend** memakai H2 in-memory dalam mode MySQL untuk sebagian besar test, dengan skema dari migrasi
  Flyway yang sama. Lima test di `MySqlIntegrationTest` berjalan di **MySQL 8.4 sungguhan** lewat
  Testcontainers: migrasi, constraint `CHECK`, penguncian baris saat pengajuan serentak, dan query pencarian.
  Test ini otomatis dilewati bila Docker tidak tersedia.
- **End-to-end** butuh backend berjalan di `:8080`; dev server frontend dinyalakan otomatis. Pertama kali,
  pasang browser-nya dengan `npx playwright install chromium`. Skenario membuat data dengan keperluan berawalan
  `E2E-`, jadi sebaiknya dijalankan pada database uji (`docker compose down -v` untuk mengosongkannya).

Dokumentasi API interaktif tersedia di **http://localhost:8080/swagger-ui.html** saat backend berjalan.
Login lewat `POST /api/auth/login`, salin `token` dari respons, lalu tekan **Authorize** dan tempelkan token.

---

## Pemenuhan soal

| Ketentuan | Implementasi |
|---|---|
| Login & logout | `POST /api/auth/login` menerbitkan JWT. Logout **mencabut token di server** (denylist `jti`), jadi token lama langsung ditolak, bukan sekadar dihapus di browser. |
| Dua role, dibatasi di tampilan **dan** API | Tampilan: `RequireRole` mengalihkan role yang salah. API: aturan per path di `SecurityFilterChain` **ditambah** `@PreAuthorize` di setiap method controller. Diuji di `SecurityIntegrationTest`: USER ke endpoint admin → 403, tanpa token → 401. |
| Halaman admin: CRUD aset lewat pop-up | `AssetSection` + `AssetFormModal` (nama, kode, kategori, status ketersediaan). |
| Tabel semua pengajuan + setujui/tolak dengan catatan | `LoanSection` + `DecisionModal`. Catatan wajib saat menolak, opsional saat menyetujui. Filter per status. |
| Tandai aset sudah dikembalikan | Tombol "Tandai Dikembalikan" pada pengajuan berstatus Disetujui. |
| Halaman user: aset tersedia + pop-up pengajuan | `AvailableAssets` + `LoanFormModal` (tanggal pinjam, tanggal kembali, keperluan). Pop-up menampilkan tanggal yang sudah terpakai. |
| Riwayat milik sendiri dengan status | `MyLoans`: Menunggu, Disetujui, Ditolak, Dikembalikan (ditambah Dibatalkan). Kepemilikan diambil dari token, bukan dari parameter request. |
| Tanggal bentrok tidak bisa diajukan | Dicek di `LoanService` dengan query overlap, di dalam transaksi yang mengunci baris aset. |
| Tanggal kembali ≥ tanggal pinjam | Dicek di frontend (Zod), DTO (`@AssertTrue`), service, dan constraint `CHECK` di database. |
| Validasi frontend & backend | Skema Zod mencerminkan Bean Validation di DTO, dengan pesan galat yang sama. |

Di luar ketentuan soal, aplikasi juga mendukung:

- **Pembatalan oleh karyawan** untuk pengajuan yang masih Menunggu; tanggalnya langsung tersedia lagi.
- **Penanda Terlambat** untuk peminjaman yang lewat tanggal kembali tetapi belum dikembalikan, lengkap dengan
  filter dan hitungannya di dashboard admin.
- **Pencarian dan paginasi**: tabel pengajuan dicari dan dibagi per halaman di server; tabel aset di browser.
- **Kategori aset dari dropdown** berisi kategori yang sudah ada, dengan pilihan menambah kategori baru.

---

## Keputusan desain

Ringkasan di bawah; penjelasan lengkap, tabel aturan bisnis, dan batasan ada di [`docs/DESIGN.md`](docs/DESIGN.md).

**Status "sedang dipinjam" diturunkan, bukan disimpan.** Kolom `status` pada aset hanya berisi
ketersediaan yang diatur admin (`AVAILABLE` / `UNAVAILABLE`, misalnya saat aset diperbaiki).
"Sedang dipinjam" dihitung dari peminjaman berstatus Disetujui yang tanggal pinjamnya sudah tiba
dan belum dikembalikan. Kalau disimpan, aset yang disetujui untuk bulan depan akan tampil "dipinjam"
hari ini, dan statusnya bisa tidak sinkron setiap kali ada persetujuan atau pengembalian.

**Aturan bentrok tanggal.** Dua rentang dianggap bentrok bila `pinjamA ≤ kembaliB` dan
`kembaliA ≥ pinjamB` (kedua ujung inklusif). Konsekuensinya, tanggal kembali satu peminjaman
tidak boleh sama dengan tanggal pinjam peminjaman berikutnya, karena pada hari itu aset belum
tentu sudah kembali. Pengajuan berstatus **Menunggu** ikut dihitung, agar dua karyawan tidak
mengantre di slot yang sama dan admin tidak terjebak harus menolak salah satunya. Saat admin
menyetujui, bentrok dicek ulang terhadap peminjaman lain yang sudah Disetujui, dan pengajuan yang
periodenya sudah lewat tidak bisa disetujui.

**Konkurensi.** Pengecekan bentrok dan penyimpanan berjalan dalam satu transaksi dengan
`SELECT ... FOR UPDATE` pada baris aset. `LoanConcurrencyTest` mengirim 8 pengajuan serentak
untuk rentang yang sama dan memastikan tepat satu yang lolos. Tanpa penguncian, kedelapannya lolos.

**Perpindahan status dijaga di entity.** Transisi `Menunggu → Disetujui → Dikembalikan` dan
`Menunggu → Ditolak` hanya lewat method domain `LoanRequest`. Transisi lain ditolak dengan 409.

**Aset dengan riwayat tidak bisa dihapus.** Menghapusnya akan merusak riwayat pengajuan karyawan.
Admin diarahkan mengubah statusnya menjadi Tidak Tersedia.

**Keamanan login.** Password di-hash dengan BCrypt. Pesan galat sama untuk username tak dikenal
maupun password salah. Lima kali gagal dalam 15 menit mengunci kombinasi username + IP selama
15 menit (HTTP 429). Dikunci per IP agar orang lain tidak bisa sengaja mengunci akun admin.

**Respons API seragam.** Semua endpoint mengembalikan `{ success, data, message, errors }`.
Kode status dibedakan: 400 validasi, 401 belum login, 403 role tidak sesuai, 404 tidak ada,
409 melanggar aturan bisnis, 429 terlalu banyak percobaan login.

---

## API

| Method | Endpoint | Role | Keterangan |
|---|---|---|---|
| POST | `/api/auth/login` | publik | Login, mengembalikan token + profil |
| POST | `/api/auth/logout` | login | Mencabut token |
| GET | `/api/auth/me` | login | Profil user aktif |
| GET | `/api/assets` | ADMIN | Semua aset |
| POST | `/api/assets` | ADMIN | Tambah aset |
| PUT | `/api/assets/{id}` | ADMIN | Ubah aset |
| DELETE | `/api/assets/{id}` | ADMIN | Hapus aset (409 bila punya riwayat) |
| GET | `/api/assets/available` | USER, ADMIN | Aset yang bisa diajukan |
| GET | `/api/assets/{id}/bookings` | USER, ADMIN | Rentang tanggal terpakai (tanpa identitas peminjam) |
| GET | `/api/loans?status=&q=&page=&size=` | ADMIN | Pengajuan berhalaman. `status`: `ALL`, nama status, atau `OVERDUE`; `q` mencari peminjam, aset, keperluan |
| GET | `/api/loans/summary` | ADMIN | Jumlah pengajuan per status, termasuk yang terlambat |
| GET | `/api/loans/my` | USER | Riwayat milik sendiri |
| POST | `/api/loans` | USER | Ajukan peminjaman |
| PATCH | `/api/loans/{id}/approve` | ADMIN | Setujui, body `{ "note": "..." }` opsional |
| PATCH | `/api/loans/{id}/reject` | ADMIN | Tolak, body `{ "note": "..." }` wajib |
| PATCH | `/api/loans/{id}/return` | ADMIN | Tandai dikembalikan |
| PATCH | `/api/loans/{id}/cancel` | USER | Batalkan pengajuan milik sendiri yang masih menunggu |

Contoh:

```bash
TOKEN=$(curl -s -X POST localhost:8080/api/auth/login -H 'Content-Type: application/json' \
  -d '{"username":"budi","password":"user123"}' | sed 's/.*"token":"\([^"]*\)".*/\1/')

curl -X POST localhost:8080/api/loans -H "Authorization: Bearer $TOKEN" -H 'Content-Type: application/json' \
  -d '{"assetId":1,"borrowDate":"2026-12-20","returnDate":"2026-12-22","purpose":"Presentasi klien"}'
```

---

## Struktur proyek

```
backend/src/main/java/com/assetloan/
├── auth/        login, JWT, logout (pencabutan token), pembatas percobaan login
├── asset/       entity, repository, service, controller aset
├── loan/        entity + state machine, aturan bisnis peminjaman, controller
├── user/        entity dan repository user
├── common/      amplop ApiResponse, exception, penanganan galat global
└── config/      keamanan, properti, jam (zona Asia/Jakarta), data seed
backend/src/main/resources/db/migration/   skema database (Flyway)

frontend/src/
├── api/         klien Axios (token, auto-logout saat 401) dan daftar endpoint
├── auth/        context sesi, penjaga rute per role
├── components/  modal, field form, badge status, toast, layout
├── features/    admin/ dan user/: tabel dan pop-up per halaman
├── lib/         skema validasi Zod, utilitas tanggal, hook pemuatan data
├── pages/       LoginPage, AdminPage, UserPage
└── styles/      stylesheet per bagian (tombol, tabel, form, pop-up, …); index.css mengatur urutannya
```

**Backend dikelompokkan per fitur, bukan per layer.** Alih-alih folder `controller/`, `service/`,
`repository/`, dan `entity/` yang masing-masing berisi semua fitur, setiap fitur (`asset`, `loan`, `auth`)
menyimpan controller, service, repository, entity, dan DTO-nya dalam satu package. Mengubah satu fitur
cukup membuka satu folder, dan kelas yang hanya dipakai di dalam fitur itu tidak perlu dibuat publik ke
seluruh aplikasi. Layer tetap terpisah di dalam setiap fitur: controller hanya memetakan HTTP, aturan
bisnis berada di service dan entity, dan akses data di repository. Kode yang dipakai bersama ada di
`common/` dan `config/`.

Service ditulis sebagai satu kelas tanpa pasangan interface `…ServiceImpl`, karena setiap service hanya
punya satu implementasi; test unit tetap bisa memalsukan dependensinya dengan Mockito.

Di frontend, test diletakkan di samping file yang diujinya (`Modal.jsx` dan `Modal.test.jsx`), sedangkan
test end-to-end ada di `frontend/e2e/`.

---

## Batasan dan pengembangan lanjutan

- **Denylist token dan penguncian login disimpan di memori.** Cukup untuk satu instance lokal, tetapi
  hilang saat restart. Untuk lebih dari satu instance, pindahkan ke Redis atau tabel database.
- **Role dibaca dari token selama masa berlakunya (8 jam).** Belum ada fitur ubah role; bila ditambah,
  cocokkan role dengan database pada setiap request atau perpendek masa berlaku token.
- **Token disimpan di `localStorage`** agar sesi bertahan saat halaman di-refresh. Alternatif yang lebih
  tahan XSS adalah cookie `httpOnly` dengan proteksi CSRF.
- **Tabel aset dicari dan dibagi per halaman di browser**, karena jumlah aset kantor terbatas dan daftar
  lengkapnya dipakai untuk dropdown kategori. Bila inventaris tumbuh besar, pindahkan ke server seperti
  tabel pengajuan.
- **Penanda Terlambat dihitung saat data dibaca**, belum ada pengingat otomatis ke peminjam.
- Belum ada: notifikasi email dan log audit perubahan aset.
