package net.weatherregulator.client.config;

//? if cloth_config {
import me.shedaniel.clothconfig2.api.ConfigBuilder;
import me.shedaniel.clothconfig2.api.ConfigCategory;
import me.shedaniel.clothconfig2.api.ConfigEntryBuilder;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.weatherregulator.WeatherRegulatorMod;
import net.weatherregulator.api.WeatherRegulatorApi;
import net.weatherregulator.compat.Compat;
import net.weatherregulator.config.ThunderMode;
import net.weatherregulator.config.TimingMode;
import net.weatherregulator.config.WeatherPreset;
import net.weatherregulator.config.WeatherRegulatorConfig;
import net.weatherregulator.core.WeatherProfile;
import net.weatherregulator.core.WeatherScheduleCalculator;

import java.util.Locale;

/**
 * Cloth Config GUI with live human-readable interval previews on the regulator sliders.
 * Loaded ONLY when Cloth Config is present at runtime.
 */
public final class ClothConfigScreenFactory {
	private ClothConfigScreenFactory() {
	}

	public static Screen create(Screen parent) {
		WeatherRegulatorConfig cfg = WeatherRegulatorConfig.get();
		cfg.fillMissingSections();

		// Stage edits in a draft so choosing a preset cleanly overrides stale slider values on save.
		Draft draft = Draft.from(cfg);
		WeatherPreset initialPreset = cfg.preset;

		ConfigBuilder builder = ConfigBuilder.create()
				.setParentScreen(parent)
				.setTitle(title("title"))
				.setSavingRunnable(() -> {
					draft.commitTo(cfg, initialPreset);
					WeatherRegulatorConfig.save();
					Runnable hook = WeatherRegulatorMod.onClientConfigSaved;
					if (hook != null) {
						hook.run();
					}
				});

		ConfigEntryBuilder entry = builder.entryBuilder();

		// --- Tab 1: Regulator (Quick Setup) ---
		ConfigCategory general = builder.getOrCreateCategory(title("category.regulator"));

		WeatherProfile currentProfile = WeatherRegulatorApi.getProfile("minecraft:overworld");
		String liveSummary = !currentProfile.active()
				? "Disabled (vanilla weather)"
				: (!currentProfile.rainEnabled()
						? "Rain disabled (always clear skies)"
						: "Clear: " + WeatherScheduleCalculator.formatRangeSummary(
								currentProfile.minClearTicks(), currentProfile.maxClearTicks())
								+ " | Rain: " + WeatherScheduleCalculator.formatRangeSummary(
								currentProfile.minRainDurationTicks(), currentProfile.maxRainDurationTicks()));
		general.addEntry(entry.startTextDescription(
				Compat.text("weatherregulator.config.summary", "Current schedule: %s", liveSummary)
						.withStyle(ChatFormatting.AQUA))
				.build());

		general.addEntry(entry.startBooleanToggle(title("enabled"), draft.enabled)
				.setDefaultValue(true)
				.setTooltip(tooltip("enabled"))
				.setSaveConsumer(v -> draft.enabled = v)
				.build());

		general.addEntry(entry.startEnumSelector(title("preset"), WeatherPreset.class, draft.preset)
				.setDefaultValue(WeatherPreset.VERY_RARE)
				.setEnumNameProvider(e -> presetName((WeatherPreset) e))
				.setTooltip(tooltip("preset"))
				.setSaveConsumer(v -> draft.preset = v)
				.build());

		general.addEntry(entry.startEnumSelector(title("timingMode"), TimingMode.class, draft.timingMode)
				.setDefaultValue(TimingMode.MULTIPLIER)
				.setEnumNameProvider(e -> Compat.translatable("weatherregulator.timing." + ((TimingMode) e).id()))
				.setTooltip(tooltip("timingMode"))
				.setSaveConsumer(v -> draft.timingMode = v)
				.build());

		general.addEntry(entry.startBooleanToggle(title("rainEnabled"), draft.rainEnabled)
				.setDefaultValue(true)
				.setTooltip(tooltip("rainEnabled"))
				.setSaveConsumer(v -> draft.rainEnabled = v)
				.build());

		// Live-preview regulator slider: 1..100 in 0.25x steps (0.25x to 25.0x)
		int initialClearStep = multiplierToStep(draft.clearDelayMultiplier, 1, 100);
		general.addEntry(entry.startIntSlider(title("clearDelayMultiplier"), initialClearStep, 1, 100)
				.setDefaultValue(multiplierToStep(WeatherPreset.VERY_RARE.clearDelayMultiplier(), 1, 100))
				.setTextGetter(step -> {
					double mult = step * 0.25;
					int minT = WeatherScheduleCalculator.scaleTicks(WeatherScheduleCalculator.VANILLA_MIN_RAIN_DELAY, mult);
					int maxT = WeatherScheduleCalculator.scaleTicks(WeatherScheduleCalculator.VANILLA_MAX_RAIN_DELAY, mult);
					return Compat.literal(String.format(Locale.ROOT, "%.2fx (%s - %s)",
							mult,
							WeatherScheduleCalculator.formatDurationTicks(minT),
							WeatherScheduleCalculator.formatDurationTicks(maxT)));
				})
				.setTooltip(tooltip("clearDelayMultiplier"))
				.setSaveConsumer(step -> {
					if (step != initialClearStep) {
						draft.clearDelayMultiplier = step * 0.25;
					}
				})
				.build());

		// Rain duration slider: 2..80 in 0.05x steps (0.10x to 4.00x)
		int initialDurStep = (int) Math.round(Math.max(2, Math.min(80, draft.rainDurationMultiplier * 20.0)));
		general.addEntry(entry.startIntSlider(title("rainDurationMultiplier"), initialDurStep, 2, 80)
				.setDefaultValue((int) Math.round(WeatherPreset.VERY_RARE.rainDurationMultiplier() * 20.0))
				.setTextGetter(step -> {
					double mult = step * 0.05;
					int minT = WeatherScheduleCalculator.scaleTicks(WeatherScheduleCalculator.VANILLA_MIN_RAIN_DURATION, mult);
					int maxT = WeatherScheduleCalculator.scaleTicks(WeatherScheduleCalculator.VANILLA_MAX_RAIN_DURATION, mult);
					return Compat.literal(String.format(Locale.ROOT, "%.2fx (%s - %s)",
							mult,
							WeatherScheduleCalculator.formatDurationTicks(minT),
							WeatherScheduleCalculator.formatDurationTicks(maxT)));
				})
				.setTooltip(tooltip("rainDurationMultiplier"))
				.setSaveConsumer(step -> {
					if (step != initialDurStep) {
						draft.rainDurationMultiplier = step * 0.05;
					}
				})
				.build());

		// --- Tab 2: Thunderstorms ---
		ConfigCategory thunder = builder.getOrCreateCategory(title("category.thunder"));

		thunder.addEntry(entry.startEnumSelector(title("thunderMode"), ThunderMode.class, draft.thunderMode)
				.setDefaultValue(ThunderMode.COUPLED)
				.setEnumNameProvider(e -> Compat.translatable("weatherregulator.thunder." + ((ThunderMode) e).id()))
				.setTooltip(tooltip("thunderMode"))
				.setSaveConsumer(v -> draft.thunderMode = v)
				.build());

		thunder.addEntry(entry.startIntSlider(title("thunderChance"), (int) Math.round(draft.thunderChance * 100.0), 0, 100)
				.setDefaultValue(20)
				.setTextGetter(pct -> Compat.literal(pct + "%"))
				.setTooltip(tooltip("thunderChance"))
				.setSaveConsumer(pct -> draft.thunderChance = pct / 100.0)
				.build());

		int initialThunderDelayStep = multiplierToStep(draft.thunderDelayMultiplier, 1, 100);
		thunder.addEntry(entry.startIntSlider(title("thunderDelayMultiplier"), initialThunderDelayStep, 1, 100)
				.setDefaultValue(multiplierToStep(WeatherPreset.VERY_RARE.thunderDelayMultiplier(), 1, 100))
				.setTextGetter(step -> {
					double mult = step * 0.25;
					int minT = WeatherScheduleCalculator.scaleTicks(WeatherScheduleCalculator.VANILLA_MIN_THUNDER_DELAY, mult);
					int maxT = WeatherScheduleCalculator.scaleTicks(WeatherScheduleCalculator.VANILLA_MAX_THUNDER_DELAY, mult);
					return Compat.literal(String.format(Locale.ROOT, "%.2fx (%s - %s)",
							mult,
							WeatherScheduleCalculator.formatDurationTicks(minT),
							WeatherScheduleCalculator.formatDurationTicks(maxT)));
				})
				.setTooltip(tooltip("thunderDelayMultiplier"))
				.setSaveConsumer(step -> {
					if (step != initialThunderDelayStep) {
						draft.thunderDelayMultiplier = step * 0.25;
					}
				})
				.build());

		int initialThunderDurStep = (int) Math.round(Math.max(2, Math.min(80, draft.thunderDurationMultiplier * 20.0)));
		thunder.addEntry(entry.startIntSlider(title("thunderDurationMultiplier"), initialThunderDurStep, 2, 80)
				.setDefaultValue((int) Math.round(WeatherPreset.VERY_RARE.thunderDurationMultiplier() * 20.0))
				.setTextGetter(step -> {
					double mult = step * 0.05;
					int minT = WeatherScheduleCalculator.scaleTicks(WeatherScheduleCalculator.VANILLA_MIN_THUNDER_DURATION, mult);
					int maxT = WeatherScheduleCalculator.scaleTicks(WeatherScheduleCalculator.VANILLA_MAX_THUNDER_DURATION, mult);
					return Compat.literal(String.format(Locale.ROOT, "%.2fx (%s - %s)",
							mult,
							WeatherScheduleCalculator.formatDurationTicks(minT),
							WeatherScheduleCalculator.formatDurationTicks(maxT)));
				})
				.setTooltip(tooltip("thunderDurationMultiplier"))
				.setSaveConsumer(step -> {
					if (step != initialThunderDurStep) {
						draft.thunderDurationMultiplier = step * 0.05;
					}
				})
				.build());

		// --- Tab 3: Exact Intervals (Minutes) ---
		ConfigCategory intervals = builder.getOrCreateCategory(title("category.intervals"));
		intervals.addEntry(entry.startTextDescription(
				Compat.translatable("weatherregulator.config.intervals.hint").withStyle(ChatFormatting.GRAY))
				.build());

		intervals.addEntry(entry.startIntField(title("minClearMinutes"), draft.minClearMinutes)
				.setDefaultValue(50)
				.setMin(WeatherRegulatorConfig.MIN_INTERVAL_MINUTES)
				.setMax(WeatherRegulatorConfig.MAX_CLEAR_MINUTES)
				.setSaveConsumer(v -> draft.minClearMinutes = v)
				.build());
		intervals.addEntry(entry.startIntField(title("maxClearMinutes"), draft.maxClearMinutes)
				.setDefaultValue(750)
				.setMin(WeatherRegulatorConfig.MIN_INTERVAL_MINUTES)
				.setMax(WeatherRegulatorConfig.MAX_CLEAR_MINUTES)
				.setSaveConsumer(v -> draft.maxClearMinutes = v)
				.build());
		intervals.addEntry(entry.startIntField(title("minRainDurationMinutes"), draft.minRainDurationMinutes)
				.setDefaultValue(8)
				.setMin(WeatherRegulatorConfig.MIN_INTERVAL_MINUTES)
				.setMax(WeatherRegulatorConfig.MAX_DURATION_MINUTES)
				.setSaveConsumer(v -> draft.minRainDurationMinutes = v)
				.build());
		intervals.addEntry(entry.startIntField(title("maxRainDurationMinutes"), draft.maxRainDurationMinutes)
				.setDefaultValue(17)
				.setMin(WeatherRegulatorConfig.MIN_INTERVAL_MINUTES)
				.setMax(WeatherRegulatorConfig.MAX_DURATION_MINUTES)
				.setSaveConsumer(v -> draft.maxRainDurationMinutes = v)
				.build());
		intervals.addEntry(entry.startIntField(title("minThunderDelayMinutes"), draft.minThunderDelayMinutes)
				.setDefaultValue(50)
				.setMin(WeatherRegulatorConfig.MIN_INTERVAL_MINUTES)
				.setMax(WeatherRegulatorConfig.MAX_CLEAR_MINUTES)
				.setSaveConsumer(v -> draft.minThunderDelayMinutes = v)
				.build());
		intervals.addEntry(entry.startIntField(title("maxThunderDelayMinutes"), draft.maxThunderDelayMinutes)
				.setDefaultValue(750)
				.setMin(WeatherRegulatorConfig.MIN_INTERVAL_MINUTES)
				.setMax(WeatherRegulatorConfig.MAX_CLEAR_MINUTES)
				.setSaveConsumer(v -> draft.maxThunderDelayMinutes = v)
				.build());
		intervals.addEntry(entry.startIntField(title("minThunderDurationMinutes"), draft.minThunderDurationMinutes)
				.setDefaultValue(3)
				.setMin(WeatherRegulatorConfig.MIN_INTERVAL_MINUTES)
				.setMax(WeatherRegulatorConfig.MAX_DURATION_MINUTES)
				.setSaveConsumer(v -> draft.minThunderDurationMinutes = v)
				.build());
		intervals.addEntry(entry.startIntField(title("maxThunderDurationMinutes"), draft.maxThunderDurationMinutes)
				.setDefaultValue(11)
				.setMin(WeatherRegulatorConfig.MIN_INTERVAL_MINUTES)
				.setMax(WeatherRegulatorConfig.MAX_DURATION_MINUTES)
				.setSaveConsumer(v -> draft.maxThunderDurationMinutes = v)
				.build());

		// --- Tab 4: Rules & Server Behavior ---
		ConfigCategory rules = builder.getOrCreateCategory(title("category.rules"));

		rules.addEntry(entry.startBooleanToggle(title("applyToWeatherCommand"), draft.applyToWeatherCommand)
				.setDefaultValue(true)
				.setTooltip(tooltip("applyToWeatherCommand"))
				.setSaveConsumer(v -> draft.applyToWeatherCommand = v)
				.build());

		rules.addEntry(entry.startBooleanToggle(title("clearWeatherOnSleep"), draft.clearWeatherOnSleep)
				.setDefaultValue(true)
				.setTooltip(tooltip("clearWeatherOnSleep"))
				.setSaveConsumer(v -> draft.clearWeatherOnSleep = v)
				.build());

		rules.addEntry(entry.startBooleanToggle(title("autoRescaleOnChange"), draft.autoRescaleOnChange)
				.setDefaultValue(true)
				.setTooltip(tooltip("autoRescaleOnChange"))
				.setSaveConsumer(v -> draft.autoRescaleOnChange = v)
				.build());

		rules.addEntry(entry.startBooleanToggle(title("extendShortClearTimerOnLoad"), draft.extendShortClearTimerOnLoad)
				.setDefaultValue(true)
				.setTooltip(tooltip("extendShortClearTimerOnLoad"))
				.setSaveConsumer(v -> draft.extendShortClearTimerOnLoad = v)
				.build());

		rules.addEntry(entry.startBooleanToggle(title("debugLogging"), draft.debugLogging)
				.setDefaultValue(false)
				.setTooltip(tooltip("debugLogging"))
				.setSaveConsumer(v -> draft.debugLogging = v)
				.build());

		return builder.build();
	}

