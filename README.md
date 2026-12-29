# Weather Regulator

**[v1.0.0 · Download by Minecraft version / Скачать под свою версию](VERSIONS.md)** · [Install](#install) · [Установка](#установка) · [CurseForge](https://www.curseforge.com/minecraft/mc-mods/weather-regulator)

[Русский](#русский)

## About

Choose how often it rains, how long it lasts and how often rain turns into a thunderstorm. The default preset makes clear spells five times as long and gives each rain a **20% chance of thunder**.

Install it on the server or in your singleplayer world. Players joining a server need nothing extra. No Fabric API required.

### Try it in chat

Use operator level 2 or enable commands in singleplayer. You can shorten `/weatherreg` to `/wreg`.

- `/wreg status` shows the current preset and weather timer.
- `/wreg range 120 360` sets clear spells to 2–6 hours.
- `/wreg duration 0.75` shortens rainfall to three quarters of its usual length.
- `/wreg thunder coupled 20` gives each rain a 20% chance of thunder.
- `/wreg preset vanilla` restores the usual weather timings.

For separate rules in different dimensions, edit `config/weatherregulator.json` and run `/wreg reload`.

## Screenshots

| Live Cloth Config Regulator | In-Game Server Commands (`/weatherreg`) |
| :---: | :---: |
| ![Live Cloth Config Regulator](media/gallery/01-config-gui-regulator.png) | ![In-Game Server Commands](media/gallery/02-ingame-commands.png) |

![Presets & Quick Commands Overview](media/gallery/03-presets-overview.png)

---

## Install

[Download one JAR](VERSIONS.md) for your Minecraft version and loader. Put it in `mods`. Quilt uses the Fabric file. **No build for 1.21.11.** On Fabric, open Mod Menu → Weather Regulator for sliders.

---

## Русский

Можно выбрать, как часто идёт дождь, сколько он длится и как часто переходит в грозу. По умолчанию ясная погода держится в пять раз дольше, а шанс грозы при каждом дожде составляет **20%**.

Поставь мод на сервер или в свою одиночную игру. Игрокам на сервере ничего устанавливать не нужно. Fabric API не требуется.

### Команды

На сервере нужны права оператора второго уровня, в одиночной игре — разрешение на команды. Вместо `/weatherreg` можно писать `/wreg`.

- `/wreg status` показывает текущий режим и таймер погоды.
- `/wreg range 120 360` задаёт от 2 до 6 часов ясной погоды между дождями.
- `/wreg duration 0.75` сокращает дождь на четверть.
- `/wreg thunder coupled 20` задаёт шанс грозы в 20% при каждом дожде.
- `/wreg preset vanilla` возвращает обычные интервалы Minecraft.

Для отдельных настроек по измерениям измени `config/weatherregulator.json` и выполни `/wreg reload`.

### Установка

[Выбери один файл](VERSIONS.md) под свою версию Minecraft и загрузчик. Положи его в папку `mods`. Для Quilt бери файл Fabric. **Для 1.21.11 сборки нет.** На Fabric настройки с ползунками доступны в Mod Menu → Weather Regulator.

---

[Commands and configuration / Команды и настройки](REFERENCE.md)

Support / Поддержать · [Lava.top](https://app.lava.top/en/mixaold1337?tabId=donate)

[MIT](LICENSE)

All supported versions share `main`. [Build targets](settings.gradle.kts) · [Version ranges](stonecutter.properties.toml)
