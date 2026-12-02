# iCan — I Can / Я могу

Offline-first Android companion for personal health and habits. Track smoking, caffeine, sleep, blood pressure, pulse, medication and symptoms without an account or cloud.

## Русский

iCan — личный дневник здоровья и привычек. Цель — сделать регулярное наблюдение простым, без осуждения, навязчивой мотивации и медицинских назначений.

- Быстрая регистрация сигарет и кофе, время последнего события.
- Давление и пульс, сон, самочувствие, мигрень и приём лекарств.
- День пользователя с настраиваемой границей (не обязательно полночь).
- Статистика потребления и затрат, журнал и экспорт.
- Приватность: локальная SQLite, без телеметрии; интернет только для проверки и загрузки обновлений.
- План: виджеты, напоминания, настраиваемые схемы, графики и опциональный self-host.

Приложение не является медицинским устройством и не назначает лечение. Не меняйте лекарства по данным приложения без медицинской оценки.

## Development

Native Android (Java, SQLite, API 26+). JDK 17, Android SDK 35, Gradle 8.9.
Run `gradle :app:assembleDebug` to build a debug APK; GitHub Actions also builds it.
See [ROADMAP.md](ROADMAP.md) and [docs/architecture.md](docs/architecture.md).

Status: alpha, not a medical product. Do not rely on it for urgent care or critical medication reminders. Android may delay reminders. Release APKs must be signed with a persistent key kept outside the repository.
License: Apache-2.0.

## 0.2 alpha
Large quick buttons, daily medication schedules, repeated reminders, selectable home widgets and notification actions, QS tiles, GitHub updater and CSV import into an empty journal. Each medication entry represents one daily schedule; multiple times require separate schedules. The installer requires Android confirmation. Export from 0.1 before uninstalling: the original CI debug key differs from the persistent release key.

## 0.3 alpha
Enable/disable built-in tracking templates, create custom food and water actions, arrange tiles by dragging in edit mode, choose half/full row width. Existing journal and medication schedules are preserved. Each enabled action can be assigned to a home widget or notification action; measurements open a short input dialog. Blood glucose is in mmol/L, weight in kg, water in ml. Hiding medication buttons does not disable reminders.

## 0.4 alpha — charts and motivation
Native Canvas charts (no new dependencies) with 7/30/90-day ranges and tracker filter: daily logged counts/volumes and raw measurement trends, upper/lower BP, pulse, medication logs. Financial settings: optional brand, pack price and size, currency, baseline and target. Costs are estimates using the current price; savings are computed automatically for finished days since smoking tracking began; no entries means zero cigarettes. The current unfinished day is excluded from savings, and projections are labelled. Existing journal and settings are preserved.

## 0.5 alpha — UI/UX
Native redesign: rounded tappable cards with category palettes, thirds/halves/full widths preserving previous widths, light/dark theme and compact density. Labeled navigation, nested settings, date-grouped journal with search/filter and paging, event editing (scheduled medication dates remain fixed), charts with integer count axes, missing-day gaps and touch inspection, comparison using aligned date ranges and separate value axes. Optional savings goal based on finished tracking days. No new runtime libraries. Real-device visual testing pending.

### 0.7 — Android home screen widgets

Dedicated cigarette counter (1×1), sleep input (1×1), blood pressure/pulse input (2×1), and individually configured medication widgets (1×1). Medication state is red before marking and green afterwards, with idempotent logging. Counters follow the configured day boundary; medication follows the existing calendar-day schedule. Widgets refresh after journal changes and around day boundaries (exact alarms when allowed, periodic fallback otherwise). The legacy configurable widget is preserved.
