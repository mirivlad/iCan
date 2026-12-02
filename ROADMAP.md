# Дорожная карта iCan

## 0.1 — Локальный MVP
- [x] Базовый Android-проект и SQLite.
- [x] Быстрые события: сигарета, кофе, давление/пульс, лекарство, сон, самочувствие, мигрень.
- [x] Журнал, удаление ошибочных событий с подтверждением.
- [x] Настраиваемая граница дня, базовое количество сигарет и цена.
- [x] Статистика за семь дней, затраты, CSV через системный диалог.
- [ ] Проверка APK на реальном телефоне и доступности интерфейса.
- [ ] Локализация EN и RU (начальная версия RU).
- [ ] Редактирование времени и событий, импорт резервных копий.

## 0.2 — Быстрый ввод и жизненный цикл
- [x] Настраиваемые виджеты +1 сигарета / +1 кофе / лекарства, плитки Quick Settings, действия в шторке. Удаление ошибочного ввода через журнал.
- [ ] Сутки от пробуждения до следующего основного сна, ручное начало/конец и дневной сон отдельно.
- [ ] Графики с индивидуальными шкалами; интервал между сигаретами; статистика дома/работа.
- [ ] Индивидуальные цели постепенного сокращения, без медицинских рекомендаций.

## 0.3 — Лекарства
- [x] Пользовательские препараты, ежедневное расписание, повторные напоминания.
- [ ] Курсы с изменяемыми дозами.
- [x] Отметка фактического приёма и повторные уведомления без советов компенсировать пропуск.
- [ ] История пропущенных приёмов.
- [ ] Перенос расписания, перезагрузка, разрешения Android, тесты доставки уведомлений.
- [ ] Учёт мигреней, триггеров и приёма препаратов по необходимости.

## 0.4 — Аналитика и приватность
- [ ] Сопоставление событий на одной шкале (без утверждений о причинности).
- [ ] Экспорт CSV/JSON, импорт, зашифрованные резервные копии.
- [ ] Локализация, доступность, темы, автоматические инструментальные тесты.
- [x] Постоянная подпись APK, проверка и загрузка обновлений.
- [ ] Подготовка F-Droid.

## 0.5+ — Опциональная синхронизация
- [ ] Self-host API и Docker, явное включение, аутентификация, шифрование транспорта, конфликтоустойчивый обмен.
- [ ] Веб-интерфейс и экспорт для анализа только с согласия пользователя.
- [ ] Не отправлять медицинские данные сторонним сервисам по умолчанию.

## Критерии готовности MVP
APK устанавливается, события сохраняются после перезапуска, граница суток корректна, экспорт открывается, ошибочную запись можно удалить. Нет сетевого доступа и предзаполненных персональных данных. CI проходит. Проверки на телефоне обязательны перед стабильным релизом.

## 0.3.0 alpha — configurable tracking
- [x] Built-in templates, individual toggles, food and water presets with custom names/icons/amounts.
- [x] Blood glucose, weight, standalone pulse, water and food; reuse journal/CSV.
- [x] Drag reorder and half/full-width dashboard tiles; persisted layout.
- [x] All enabled templates available in configurable home widgets and notification actions.
- [ ] Real device checks: drag/drop, widget measurement input, layout at different font sizes, update migration.
- [ ] Independent charts and target settings for every tracker; richer backup of settings.

## 0.4.0 alpha — analytics
- [x] Native Canvas charts for all enabled tracking categories; 7/30/90 days and tracker filter.
- [x] Smoking profile, pack-based pricing, daily target, confirmed-day cumulative savings and monthly/yearly projections.
- [ ] Historical cigarette price profiles and multi-brand consumption; optional savings goals.
- [ ] Real device charts and upgrade verification.

## 0.5.0 alpha — interface redesign
- [x] Category tiles, 1/3, 1/2, full width, compact mode, light/dark themes, labeled vector navigation.
- [x] Journal grouping, search/filter, pagination and editing.
- [x] Nested settings, chart axis corrections, missing-data handling, inspection on tap, side-by-side time-range comparison (stacked plots).
- [x] Savings goal based on confirmed past days.
- [ ] Real-device visual and accessibility checks, true multi-series overlay with independent axes, full settings backup.
