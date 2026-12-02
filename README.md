# iCan — I Can / Я могу

Offline-first Android companion for personal health and habits. Track smoking, caffeine, sleep, blood pressure, pulse, medication and symptoms without an account or cloud.

## Русский

iCan — личный дневник здоровья и привычек. Цель — сделать регулярное наблюдение простым, без осуждения, навязчивой мотивации и медицинских назначений.

- Быстрая регистрация сигарет и кофе, время последнего события.
- Давление и пульс, сон, самочувствие, мигрень и приём лекарств.
- День пользователя с настраиваемой границей (не обязательно полночь).
- Статистика потребления и затрат, журнал и экспорт.
- Приватность: локальная SQLite, без разрешения INTERNET, без телеметрии.
- План: виджеты, напоминания, настраиваемые схемы, графики и опциональный self-host.

Приложение не является медицинским устройством и не назначает лечение. Не меняйте лекарства по данным приложения без медицинской оценки.

## Development

Native Android (Java, SQLite, API 26+). JDK 17, Android SDK 35, Gradle 8.9.
Run `gradle :app:assembleDebug` to build a debug APK; GitHub Actions also builds it.
See [ROADMAP.md](ROADMAP.md) and [docs/architecture.md](docs/architecture.md).

Status: initial prototype, not a medical product. Do not rely on it for urgent care or critical medication reminders.
License: Apache-2.0.
