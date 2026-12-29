## More commands and configuration

## Quick Start — Main Commands (`/weatherreg` or `/wreg`, OP level 2)

- `/weatherreg status` — see current weather, active preset, and exact countdown until the next rain
- `/weatherreg preset very_rare` — instant presets: `never`, `extremely_rare` (10x), `very_rare` (5x), `rare` (3x), `uncommon` (2x), `vanilla` (1x), `frequent`, `stormy`
- `/weatherreg rarity 8` — make rain 8× rarer (any multiplier `0.05`–`100.0`)
- `/weatherreg duration 0.75` — scale how long rain & thunder last (`0.05`–`10.0`)
- `/weatherreg range 120 360` — set exact real-world clear interval in minutes (e.g., 2h–6h)
- `/weatherreg thunder coupled 20` — 20% of rains become thunderstorms (or `independent` / `disabled`)
- `/weatherreg sleep keep` *(or `reset`)* — choose whether sleeping through rain clears weather
- `/weatherreg apply` *(or `reroll`)* — immediately re-roll the active weather timer on a running server
- `/weatherreg reload` — hot-reload `config/weatherregulator.json` without restarting
- `/weatherreg toggle off` *(or `on`)* — master switch to pause/resume the mod

*Prefer a visual regulator? Open **Mod Menu → Weather Regulator** (Cloth Config live-preview sliders, plus a pure-vanilla fallback GUI if Cloth Config is not installed).*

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

```java
import net.weatherregulator.api.WeatherRegulatorApi;
import net.weatherregulator.core.WeatherProfile;

WeatherProfile overworld = WeatherRegulatorApi.getProfile("minecraft:overworld");

WeatherRegulatorApi.registerProfileModifier((dimensionId, base) -> {
    if ("minecraft:overworld".equals(dimensionId) && isDrySeason()) {
        return base.withClearTicks(base.minClearTicks() * 2, base.maxClearTicks() * 2);
    }
    return base;
});
```

---

## Building

```bash
./gradlew :26.3-fabric:test :26.3-fabric:dist
./gradlew chiseledDist
```
