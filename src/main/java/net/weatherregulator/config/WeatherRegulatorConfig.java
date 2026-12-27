package net.weatherregulator.config;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import net.weatherregulator.core.WeatherScheduleCalculator;

import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Versioned, human-readable JSON configuration for Weather Regulator.
 *
 * <p>Safe to edit by hand, via in-game {@code /weatherreg} commands, or through Mod Menu / Cloth
 * Config. Missing sections are backfilled on load and out-of-range values are clamped so a typo
 * can never break a server or cause integer overflow in weather timers.
 */
public final class WeatherRegulatorConfig {
	public static final int CURRENT_VERSION = 1;
	public static final String FILE_NAME = "weatherregulator.json";

	public static final double MIN_CLEAR_MULTIPLIER = 0.05;
	public static final double MAX_CLEAR_MULTIPLIER = 100.0;
	public static final double MIN_DURATION_MULTIPLIER = 0.05;
	public static final double MAX_DURATION_MULTIPLIER = 10.0;
	public static final int MIN_INTERVAL_MINUTES = 1;
	public static final int MAX_CLEAR_MINUTES = 14400; // 10 real-life days
	public static final int MAX_DURATION_MINUTES = 720; // 12 real-life hours

	private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
	private static volatile WeatherRegulatorConfig instance = createDefault();
	private static volatile Path configPath;

	public int configVersion = CURRENT_VERSION;
	public boolean enabled = true;
	public WeatherPreset preset = WeatherPreset.VERY_RARE;
	public TimingMode timingMode = TimingMode.MULTIPLIER;
	public RainSettings rain = new RainSettings();
	public ThunderSettings thunder = new ThunderSettings();
	public RuleSettings rules = new RuleSettings();
	public Map<String, DimensionOverride> dimensionOverrides = new LinkedHashMap<>();
	public boolean debugLogging = false;

	public static final class RainSettings {
		public boolean enabled = true;
		public double clearDelayMultiplier = WeatherPreset.VERY_RARE.clearDelayMultiplier();
		public double durationMultiplier = WeatherPreset.VERY_RARE.rainDurationMultiplier();
		public int minClearMinutes = 50;
		public int maxClearMinutes = 750;
		public int minDurationMinutes = 8;
		public int maxDurationMinutes = 17;
	}

	public static final class ThunderSettings {
		public ThunderMode mode = WeatherPreset.VERY_RARE.thunderMode();
		public double chanceDuringRain = WeatherPreset.VERY_RARE.thunderChanceDuringRain();
		public double delayMultiplier = WeatherPreset.VERY_RARE.thunderDelayMultiplier();
		public double durationMultiplier = WeatherPreset.VERY_RARE.thunderDurationMultiplier();
		public int minDelayMinutes = 50;
		public int maxDelayMinutes = 750;
		public int minDurationMinutes = 3;
		public int maxDurationMinutes = 11;
	}

	public static final class RuleSettings {
		/** Applies configured ranges when running {@code /weather clear|rain|thunder} without an explicit duration. */
		public boolean applyToWeatherCommand = true;
		/** Vanilla behavior: sleeping through rain clears the storm and starts a new clear countdown. */
		public boolean clearWeatherOnSleep = true;
		/** Immediately adjusts the active clear timer when settings change via command or singleplayer GUI. */
		public boolean autoRescaleOnChange = true;
		/** On an existing world, extends a leftover vanilla clear timer if it is shorter than the new minimum. */
		public boolean extendShortClearTimerOnLoad = true;
	}

	/**
	 * Optional per-dimension override (e.g., {@code "minecraft:overworld"} or
	 * {@code "twilightforest:twilight_forest"}). Any {@code null} field inherits from the global config.
	 */
	public static final class DimensionOverride {
		public Boolean enabled;
		public WeatherPreset preset;
		public TimingMode timingMode;
		public Boolean rainEnabled;
		public Double clearDelayMultiplier;
		public Double rainDurationMultiplier;
		public Integer minClearMinutes;
		public Integer maxClearMinutes;
		public Integer minRainDurationMinutes;
		public Integer maxRainDurationMinutes;
		public ThunderMode thunderMode;
		public Double thunderChanceDuringRain;
		public Double thunderDelayMultiplier;
		public Double thunderDurationMultiplier;
		public Integer minThunderDelayMinutes;
		public Integer maxThunderDelayMinutes;
		public Integer minThunderDurationMinutes;
		public Integer maxThunderDurationMinutes;
		public Boolean clearWeatherOnSleep;
	}

