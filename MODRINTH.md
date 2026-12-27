# Weather Regulator — для выкладки на Modrinth / CurseForge

---

# ЧАСТЬ 1. Поля формы (не часть описания)

| Поле | Значение |
|---|---|
| **Name** | Weather Regulator |
| **Slug** | `weather-regulator` |
| **Summary** | Server-friendly weather frequency & duration regulator with presets, live sliders, coupled thunderstorms, per-dimension overrides, and /weatherreg commands. |
| **Type / Loaders** | Mod / Fabric, Quilt, Forge, NeoForge |
| **Game versions** | 1.21–26.4.1 |
| **Client side** | **Optional** (Needed only for Singleplayer / LAN or the optional in-game config GUI) |
| **Server side** | **Required** (Server-only on multiplayer; vanilla clients join freely) |
| **License** | MIT |
| **Categories** | Game Mechanics, Utility, Management |

**Зависимости:**
- **Обязательные:** Нет (0 сторонних библиотек — **Fabric API не требуется**).
- **Опциональные (клиент):** Cloth Config, Mod Menu (при отсутствии работает встроенный ванильный экран настроек).
- Для **Quilt** подходят сборки `-fabric.jar`.

**Ссылки:** Source code — `https://github.com/Mixaold/WeatherRegulator`, Issue tracker — `https://github.com/Mixaold/WeatherRegulator/issues`.

---
---

# ЧАСТЬ 2. Описание (English)

## Weather Regulator

Make rain and thunderstorms as rare (or as stormy) as your server or modpack deserves — with an intuitive regulator instead of raw tick math.

### Why this mod?

In vanilla Minecraft, rain falls every **10 minutes to 2.5 hours** (average 80 minutes). Simply multiplying vanilla's independent rain and thunder timers breaks thunderstorms because the two timers stop overlapping.

**Weather Regulator** gives you:
* **Smart default (`Very Rare` — 5x):** Rain every **50m – 12h 30m** (avg ~6h 40m), lasting **8m – 17m**, with a **20%** chance of thunderstorm.
* **8 Instant Presets + Custom:** `never`, `extremely_rare`, `very_rare`, `rare`, `uncommon`, `vanilla`, `frequent`, `stormy`, `custom`.
* **Coupled Thunderstorms:** Rolls a clean percentage chance whenever rain starts so thunderstorms stay natural even when weather is 10x rarer (or switch to `independent` / `disabled`).
* **Two Timing Modes:** Intuitive multipliers (`0.05x–100x`) OR exact wall-clock minute bounds (`minClearMinutes` / `maxClearMinutes`).
* **In-Game Server Regulator (`/weatherreg` & `/wreg`):** Check live weather countdowns, switch presets, adjust rarity/duration/ranges, re-roll timers, and hot-reload config on a live server. Uses fallback translations so vanilla clients never see raw translation keys.
* **Live-Preview Config GUI:** Mod Menu + Cloth Config sliders show the exact human-readable interval as you drag, with a pure-vanilla fallback GUI if Cloth Config isn't installed.
* **Existing-World Friendly:** Automatically extends short leftover vanilla clear timers when dropped onto an existing server.
* **Per-Dimension Overrides & Public API:** Configure modded dimensions (e.g. Twilight Forest) independently or integrate season mods via `WeatherRegulatorApi`.

### Client vs Server

* **Dedicated Server only (recommended for multiplayer):** Drop the `.jar` into the server's `mods/` folder. Vanilla clients join without installing anything.
* **Singleplayer / LAN:** Drop the `.jar` into your client's `mods/` folder — edit settings live via Mod Menu or `/weatherreg`.

Fabric · Quilt · Forge · NeoForge · Minecraft 1.21–26.4.1 · **Zero hard dependencies (no Fabric API required)**

MIT — use it, fork it, include it in any modpack.

---
---

# ЧАСТЬ 3. Описание (Русский)

## Weather Regulator — удобный регулятор погоды

Делайте дождь и грозы настолько редкими (или частыми), насколько нужно вашему серверу или сборке — без ручного пересчёта тиков.

### Главные возможности

* **Готовый пресет по умолчанию (`Очень редко` — 5x):** дождь раз в **50 мин – 12ч 30м** (в среднем ~6ч 40м), длится **8–17 мин**, шанс грозы **20%**.
* **8 готовых пресетов + ручной режим:** `never` (всегда ясно), `extremely_rare` (10x), `very_rare` (5x), `rare` (3x), `uncommon` (2x), `vanilla` (1x), `frequent` (0.5x), `stormy` (0.25x), `custom`.
* **Связанные грозы (Coupled):** в ванилле таймеры дождя и грозы независимы, из-за чего при редкой погоде грозы почти пропадают. В Weather Regulator при каждом начале дождя честно бросается заданный `%` шанса грозы (также доступны режимы `independent` и `disabled`).
* **Два режима настройки:** удобный **множитель редкости** (`0.05x–100x`) или **точные минуты** (`min`/`max`).
* **Регулятор прямо на сервере (`/weatherreg` и `/wreg`):** статус с таймером до следующего дождя, смена пресетов, множителей, диапазонов в минутах, переброс текущего таймера (`/weatherreg apply`) и перезагрузка конфига без рестарта (`/weatherreg reload`).
* **Удобный GUI на клиенте:** в Mod Menu + Cloth Config ползунки сразу в реальном времени показывают интервал (например, `5.00x (50m - 12h 30m)`), а без Cloth Config открывается встроенный ванильный экран настроек.
* **Готов к существующим мирам:** при установке на уже запущенный сервер автоматически продлевает старый короткий ванильный таймер ясной погоды.
* **Масштабируемость:** отдельные правила по измерениям (`dimensionOverrides` — например, для Twilight Forest) и открытый Java API (`WeatherRegulatorApi`) для интеграции с модами на сезоны.

### Клиент и сервер

* **Только на сервер (мультиплеер):** достаточно положить `.jar` в `mods/` сервера — ванильные клиенты заходят свободно.
* **Одиночная игра / LAN:** положите `.jar` в `mods/` клиента — настраивайте через Mod Menu или `/weatherreg`.

Fabric · Quilt · Forge · NeoForge · Minecraft 1.21–26.4.1 · **Без обязательных зависимостей (Fabric API не требуется)**

Лицензия MIT — пользуйтесь, форкайте, добавляйте в сборки.
