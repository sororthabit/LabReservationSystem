# LabReservationSystem — DB & JDBC Worksheet

- **Branch:** `rana-db` (SQL commit: `492e8f3`)
- **Database Environment:** MySQL 8.0 (`MySQL80` service via CLI; `wampmysqld64` was stopped)
- **Schema & Seed:** Separated into `sql/schema.sql` and idempotent `sql/seed.sql`
- **JDBC Driver:** `lib\mysql-connector-j-26.10.0.jar` with `DB_URL`, `DB_USER`, and `DB_PASSWORD` environment variables

## DbTest Verification Results
- Read resource status (`AVAILABLE`) & list (`HK-001`, `WS-001`): **PASS**
- Create booking (`ID = 5`): **PASS**
- Detect overlapping booking: **PASS**
- Allow consecutive booking: **PASS**
- Reject duplicate booking: **PASS**
- Cleanup test booking (`Test booking deleted.`): **PASS**