	public static WeatherRegulatorConfig createDefault() {
		WeatherRegulatorConfig cfg = new WeatherRegulatorConfig();
		cfg.applyPreset(WeatherPreset.VERY_RARE);
		return cfg;
	}

	public static WeatherRegulatorConfig get() {
		return instance;
	}

	public static void setForTesting(WeatherRegulatorConfig config) {
		config.fillMissingSections();
		config.clampToUsableRanges();
		instance = config;
	}

	public static void init(Path configDir) {
		configPath = configDir.resolve(FILE_NAME);
		load(configPath);
	}

	public static boolean reload() {
		Path path = configPath;
		if (path == null) {
			return false;
		}
		return load(path);
	}

	public static boolean load(Path path) {
		try {
			if (Files.exists(path)) {
				try (Reader reader = Files.newBufferedReader(path, StandardCharsets.UTF_8)) {
					WeatherRegulatorConfig loaded = GSON.fromJson(reader, WeatherRegulatorConfig.class);
					if (loaded != null) {
						loaded.migrate();
						loaded.fillMissingSections();
						loaded.clampToUsableRanges();
						loaded.markCustomIfDeviates();
						instance = loaded;
					}
				}
			} else {
				instance = createDefault();
			}
			save(path);
			return true;
		} catch (Exception e) {
			return false;
		}
	}

	public static void resetDefaults() {
		instance = createDefault();
		save();
	}

	public static boolean save() {
		Path path = configPath;
		if (path == null) {
			return false;
		}
		try {
			save(path);
			return true;
		} catch (IOException e) {
			return false;
		}
	}

	public static void save(Path path) throws IOException {
		WeatherRegulatorConfig current = instance;
		current.fillMissingSections();
		current.clampToUsableRanges();
		Path parent = path.getParent();
		if (parent != null) {
			Files.createDirectories(parent);
		}
		try (Writer writer = Files.newBufferedWriter(path, StandardCharsets.UTF_8)) {
			GSON.toJson(current, writer);
		}
	}

	/**
	 * Applies a named preset to this config, syncing both multipliers and the mirror minute hints.
	 */
	public void applyPreset(WeatherPreset target) {
		if (target == null) {
			return;
		}
		fillMissingSections();
		this.preset = target;
		if (target == WeatherPreset.CUSTOM) {
			clampToUsableRanges();
			return;
		}
		this.timingMode = TimingMode.MULTIPLIER;
		this.rain.enabled = target.rainEnabled();
		this.rain.clearDelayMultiplier = target.clearDelayMultiplier();
		this.rain.durationMultiplier = target.rainDurationMultiplier();
		this.thunder.mode = target.thunderMode();
		this.thunder.chanceDuringRain = target.thunderChanceDuringRain();
		this.thunder.delayMultiplier = target.thunderDelayMultiplier();
		this.thunder.durationMultiplier = target.thunderDurationMultiplier();
		syncMinuteHintsFromMultipliers();
		clampToUsableRanges();
	}

	/** Updates the minute-range fields to match current multipliers so switching modes is seamless. */
	public void syncMinuteHintsFromMultipliers() {
		fillMissingSections();
		this.rain.minClearMinutes = clampInt(
				(int) Math.round(WeatherScheduleCalculator.VANILLA_MIN_RAIN_DELAY_MIN * this.rain.clearDelayMultiplier),
				MIN_INTERVAL_MINUTES, MAX_CLEAR_MINUTES);
		this.rain.maxClearMinutes = clampInt(
				(int) Math.round(WeatherScheduleCalculator.VANILLA_MAX_RAIN_DELAY_MIN * this.rain.clearDelayMultiplier),
				this.rain.minClearMinutes, MAX_CLEAR_MINUTES);
		this.rain.minDurationMinutes = clampInt(
				(int) Math.round(WeatherScheduleCalculator.VANILLA_MIN_RAIN_DURATION_MIN * this.rain.durationMultiplier),
				MIN_INTERVAL_MINUTES, MAX_DURATION_MINUTES);
		this.rain.maxDurationMinutes = clampInt(
				(int) Math.round(WeatherScheduleCalculator.VANILLA_MAX_RAIN_DURATION_MIN * this.rain.durationMultiplier),
				this.rain.minDurationMinutes, MAX_DURATION_MINUTES);
		this.thunder.minDelayMinutes = clampInt(
				(int) Math.round(WeatherScheduleCalculator.VANILLA_MIN_THUNDER_DELAY_MIN * this.thunder.delayMultiplier),
				MIN_INTERVAL_MINUTES, MAX_CLEAR_MINUTES);
		this.thunder.maxDelayMinutes = clampInt(
				(int) Math.round(WeatherScheduleCalculator.VANILLA_MAX_THUNDER_DELAY_MIN * this.thunder.delayMultiplier),
				this.thunder.minDelayMinutes, MAX_CLEAR_MINUTES);
		this.thunder.minDurationMinutes = clampInt(
				(int) Math.round(WeatherScheduleCalculator.VANILLA_MIN_THUNDER_DURATION_MIN * this.thunder.durationMultiplier),
				MIN_INTERVAL_MINUTES, MAX_DURATION_MINUTES);
		this.thunder.maxDurationMinutes = clampInt(
				(int) Math.round(WeatherScheduleCalculator.VANILLA_MAX_THUNDER_DURATION_MIN * this.thunder.durationMultiplier),
				this.thunder.minDurationMinutes, MAX_DURATION_MINUTES);
	}

