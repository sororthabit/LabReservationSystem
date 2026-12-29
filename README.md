# University-Lab-Equipment-Reservation-System
مشروع جافا 2

## Database Setup (MySQL 8.0)

1. Import schema and idempotent seed data (via phpMyAdmin or PowerShell CLI):
   ```powershell
   Get-Content .\sql\schema.sql | & "C:\Program Files\MySQL\MySQL Server 8.0\bin\mysql.exe" -u root -p
   Get-Content .\sql\seed.sql   | & "C:\Program Files\MySQL\MySQL Server 8.0\bin\mysql.exe" -u root -p
$env:DB_URL = "jdbc:mysql://localhost:3306/lab_reservation_system"
$env:DB_USER = "root"
$env:DB_PASSWORD = "<LabPass123!>"
javac -cp ".;lib\*" -d out (Get-ChildItem -Recurse -Filter "*.java" | ForEach-Object FullName)
java -cp "out;lib\*" com.labsystem.db.DbTest
### 2. إنشاء وتعبئة ملف `WORKSHEET.md`
انسخي هذا الأمر والصقيه في PowerShell لإنشاء الملف وتعبئته بنتائج اختباراتك:

```powershell
Set-Content -Path .\WORKSHEET.md -Encoding UTF8 -Value @'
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
