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

**Ссылки в форме:**
- Source code: `https://github.com/Mixaold/WeatherRegulator`
- Issue tracker: `https://github.com/Mixaold/WeatherRegulator/issues`
- Donation: Lava.top (`https://app.lava.top/en/mixaold1337?tabId=donate`) через «Other»

---
---

# ЧАСТЬ 2. Описание (English)

**Make rain & thunderstorms as rare (or as frequent) as your server or modpack deserves** — server-only compatible, zero hard dependencies (no Fabric API required), works out of the box on **Very Rare (5x)**.

### Quick Start — Main Commands (`/weatherreg` or `/wreg`, OP level 2)

* `/weatherreg status` — see current weather, active preset, and exact countdown until the next rain
* `/weatherreg preset very_rare` — instant presets: `never`, `extremely_rare` (10x), `very_rare` (5x), `rare` (3x), `uncommon` (2x), `vanilla` (1x), `frequent`, `stormy`
* `/weatherreg rarity 8` — make rain 8× rarer (any multiplier `0.05`–`100.0`)
* `/weatherreg duration 0.75` — scale how long rain & thunder last (`0.05`–`10.0`)
* `/weatherreg range 120 360` — set exact real-world clear interval in minutes (e.g., 2h–6h)
* `/weatherreg thunder coupled 20` — 20% of rains become thunderstorms (or `independent` / `disabled`)
* `/weatherreg sleep keep` *(or `reset`)* — choose whether sleeping through rain clears weather
* `/weatherreg apply` *(or `reroll`)* — immediately re-roll the active weather timer on a running server
* `/weatherreg reload` — hot-reload `config/weatherregulator.json` without restarting

*Prefer a visual regulator? Open **Mod Menu → Weather Regulator** (Cloth Config live-preview sliders, plus a built-in vanilla screen fallback if Cloth Config is absent).*

### Why this mod?

In vanilla Minecraft, rain falls every **10 minutes to 2.5 hours** (average 80 minutes). Simply multiplying vanilla's independent rain and thunder timers breaks thunderstorms because the two timers stop overlapping.

**Weather Regulator** solves this:
* **Smart default (`Very Rare` — 5x):** Rain every **50m – 12h 30m** (avg ~6h 40m), lasting **8m 30s – 17m**, with a **20%** chance of thunderstorm.
* **Coupled Thunderstorms:** Rolls a clean percentage chance whenever rain starts so thunderstorms stay natural even when weather is 10x rarer (or switch to `independent` / `disabled`).
* **Existing-World Friendly:** Automatically extends short leftover vanilla clear timers when dropped onto an existing server.
* **Per-Dimension Overrides & Public API:** Configure modded dimensions (e.g. Twilight Forest) independently in `config/weatherregulator.json` or integrate season mods via `WeatherRegulatorApi`.

### Presets

| Preset | Clear Interval (Vanilla: 10m – 2h 30m) | Rain Duration | Thunder |
| --- | --- | --- | --- |
| `never` | Always clear | Disabled | Disabled |
| `extremely_rare` | 1h 40m – 25h (avg 13h 20m) | 7m 30s – 15m | Coupled 20% |
| `very_rare` *(default)* | 50m – 12h 30m (avg 6h 40m) | 8m 30s – 17m | Coupled 20% |
| `rare` | 30m – 7h 30m (avg 4h) | 10m – 20m | Coupled 20% |
| `uncommon` | 20m – 5h (avg 2h 40m) | 10m – 20m | Coupled 20% |
| `vanilla` | 10m – 2h 30m (avg 1h 20m) | 10m – 20m | Independent 1x |
| `frequent` | 5m – 1h 15m (avg 40m) | 12m 30s – 25m | Coupled 30% |
| `stormy` | 2m 30s – 37m 30s (avg 20m) | 15m – 30m | Coupled 50% |

### Client vs Server

* **Dedicated Server only (recommended for multiplayer):** Drop the `.jar` into the server's `mods/` folder. Vanilla clients join without installing anything.
* **Singleplayer / LAN:** Drop the `.jar` into your client's `mods/` folder — edit settings live via Mod Menu or `/weatherreg`.

Fabric · Quilt · Forge · NeoForge · Minecraft 1.21–26.4.1 · **Zero hard dependencies (no Fabric API required)**

**Support / Donate:** [Lava.top](https://app.lava.top/en/mixaold1337?tabId=donate) · MIT License

---
---

# ЧАСТЬ 3. Описание (Русский)

## Weather Regulator — удобный регулятор погоды

Делайте дождь и грозы настолько редкими (или частыми), насколько нужно вашему серверу или сборке — без ручного пересчёта тиков и без установки мода на клиент.

### Быстрый старт — главные команды (`/weatherreg` или `/wreg`, OP 2)

* `/weatherreg status` — показать текущую погоду, пресет и точный таймер до следующего дождя
* `/weatherreg preset very_rare` — быстрые пресеты: `never`, `extremely_rare` (10x), `very_rare` (5x), `rare` (3x), `uncommon` (2x), `vanilla` (1x), `frequent`, `stormy`
* `/weatherreg rarity 8` — сделать дождь в 8 раз реже (любой множитель `0.05`–`100`)
* `/weatherreg range 120 360` — задать точный интервал ясной погоды в минутах (например, 2–6 часов)
* `/weatherreg thunder coupled 20` — 20% дождей станут грозами (или `independent` / `disabled`)
* `/weatherreg apply` — сразу перебросить текущий таймер погоды на работающем сервере
* `/weatherreg reload` — перезагрузить `config/weatherregulator.json` без рестарта

Поддержать автора: [Lava.top](https://app.lava.top/en/mixaold1337?tabId=donate) · Лицензия MIT
