-- Ditambahkan setelah baseline 50.000 data dicatat di docs/perf-before.txt.
-- Partial index menutup filter status=SUBMITTED dan urutan E5 yang stabil.
CREATE INDEX idx_inspections_submitted_updated_id
    ON inspections (updated_at DESC, id DESC)
    WHERE status = 'SUBMITTED';
