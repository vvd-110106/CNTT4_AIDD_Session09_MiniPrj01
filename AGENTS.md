# PawCare Clinic – Project Rules & Conventions

## 1. Tech Stack & Runtime
- **Backend**: Java 17, Spring Boot 3.3.5 (Gradle), Spring Data JPA, MySQL 8 (`pawcare_db`), port `8080`.
- **Frontend**: React 18 + Vite 5, port `5173`, proxy `/api` -> `http://localhost:8080`.
- **System Date (`TODAY`)**: Read from `PAWCARE_TODAY` (`pawcare.today` in `application.properties`), default `"2026-12-20"`. Do not hardcode `LocalDate.now()` in business logic and do not change the default value.

## 2. Code & Naming Conventions
- All new files, classes, fields, methods, endpoints, and MySQL columns must use meaningful English names.
- Package structure under `com.pawcare`:
  - `entity/` – JPA entities & enums (`Stay`, `RescheduleLog`, `KennelType`, `StayStatus`)
  - `repository/` – Spring Data JPA repositories
  - `service/` – Business rules & validation (`StayService`, `ReportService`)
  - `controller/` – Thin REST controllers (`StayController`, `ReportController`)
  - `dto/` – Request/response records
  - `exception/` – `ApiException` and `GlobalExceptionHandler`
  - `config/` – CORS and system clock (`SystemClock`)
- Keep controllers thin: no pricing, capacity, or fee calculations inside controllers.

## 3. API & Validation Invariants
- All error responses must return JSON `{ "error": "<message>" }` with explicit HTTP status codes:
  - `400 Bad Request`: missing/blank required fields, invalid enum/status/loyalty code, non-integer or out-of-range `nights` (`1..30`), invalid calendar date (e.g., `2026-02-31`), past date (`< TODAY`), reschedule to the same check-in date, `PAW10` used on `< 2` nights.
  - `404 Not Found`: stay `id` does not exist.
  - `409 Conflict`: state transition violation (cancel/reschedule/complete on non-`BOOKED` stay), capacity full (`>= 4` `BOOKED` stays for the same date and kennel type), reschedule limit reached (`>= 2`), or rescheduling a stay whose check-in date is already in the past (`< TODAY`).
- Date parsing must use strict ISO-8601 (`uuuu-MM-dd` with `ResolverStyle.STRICT`) plus regex `^\d{4}-\d{2}-\d{2}$`.
- Reject floating-point values for integer fields (`spring.jackson.deserialization.accept-float-as-int=false`).

## 4. Core Domain Rules
- Kennel pricing: `SMALL = 200_000 VND/night`, `LARGE = 250_000 VND/night`.
- Daily capacity: maximum `4` `BOOKED` stays per check-in date **per kennel type** (`SMALL` and `LARGE` counted independently).
- Cancel is soft-state only (`status = CANCELLED`); never delete rows from `stays`.
- Reschedule notice days: `daysBefore = ChronoUnit.DAYS.between(today, oldCheckInDate)`:
  - `daysBefore >= 3` -> `0%` fee
  - `daysBefore` in `{1, 2}` -> `15%` of `totalPrice` (rounded to nearest integer)
  - `daysBefore == 0` -> `30%` of `totalPrice` (rounded to nearest integer)
  - `daysBefore < 0` -> `409 Conflict`
- Loyalty code `PAW10`: only valid when `nights >= 2`; discount = `min(round(totalPrice * 0.10), 100_000)`.
- Completion total: `finalAmount = totalPrice + totalFee - discount`.

## 5. Safety, Git & Verification Rules
- **Never** open, read, log, or commit `pawcare-clinic/.env`.
- **Never** modify `sample-agent.diff`.
- **Never** commit `backend/build/`, `backend/.gradle/`, `frontend/node_modules/`, or `frontend/dist/`.
- Keep the 9 seed records in `database/init.sql` intact so automated/manual grading starts from identical data.
- Verify every feature against a live MySQL + Spring Boot instance and run `npm run build` in `frontend/` before committing final changes.
