# SUBMISSION

Salin ke root repository dengan nama `SUBMISSION.md`, lalu isi semua bagian.
Jawab jujur dan ringkas. Bagian yang tidak sempat dikerjakan boleh ditandai
"Tidak", dan itu tidak mengurangi nilai bila alasannya jelas.

| Item | Isi |
|---|---|
| Nama kandidat | Rizqika Ibnu K |
| URL repository | https://github.com/riz081/asl |
| Tag final | `v1.0-submission` |
| Tanggal selesai | 10 Desember 2026 |
| Total jam kerja (perkiraan jujur) | ±9 jam 15 menit |

## 1. Cara verifikasi

Ubah perintah di bawah bila berbeda dari yang Anda siapkan.

| Langkah | Perintah / URL |
|---|---|
| Backend + database | `docker compose up --build` (http://localhost:8080) |
| OpenAPI | `http://localhost:8080/q/openapi` |
| Health | `http://localhost:8080/q/health` |
| Tes backend | `cd backend && ./mvnw test` |
| Seed data 50.000 inspeksi | `python3 scripts/seed_via_api.py --count 50000` |
| Frontend | `cd frontend && npm install && npm run dev` |

## 2. Status fitur

Isi Status dengan **Selesai**, **Sebagian**, atau **Tidak**.
Beri catatan singkat bila Sebagian/Tidak.

| Item | Status | Catatan |
|---|---|---|
| E1 GET /api/v1/vehicles (20 kendaraan dari migrasi) | Selesai | |
| E2 POST /api/v1/inspections | Selesai | |
| E3 PUT /api/v1/inspections/{id} | Selesai | |
| E4 GET /api/v1/inspections/{id} | Selesai | |
| E5 GET /api/v1/inspections | Selesai | Filter, pagination, urut stabil. |
| E6 POST /api/v1/inspections/{id}/transition | Selesai | |
| E7 POST /api/v1/inspections/sync | Selesai | Transaksi per item. |
| E8 GET /api/v1/inspections/{id}/audit | Selesai | MongoDB, urut waktu naik. |
| R1 point_code, condition, dan vehicle_id valid | Selesai | |
| R2 tanpa kunci, titik ENGINE wajib NOT_INSPECTABLE | Selesai | |
| R3 NOT_INSPECTABLE wajib note, MAJOR_DAMAGE wajib foto | Selesai | |
| R4 transisi status sah (selain itu 409) | Selesai | |
| R5 SUBMITTED hanya bila 14 titik terisi | Selesai | |
| R6 hanya DRAFT/RECHECK yang bisa diubah, version basi ditolak (409) | Selesai | |
| R7 audit log tercatat di MongoDB | Selesai | |
| S1 sync: client_id baru, CREATED | Selesai | |
| S2 sync: kirim ulang batch sama, DUPLICATE | Selesai | |
| S3 sync: base_version sesuai, UPDATED | Selesai | |
| S4 sync: data basi atau APPROVED, CONFLICT | Selesai | |
| S5 sync: satu item invalid, item lain tetap diproses | Selesai | |
| Health check memeriksa PostgreSQL dan MongoDB | Selesai | |
| Migrasi database dan index | Selesai | Flyway V1-V3. |
| Tes otomatis (minimal 4) | Selesai | 4 integration tests. |
| Frontend: halaman form inspeksi | Selesai | `/inspections/new`, `/inspections/:id`. |
| Bonus (maksimal 1, sebutkan yang dikerjakan) | Selesai | B4 GitHub Actions CI. |

## 3. Performa (sebelum dan sesudah)

Gunakan data seed 50.000 inspeksi. Ukur "sebelum" **sebelum** Anda menambah
index selain primary key/unique, lalu commit index sebagai commit terpisah
dengan awalan `perf:`. Cantumkan ringkasan `EXPLAIN (ANALYZE)` (tidak perlu
seluruh output).

| Query / endpoint | Sebelum (ms) | Sesudah (ms) | Perubahan | Ringkasan EXPLAIN |
|---|---|---|---|---|
| `GET /inspections?status=SUBMITTED&limit=20&page=1` | 16,53 | 9,34 | -43,5% | Seq scan + top-N sort → partial index scan; DB 8,113 ms → 0,022 ms. |
| `GET /inspections?status=SUBMITTED&limit=20&page=2000` | 17,05 | 9,63 | -43,5% | Seq scan + external merge sort → partial index scan; DB 14,973 ms → 3,971 ms. |

## 4. Refleksi (maksimal 3 kalimat per jawaban)

**Q1.** Bagian mana dari implementasi Anda yang paling berisiko, dan mengapa?

Sinkronisasi offline paling berisiko karena idempotensi, konflik versi, urutan evaluasi, dan transaksi per item harus konsisten. Selain itu audit MongoDB best-effort setelah commit PostgreSQL bisa tertinggal bila MongoDB gagal sementara; kegagalan tersebut saat ini hanya dicatat ke log.

**Q2.** Jika Anda punya satu hari tambahan, apa yang Anda perbaiki lebih dulu?

Saya akan menambah outbox PostgreSQL dan worker retry agar audit MongoDB eventual-consistent tetapi dapat dipulihkan. Saya juga akan mengganti cek version read-then-write dengan update atomik bersyarat untuk menutup race condition PUT/sync bersamaan.

## 5. Asumsi dan keputusan di luar kontrak

- Audit sync `CONFLICT` dan `REJECTED` ikut dicatat; `REJECTED` baru memakai `inspection_id: null` dan `client_id` di `meta`.
- E5 memakai `updated_at DESC, id DESC` untuk paginasi stabil.
- E3 mengganti semua items; E5 mengembalikan ringkasan tanpa `items[]`.
- Detail lengkap: `docs/ASSUMPTIONS.md`.

## 6. Belum dikerjakan atau diketahui bermasalah (beserta alasan)

- Tidak ada yang diketahui belum dikerjakan pada fitur wajib.
- Test integration membutuhkan PostgreSQL dan MongoDB dari `docker compose up` berjalan lebih dulu.
- Bonus B4: workflow `.github/workflows/ci.yml` tersedia dan valid, tetapi belum bisa dieksekusi pada akun GitHub pribadi karena account billing lock (GitHub Actions dinonaktifkan). Perintah setara (`./mvnw test` dan `npm run build`) lulus lokal.

## 7. Deklarasi AI (ringkas; detail lengkap di README.md)

- Tools yang dipakai: OpenCode AI coding agent.
- Bagian yang dibantu AI: bootstrap, backend, sync/audit, benchmark, test, frontend, dan dokumentasi.
- Bagian yang ditulis sendiri: keputusan scope/asumsi, review, verifikasi manual, dan pengelolaan Git oleh kandidat.
- Satu contoh saat hasil AI salah atau berlebihan, dan bagaimana Anda menyadarinya: AI memakai `PanacheEntity` dengan `BIGSERIAL`, sehingga Hibernate mencari sequence yang tidak ada. Error startup container menunjukkan mismatch; diperbaiki ke identity columns. Detail di `docs/AI_LOG.md`.