	private static int multiplierToStep(double multiplier, int minStep, int maxStep) {
		return (int) Math.round(Math.max(minStep, Math.min(maxStep, multiplier * 4.0)));
	}

	private static Component presetName(WeatherPreset preset) {
		return Compat.translatable("weatherregulator.preset." + preset.id());
	}

	private static Component title(String key) {
		return Compat.translatable("weatherregulator.config." + key);
	}

	private static Component[] tooltip(String key) {
		return new Component[] { Compat.translatable("weatherregulator.config." + key + ".tooltip") };
	}

	private static final class Draft {
		boolean enabled;
		WeatherPreset preset;
		TimingMode timingMode;
		boolean rainEnabled;
		double clearDelayMultiplier;
		double rainDurationMultiplier;
		int minClearMinutes;
		int maxClearMinutes;
		int minRainDurationMinutes;
		int maxRainDurationMinutes;
		ThunderMode thunderMode;
		double thunderChance;
		double thunderDelayMultiplier;
		double thunderDurationMultiplier;
		int minThunderDelayMinutes;
		int maxThunderDelayMinutes;
		int minThunderDurationMinutes;
		int maxThunderDurationMinutes;
		boolean applyToWeatherCommand;
		boolean clearWeatherOnSleep;
		boolean autoRescaleOnChange;
		boolean extendShortClearTimerOnLoad;
		boolean debugLogging;