	/**
	 * Marks the config as {@link WeatherPreset#CUSTOM} when edited manually outside a preset.
	 */
	public void markCustomIfDeviates() {
		if (this.preset == null || this.preset == WeatherPreset.CUSTOM) {
			this.preset = WeatherPreset.CUSTOM;
			return;
		}
		if (this.timingMode != TimingMode.MULTIPLIER) {
			this.preset = WeatherPreset.CUSTOM;
			return;
		}
		WeatherPreset p = this.preset;
		boolean matches = this.rain.enabled == p.rainEnabled()
				&& approxEqual(this.rain.clearDelayMultiplier, p.clearDelayMultiplier())
				&& approxEqual(this.rain.durationMultiplier, p.rainDurationMultiplier())
				&& this.thunder.mode == p.thunderMode()
				&& approxEqual(this.thunder.chanceDuringRain, p.thunderChanceDuringRain())
				&& approxEqual(this.thunder.delayMultiplier, p.thunderDelayMultiplier())
				&& approxEqual(this.thunder.durationMultiplier, p.thunderDurationMultiplier());
		if (!matches) {
			this.preset = WeatherPreset.CUSTOM;
		}
	}

	private void migrate() {
		if (this.configVersion < CURRENT_VERSION) {
			this.configVersion = CURRENT_VERSION;
		}
	}

	public void fillMissingSections() {
		if (this.preset == null) {
			this.preset = WeatherPreset.VERY_RARE;
		}
		if (this.timingMode == null) {
			this.timingMode = TimingMode.MULTIPLIER;
		}
		if (this.rain == null) {
			this.rain = new RainSettings();
		}
		if (this.thunder == null) {
			this.thunder = new ThunderSettings();
		}
		if (this.thunder.mode == null) {
			this.thunder.mode = ThunderMode.COUPLED;
		}
		if (this.rules == null) {
			this.rules = new RuleSettings();
		}
		if (this.dimensionOverrides == null) {
			this.dimensionOverrides = new LinkedHashMap<>();
		}
	}

