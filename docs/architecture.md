# Architecture

Native Android Java, minSdk 26, SQLiteOpenHelper. No external runtime dependencies or INTERNET permission. Android automatic backup is disabled. User explicitly exports CSV via Storage Access Framework; exported files are not encrypted.

Event model: stable local integer id, UTC epoch milliseconds, type, numeric values a/b/c, text note. Store raw observations, not medical interpretations. The initial prototype uses a configurable fixed local day boundary; wake-to-sleep sessions will replace it with an optional explicit session model. Days are computed using local calendar dates, not subtraction of fixed 24-hour durations.

Medication entries log user-entered name/dose only. No prescription, dose suggestion or automated titration. Future reminders must distinguish planned and actual doses.

The application must never label a correlation as causation, suggest a medication change, or replace urgent medical care. No real user health data belongs in issues, fixtures or logs.