		static Draft from(WeatherRegulatorConfig cfg) {
			Draft d = new Draft();
			d.enabled = cfg.enabled;
			d.preset = cfg.preset;
			d.timingMode = cfg.timingMode;
			d.rainEnabled = cfg.rain.enabled;
			d.clearDelayMultiplier = cfg.rain.clearDelayMultiplier;
			d.rainDurationMultiplier = cfg.rain.durationMultiplier;
			d.minClearMinutes = cfg.rain.minClearMinutes;
			d.maxClearMinutes = cfg.rain.maxClearMinutes;
			d.minRainDurationMinutes = cfg.rain.minDurationMinutes;
			d.maxRainDurationMinutes = cfg.rain.maxDurationMinutes;
			d.thunderMode = cfg.thunder.mode;
			d.thunderChance = cfg.thunder.chanceDuringRain;
			d.thunderDelayMultiplier = cfg.thunder.delayMultiplier;
			d.thunderDurationMultiplier = cfg.thunder.durationMultiplier;
			d.minThunderDelayMinutes = cfg.thunder.minDelayMinutes;
			d.maxThunderDelayMinutes = cfg.thunder.maxDelayMinutes;
			d.minThunderDurationMinutes = cfg.thunder.minDurationMinutes;
			d.maxThunderDurationMinutes = cfg.thunder.maxDurationMinutes;
			d.applyToWeatherCommand = cfg.rules.applyToWeatherCommand;
			d.clearWeatherOnSleep = cfg.rules.clearWeatherOnSleep;
			d.autoRescaleOnChange = cfg.rules.autoRescaleOnChange;
			d.extendShortClearTimerOnLoad = cfg.rules.extendShortClearTimerOnLoad;
			d.debugLogging = cfg.debugLogging;
			return d;
		}