	public void clampToUsableRanges() {
		this.configVersion = CURRENT_VERSION;
		this.rain.clearDelayMultiplier = clampDouble(this.rain.clearDelayMultiplier, MIN_CLEAR_MULTIPLIER, MAX_CLEAR_MULTIPLIER, 5.0);
		this.rain.durationMultiplier = clampDouble(this.rain.durationMultiplier, MIN_DURATION_MULTIPLIER, MAX_DURATION_MULTIPLIER, 1.0);
		this.rain.minClearMinutes = clampInt(this.rain.minClearMinutes, MIN_INTERVAL_MINUTES, MAX_CLEAR_MINUTES);
		this.rain.maxClearMinutes = clampInt(this.rain.maxClearMinutes, this.rain.minClearMinutes, MAX_CLEAR_MINUTES);
		this.rain.minDurationMinutes = clampInt(this.rain.minDurationMinutes, MIN_INTERVAL_MINUTES, MAX_DURATION_MINUTES);
		this.rain.maxDurationMinutes = clampInt(this.rain.maxDurationMinutes, this.rain.minDurationMinutes, MAX_DURATION_MINUTES);

		this.thunder.chanceDuringRain = clampDouble(this.thunder.chanceDuringRain, 0.0, 1.0, 0.20);
		this.thunder.delayMultiplier = clampDouble(this.thunder.delayMultiplier, MIN_CLEAR_MULTIPLIER, MAX_CLEAR_MULTIPLIER, 5.0);
		this.thunder.durationMultiplier = clampDouble(this.thunder.durationMultiplier, MIN_DURATION_MULTIPLIER, MAX_DURATION_MULTIPLIER, 1.0);
		this.thunder.minDelayMinutes = clampInt(this.thunder.minDelayMinutes, MIN_INTERVAL_MINUTES, MAX_CLEAR_MINUTES);
		this.thunder.maxDelayMinutes = clampInt(this.thunder.maxDelayMinutes, this.thunder.minDelayMinutes, MAX_CLEAR_MINUTES);
		this.thunder.minDurationMinutes = clampInt(this.thunder.minDurationMinutes, MIN_INTERVAL_MINUTES, MAX_DURATION_MINUTES);
		this.thunder.maxDurationMinutes = clampInt(this.thunder.maxDurationMinutes, this.thunder.minDurationMinutes, MAX_DURATION_MINUTES);

		for (DimensionOverride override : this.dimensionOverrides.values()) {
			if (override == null) {
				continue;
			}
			if (override.clearDelayMultiplier != null) {
				override.clearDelayMultiplier = clampDouble(override.clearDelayMultiplier, MIN_CLEAR_MULTIPLIER, MAX_CLEAR_MULTIPLIER, 5.0);
			}
			if (override.rainDurationMultiplier != null) {
				override.rainDurationMultiplier = clampDouble(override.rainDurationMultiplier, MIN_DURATION_MULTIPLIER, MAX_DURATION_MULTIPLIER, 1.0);
			}
			if (override.thunderChanceDuringRain != null) {
				override.thunderChanceDuringRain = clampDouble(override.thunderChanceDuringRain, 0.0, 1.0, 0.20);
			}
			if (override.thunderDelayMultiplier != null) {
				override.thunderDelayMultiplier = clampDouble(override.thunderDelayMultiplier, MIN_CLEAR_MULTIPLIER, MAX_CLEAR_MULTIPLIER, 5.0);
			}
			if (override.thunderDurationMultiplier != null) {
				override.thunderDurationMultiplier = clampDouble(override.thunderDurationMultiplier, MIN_DURATION_MULTIPLIER, MAX_DURATION_MULTIPLIER, 1.0);
			}
			if (override.minClearMinutes != null) {
				override.minClearMinutes = clampInt(override.minClearMinutes, MIN_INTERVAL_MINUTES, MAX_CLEAR_MINUTES);
			}
			if (override.maxClearMinutes != null) {
				int floor = override.minClearMinutes != null ? override.minClearMinutes : MIN_INTERVAL_MINUTES;
				override.maxClearMinutes = clampInt(override.maxClearMinutes, floor, MAX_CLEAR_MINUTES);
			}
			if (override.minRainDurationMinutes != null) {
				override.minRainDurationMinutes = clampInt(override.minRainDurationMinutes, MIN_INTERVAL_MINUTES, MAX_DURATION_MINUTES);
			}
			if (override.maxRainDurationMinutes != null) {
				int floor = override.minRainDurationMinutes != null ? override.minRainDurationMinutes : MIN_INTERVAL_MINUTES;
				override.maxRainDurationMinutes = clampInt(override.maxRainDurationMinutes, floor, MAX_DURATION_MINUTES);
			}
			if (override.minThunderDelayMinutes != null) {
				override.minThunderDelayMinutes = clampInt(override.minThunderDelayMinutes, MIN_INTERVAL_MINUTES, MAX_CLEAR_MINUTES);
			}
			if (override.maxThunderDelayMinutes != null) {
				int floor = override.minThunderDelayMinutes != null ? override.minThunderDelayMinutes : MIN_INTERVAL_MINUTES;
				override.maxThunderDelayMinutes = clampInt(override.maxThunderDelayMinutes, floor, MAX_CLEAR_MINUTES);
			}
			if (override.minThunderDurationMinutes != null) {
				override.minThunderDurationMinutes = clampInt(override.minThunderDurationMinutes, MIN_INTERVAL_MINUTES, MAX_DURATION_MINUTES);
			}
			if (override.maxThunderDurationMinutes != null) {
				int floor = override.minThunderDurationMinutes != null ? override.minThunderDurationMinutes : MIN_INTERVAL_MINUTES;
				override.maxThunderDurationMinutes = clampInt(override.maxThunderDurationMinutes, floor, MAX_DURATION_MINUTES);
			}
		}
	}

	private static boolean approxEqual(double a, double b) {
		return Math.abs(a - b) < 1e-4;
	}

	public static double clampDouble(double value, double min, double max, double fallback) {
		if (!Double.isFinite(value)) {
			return fallback;
		}
		return Math.max(min, Math.min(max, value));
	}

	public static int clampInt(int value, int min, int max) {
		return Math.max(min, Math.min(max, value));
	}
}
