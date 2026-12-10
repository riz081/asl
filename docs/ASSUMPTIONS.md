# Assumptions & Design Decisions Beyond Contract

1. **Audit log on sync `CONFLICT` & `REJECTED` (R7)**:
   - Kontrak menyebut *"setiap hasil sync (selain DUPLICATE)"*.
   - Semua hasil sync selain `DUPLICATE` (`CREATED`, `UPDATED`, `CONFLICT`, `REJECTED`) dicatat di MongoDB. Untuk `REJECTED` pada `client_id` baru, `inspection_id` bernilai `null` dan `client_id` tetap tersimpan di `meta`.
2. **Audit log saat pembuatan inspeksi via E2 (`POST /api/v1/inspections`)**:
   - Dicatat sebagai `CREATED` (`from_status: null`, `to_status: "DRAFT"`) agar riwayat E8 lengkap sejak inspeksi dibuat.
3. **Konsistensi PostgreSQL vs MongoDB**:
   - Tidak menggunakan distributed transaction (2PC). Penulisan audit MongoDB dilakukan **setelah** transaksi PostgreSQL commit (best-effort); bila MongoDB gagal, error di-log tanpa membatalkan perubahan data inspeksi di PostgreSQL.
4. **Payload E5 (`GET /api/v1/inspections`)**:
   - Mengembalikan daftar ringkasan inspeksi **tanpa** array `items[]` (detail `items[]` diambil via E4 `GET /api/v1/inspections/{id}`) untuk efisiensi ukuran payload dan kecepatan query pada 50.000+ data.
5. **Penyimpanan `photo_refs`**:
   - Disimpan sebagai kolom `JSONB` (array string) pada `inspection_items`, bukan tabel relasional terpisah, untuk menghindari join tambahan dan menjaga throughput insert 700.000 item (50.000 × 14).
6. **Duplikat `point_code` dalam satu request `items[]`**:
   - Ditolak dengan HTTP `400` (`field: "items.<POINT_CODE>"`) agar selaras dengan constraint unik `(inspection_id, point_code)`.
7. **Field teks wajib/opsional**:
   - `inspector_name` (E2/E3/E7) dan `actor` (E6) wajib non-blank (`400`). `note` pada E6 bersifat opsional.
8. **Lokasi `checklist.json`**:
   - Salinan tersedia di root repo (`checklist.json`) sesuai struktur submission dan di `backend/src/main/resources/checklist.json` agar langsung terbaca dari classpath saat build container.
9. **Urutan list E5**:
   - Selain `updated_at DESC` yang diwajibkan kontrak, memakai `id DESC` sebagai tie-break agar pagination offset stabil saat beberapa inspeksi memiliki `updated_at` sama.
10. **PUT E3 menggantikan items sepenuhnya**:
   - `items[]` pada payload menjadi seluruh set item baru. Item lama yang tidak dikirim dihapus; saat `has_key` berubah menjadi `false`, validasi R2 hanya berlaku atas item pada payload pengganti.
11. **Actor audit E7**:
   - `actor` memakai `device_id`; bila tidak dikirim/kosong, nilainya `unknown-device`. `meta` menyimpan paling sedikit `client_id`, `result`, serta `server_version`/`server_status` atau errors bila ada.
12. **Transaksi dan audit E7**:
   - Satu item diproses `REQUIRES_NEW`, sehingga kegagalan data satu item tidak membatalkan item lain. PostgreSQL commit lebih dulu, audit MongoDB ditulis best-effort setelahnya.