		void commitTo(WeatherRegulatorConfig cfg, WeatherPreset initialPreset) {
			cfg.enabled = this.enabled;
			cfg.rules.applyToWeatherCommand = this.applyToWeatherCommand;
			cfg.rules.clearWeatherOnSleep = this.clearWeatherOnSleep;
			cfg.rules.autoRescaleOnChange = this.autoRescaleOnChange;
			cfg.rules.extendShortClearTimerOnLoad = this.extendShortClearTimerOnLoad;
			cfg.debugLogging = this.debugLogging;

			if (this.preset != initialPreset && this.preset != WeatherPreset.CUSTOM) {
				cfg.applyPreset(this.preset);
				return;
			}

			cfg.timingMode = this.timingMode;
			cfg.rain.enabled = this.rainEnabled;
			cfg.rain.clearDelayMultiplier = this.clearDelayMultiplier;
			cfg.rain.durationMultiplier = this.rainDurationMultiplier;
			cfg.rain.minClearMinutes = this.minClearMinutes;
			cfg.rain.maxClearMinutes = this.maxClearMinutes;
			cfg.rain.minDurationMinutes = this.minRainDurationMinutes;
			cfg.rain.maxDurationMinutes = this.maxRainDurationMinutes;
			cfg.thunder.mode = this.thunderMode;
			cfg.thunder.chanceDuringRain = this.thunderChance;
			cfg.thunder.delayMultiplier = this.thunderDelayMultiplier;
			cfg.thunder.durationMultiplier = this.thunderDurationMultiplier;
			cfg.thunder.minDelayMinutes = this.minThunderDelayMinutes;
			cfg.thunder.maxDelayMinutes = this.maxThunderDelayMinutes;
			cfg.thunder.minDurationMinutes = this.minThunderDurationMinutes;
			cfg.thunder.maxDurationMinutes = this.maxThunderDurationMinutes;
			if (this.timingMode == TimingMode.MULTIPLIER) {
				cfg.syncMinuteHintsFromMultipliers();
			}
			cfg.markCustomIfDeviates();
			cfg.clampToUsableRanges();
		}
	}
}
//? }
