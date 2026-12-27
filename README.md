# Weather Regulator

A lightweight, server-friendly Minecraft mod that gives you full, intuitive control over how often rain and thunderstorms happen and how long they last — without requiring clients to install anything.

Built for **Fabric, Quilt, Forge, and NeoForge** across **Minecraft 1.21 – 26.4.1**, with **zero hard dependencies** (no Fabric API required).

---

## Why Weather Regulator?

In vanilla Minecraft, rain starts every **10 minutes to 2.5 hours** (average 80 minutes). On survival servers and cozy modpacks, that quickly feels nonstop.

Most "rare weather" mods simply multiply both the rain and thunder delays independently — which mathematically causes thunderstorms to almost completely vanish (because vanilla only shows thunder when independent rain and thunder timers overlap). **Weather Regulator** solves this with **Coupled Thunderstorms**: when a rare rainstorm begins, a configurable percentage (default **20%**) becomes a real thunderstorm.

---

## Features

- **Out-of-the-box "Very Rare" default (`5x` clear delay):** Rain occurs every **50 min – 12h 30m** (average ~6h 40m), lasts **8m – 17m**, with a **20%** chance of thunderstorm.
- **8 Built-in Presets + Custom Mode:** Switch instantly between `never`, `extremely_rare`, `very_rare`, `rare`, `uncommon`, `vanilla`, `frequent`, `stormy`, and `custom`.
- **Two Timing Modes:**
  - **Multiplier mode:** Scale vanilla intervals with intuitive multipliers (`0.05x` – `100.0x`).
  - **Exact Minutes mode:** Dial exact real-world `[min, max]` minute bounds directly.
- **Coupled, Independent, or Disabled Thunderstorms:** Keep storms meaningful even at 10x rarity, or switch back to vanilla independent timers / disable thunder completely.
- **In-game Server Regulator (`/weatherreg` / `/wreg`):** Check live weather countdowns, switch presets, tweak multipliers or exact ranges, re-roll active timers, and hot-reload config — all with clean localized fallback text so vanilla clients never see raw translation keys.
- **Live-Preview Client GUI (Optional):** Mod Menu + Cloth Config (with sliders that display the exact human-readable interval live as you drag) and a pure-vanilla fallback screen when Cloth Config is not installed.
- **Existing World Ready:** Automatically detects and extends a short leftover vanilla clear timer on existing servers (configurable).
- **Per-Dimension Overrides:** Configure separate weather rules for modded dimensions such as `twilightforest:twilight_forest`.
- **Extensible Public API:** External mods can query or dynamically transform resolved `WeatherProfile` instances via `WeatherRegulatorApi`.

---

## Presets

| Preset | Clear Interval (Vanilla: 10m – 2h 30m) | Rain Duration (Vanilla: 10m – 20m) | Thunder |
| --- | --- | --- | --- |
| `never` | Always clear | Disabled | Disabled |
| `extremely_rare` | 1h 40m – 25h (avg 13h 20m) | 7m 30s – 15m | Coupled 20% |
| `very_rare` *(default)* | 50m – 12h 30m (avg 6h 40m) | 8m 30s – 17m | Coupled 20% |
| `rare` | 30m – 7h 30m (avg 4h) | 10m – 20m | Coupled 20% |
| `uncommon` | 20m – 5h (avg 2h 40m) | 10m – 20m | Coupled 20% |
| `vanilla` | 10m – 2h 30m (avg 1h 20m) | 10m – 20m | Independent 1x |
| `frequent` | 5m – 1h 15m (avg 40m) | 12m 30s – 25m | Coupled 30% |
| `stormy` | 2m 30s – 37m 30s (avg 20m) | 15m – 30m | Coupled 50% |

---

## Commands (OP Level 2)

Alias: `/wreg` works identically to `/weatherreg`.

- `/weatherreg` or `/weatherreg status` — Shows active preset, effective intervals, live weather state, and exact countdown to the next weather change.
- `/weatherreg preset <name>` — Switches preset (`never`, `extremely_rare`, `very_rare`, `rare`, `uncommon`, `vanilla`, `frequent`, `stormy`).
- `/weatherreg rarity <multiplier>` — Sets clear-delay rarity multiplier (`0.05` – `100.0`), e.g. `/weatherreg rarity 8`.
- `/weatherreg duration <multiplier>` — Sets rain/thunder duration multiplier (`0.05` – `10.0`).
- `/weatherreg range <minMinutes> <maxMinutes>` — Switches to Exact Minutes mode for clear time, e.g. `/weatherreg range 120 360`.
- `/weatherreg rainduration <minMinutes> <maxMinutes>` — Sets exact rain duration bounds in minutes.
- `/weatherreg thunder <coupled|independent|disabled> [chancePercent]` — Configures thunderstorm behavior.
- `/weatherreg toggle <on|off>` — Enables or disables the mod at runtime.
- `/weatherreg sleep <reset|keep>` — Controls whether sleeping during rain clears the weather.
- `/weatherreg apply` *(or `reroll`)* — Immediately re-rolls the active dimension's weather timer using the current config.
- `/weatherreg reload` — Reloads `config/weatherregulator.json` from disk without restarting the server.
- `/weatherreg reset` — Resets config back to defaults (`very_rare`).

---

## Configuration (`config/weatherregulator.json`)

```json
{
  "configVersion": 1,
  "enabled": true,
  "preset": "VERY_RARE",
  "timingMode": "MULTIPLIER",
  "rain": {
    "enabled": true,
    "clearDelayMultiplier": 5.0,
    "durationMultiplier": 0.85,
    "minClearMinutes": 50,
    "maxClearMinutes": 750,
    "minDurationMinutes": 8,
    "maxDurationMinutes": 17
  },
  "thunder": {
    "mode": "COUPLED",
    "chanceDuringRain": 0.2,
    "delayMultiplier": 5.0,
    "durationMultiplier": 0.85,
    "minDelayMinutes": 50,
    "maxDelayMinutes": 750,
    "minDurationMinutes": 3,
    "maxDurationMinutes": 11
  },
  "rules": {
    "applyToWeatherCommand": true,
    "clearWeatherOnSleep": true,
    "autoRescaleOnChange": true,
    "extendShortClearTimerOnLoad": true
  },
  "dimensionOverrides": {
    "twilightforest:twilight_forest": {
      "preset": "RARE",
      "thunderChanceDuringRain": 0.35
    }
  },
  "debugLogging": false
}
```

---

## Developer API

Other mods (seasons, calendar, event systems) can inspect or modify resolved weather profiles dynamically:

```java
import net.weatherregulator.api.WeatherRegulatorApi;
import net.weatherregulator.core.WeatherProfile;

// Query resolved profile for a dimension
WeatherProfile overworld = WeatherRegulatorApi.getProfile("minecraft:overworld");

// Register a dynamic modifier (e.g. seasonal multiplier)
WeatherRegulatorApi.registerProfileModifier((dimensionId, base) -> {
    if ("minecraft:overworld".equals(dimensionId) && isDrySeason()) {
        return base.withClearTicks(base.minClearTicks() * 2, base.maxClearTicks() * 2);
    }
    return base;
});
```

---

## Building

This project uses [Stonecutter](https://stonecutter.kikugie.dev/) for multi-version, multi-loader builds:

```bash
# Build & test the active target (26.3-fabric)
./gradlew :26.3-fabric:test :26.3-fabric:dist

# Build all configured Fabric, Forge, and NeoForge targets into dist/
./gradlew chiseledDist
```

## License

MIT — use it, fork it, include it in any modpack or server.
