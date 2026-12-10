# Performance Summary

Dataset: 50.005 inspections, 45.070 berstatus `SUBMITTED`.

| Endpoint | Median sebelum | Median sesudah | Perubahan |
|---|---:|---:|---:|
| `GET /api/v1/inspections?status=SUBMITTED&limit=20&page=1` | 16,53 ms | 9,34 ms | -43,5% |
| `GET /api/v1/inspections?status=SUBMITTED&limit=20&page=2000` | 17,05 ms | 9,63 ms | -43,5% |

Raw run dan `EXPLAIN (ANALYZE, BUFFERS)` tersedia pada:

- `docs/perf-before.txt`
- `docs/perf-after.txt`

## Keputusan

`idx_inspections_submitted_updated_id` adalah partial B-tree index:

```sql
CREATE INDEX idx_inspections_submitted_updated_id
    ON inspections (updated_at DESC, id DESC)
    WHERE status = 'SUBMITTED';
```

Urutan key sesuai filter dan urutan stabil E5. Sebelum index PostgreSQL melakukan sequential scan lalu sort; page 2000 memakai external merge sort ke disk. Sesudah index PostgreSQL memakai index scan tanpa sort (`0,022 ms` DB page 1; `3,971 ms` DB page 2000).

Trade-off: insert baru berstatus `SUBMITTED`, serta update status menuju/keluar dari `SUBMITTED`, harus memelihara index. Index partial tidak membantu filter status selain `SUBMITTED`; ini sengaja karena benchmark dan seed memiliki mayoritas query target tersebut.
