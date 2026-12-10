# Vehicle Inspection Service

Technical test fullstack untuk inspeksi kendaraan offline: backend Quarkus menyimpan data operasional di PostgreSQL, audit append-only di MongoDB, dan form React untuk input inspeksi CAR.

## Arsitektur

```text
React + TypeScript (frontend/) ──HTTP──> Quarkus API (backend/)
                                             ├── PostgreSQL: vehicles, inspections, inspection_items
                                             └── MongoDB: inspection_audits
```

Backend mengikuti layer `resource → service → repository`. Flyway adalah sumber kebenaran skema PostgreSQL. `checklist.json` dimuat sebagai konfigurasi, bukan kolom per titik.

## Menjalankan

### Prasyarat

- Docker Desktop
- Java 21 untuk test backend
- Node.js 20+ untuk frontend
- Python 3 untuk seed

### Backend + database

```bash
docker compose up --build
```

Endpoint wajib:

- API: `http://localhost:8080/api/v1/...`
- Health: `http://localhost:8080/q/health`
- OpenAPI raw YAML: `http://localhost:8080/q/openapi`

`/q/openapi` adalah specification YAML, sehingga browser dapat mengunduh file. Ini bukan halaman Swagger UI.

### Test backend

Jalankan Compose lebih dulu, lalu:

```bash
cd backend
export JAVA_HOME=$(/usr/libexec/java_home -v 21)
export PATH="$JAVA_HOME/bin:$PATH"
./mvnw test
```

Test memakai PostgreSQL dan MongoDB dari Compose. Empat integration test mencakup R2/R3, R4/R6, S2, dan S4.

### Seed dan benchmark

```bash
python3 scripts/seed_via_api.py --count 50000
python3 scripts/measure_list_performance.py --page 1
python3 scripts/measure_list_performance.py --page 2000
```

### Frontend

```bash
cd frontend
cp .env.example .env
npm install
npm run dev
```

Buka `http://localhost:5173/inspections/new`. Atur `VITE_API_URL` bila alamat backend berbeda.

## Keputusan Teknis dan Trade-off

### MongoDB untuk audit

Audit log bersifat append-only dan payload `meta` bisa bervariasi antara `CREATED`, `UPDATED`, `CONFLICT`, dan `REJECTED`. MongoDB menyimpan dokumen kejadian tanpa memaksakan perubahan skema relasional. Trade-off: PostgreSQL dan MongoDB tidak berada dalam satu transaksi atomik; data PostgreSQL commit lebih dulu lalu audit dicoba best-effort dan kegagalan Mongo di-log.

### Idempotensi dan konflik sync

`client_id` memiliki unique constraint dan menjadi idempotency key. Payload dibandingkan order-independent terhadap data server; identik menghasilkan `DUPLICATE` tanpa audit baru. Payload berbeda terhadap `SUBMITTED`/`APPROVED`, atau `base_version` basi, menghasilkan `CONFLICT`; item lain dalam batch tetap diproses melalui transaksi `REQUIRES_NEW` per item.

### Performa E5

Baseline 50.005 inspeksi memakai sequential scan dan sort; page 2000 melakukan external merge sort ke disk. Setelah baseline, partial index berikut ditambahkan:

```sql
CREATE INDEX idx_inspections_submitted_updated_id
    ON inspections (updated_at DESC, id DESC)
    WHERE status = 'SUBMITTED';
```

Median page 1 berubah `16,53 ms → 9,34 ms`; page 2000 `17,05 ms → 9,63 ms`. Trade-off: insert/transition menuju atau keluar dari `SUBMITTED` harus memperbarui index, dan index ini tidak membantu status lain. Bukti lengkap ada di `docs/perf-before.txt`, `docs/perf-after.txt`, dan `docs/PERFORMANCE.md`.

## Asumsi

Asumsi lengkap: [`docs/ASSUMPTIONS.md`](docs/ASSUMPTIONS.md). Contoh: audit sync mencatat semua hasil selain `DUPLICATE`, E5 memakai `id DESC` sebagai tie-break, dan E3 mengganti seluruh `items[]`.

## CI

GitHub Actions (`.github/workflows/ci.yml`) menjalankan test backend terhadap service PostgreSQL/MongoDB serta build frontend pada push/pull request ke `main`. Workflow valid, tetapi belum dieksekusi pada akun pribadi karena account billing lock; perintah setara lulus lokal.

## Deklarasi AI

- **Tools**: OpenCode AI coding agent.
- **Dibantu AI**: bootstrap Quarkus/Docker/Flyway, API backend, sync/audit, benchmark, integration test, frontend, dan dokumentasi.
- **Kontribusi kandidat**: memilih lokasi repo dan asumsi audit, memilih desain imperative/JSONB, meninjau keputusan logika, menjalankan verifikasi manual, mengelola commit/push, dan mengonfirmasi trade-off.
- **Contoh koreksi AI**: AI semula memakai `PanacheEntity` dengan migrasi `BIGSERIAL`; Hibernate mencari sequence dan app gagal start. Error dari log container mengarahkan perbaikan ke `GenerationType.IDENTITY` dan PostgreSQL identity columns. Koreksi lain tercatat jujur di [`docs/AI_LOG.md`](docs/AI_LOG.md).
