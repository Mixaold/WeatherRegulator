package net.weatherregulator.core;

import net.weatherregulator.api.WeatherProfileModifier;
import net.weatherregulator.api.WeatherRegulatorApi;
import net.weatherregulator.config.ThunderMode;
import net.weatherregulator.config.TimingMode;
import net.weatherregulator.config.WeatherPreset;
import net.weatherregulator.config.WeatherRegulatorConfig;

import java.util.List;
import java.util.function.DoubleSupplier;
import java.util.function.IntUnaryOperator;

/**
 * Pure, Minecraft-independent weather scheduling mathematics, profile resolution, and formatting.
 *
 * <p>Kept completely free of Minecraft classes so every edge case (overflow bounds, presets,
 * dimension overrides, coupled thunder probability, timer rescaling) is covered by fast JUnit tests.
 */
public final class WeatherScheduleCalculator {
	public static final int TICKS_PER_SECOND = 20;
	public static final int TICKS_PER_MINUTE = 1200;
	public static final int TICKS_PER_HOUR = 72000;
	public static final int TICKS_PER_MC_DAY = 24000;

	// Vanilla ServerLevel UniformInt bounds (consistent across 1.16-26.4)
	public static final int VANILLA_MIN_RAIN_DELAY = 12_000;       // 10 min
	public static final int VANILLA_MAX_RAIN_DELAY = 180_000;      // 150 min (2h 30m)
	public static final int VANILLA_MIN_RAIN_DURATION = 12_000;    // 10 min
	public static final int VANILLA_MAX_RAIN_DURATION = 24_000;    // 20 min
	public static final int VANILLA_MIN_THUNDER_DELAY = 12_000;    // 10 min
	public static final int VANILLA_MAX_THUNDER_DELAY = 180_000;   // 150 min
	public static final int VANILLA_MIN_THUNDER_DURATION = 3_600;  // 3 min
	public static final int VANILLA_MAX_THUNDER_DURATION = 15_600; // 13 min

	public static final int VANILLA_MIN_RAIN_DELAY_MIN = VANILLA_MIN_RAIN_DELAY / TICKS_PER_MINUTE;
	public static final int VANILLA_MAX_RAIN_DELAY_MIN = VANILLA_MAX_RAIN_DELAY / TICKS_PER_MINUTE;
	public static final int VANILLA_MIN_RAIN_DURATION_MIN = VANILLA_MIN_RAIN_DURATION / TICKS_PER_MINUTE;
	public static final int VANILLA_MAX_RAIN_DURATION_MIN = VANILLA_MAX_RAIN_DURATION / TICKS_PER_MINUTE;
	public static final int VANILLA_MIN_THUNDER_DELAY_MIN = VANILLA_MIN_THUNDER_DELAY / TICKS_PER_MINUTE;
	public static final int VANILLA_MAX_THUNDER_DELAY_MIN = VANILLA_MAX_THUNDER_DELAY / TICKS_PER_MINUTE;
	public static final int VANILLA_MIN_THUNDER_DURATION_MIN = VANILLA_MIN_THUNDER_DURATION / TICKS_PER_MINUTE;
	public static final int VANILLA_MAX_THUNDER_DURATION_MIN = VANILLA_MAX_THUNDER_DURATION / TICKS_PER_MINUTE;

	/** Safe ceiling well below Integer.MAX_VALUE (~1.58 real-life years of ticks). */
	public static final int MAX_SAFE_TICKS = 1_000_000_000;
	public static final int MIN_SAFE_TICKS = 200; // 10 seconds minimum to prevent rapid flicker

	private WeatherScheduleCalculator() {
	}

	/**
	 * Resolves the effective {@link WeatherProfile} for the given dimension, merging global config,
	 * optional per-dimension override, and any external {@link WeatherProfileModifier} hooks.
	 */
	public static WeatherProfile resolveProfile(WeatherRegulatorConfig config, String dimensionId) {
		config.fillMissingSections();
		WeatherRegulatorConfig.DimensionOverride override = (dimensionId != null && config.dimensionOverrides != null)
				? config.dimensionOverrides.get(dimensionId)
				: null;
		boolean hasOverride = override != null;

		boolean active = override != null && override.enabled != null ? override.enabled : config.enabled;
		WeatherPreset preset = override != null && override.preset != null ? override.preset : config.preset;
		TimingMode timingMode = override != null && override.timingMode != null ? override.timingMode : config.timingMode;

		// If the dimension override selects a non-custom preset, start from that preset's base values
		boolean rainEnabled = config.rain.enabled;
		double clearMult = config.rain.clearDelayMultiplier;
		double rainDurMult = config.rain.durationMultiplier;
		ThunderMode thunderMode = config.thunder.mode;
		double thunderChance = config.thunder.chanceDuringRain;
		double thunderDelayMult = config.thunder.delayMultiplier;
		double thunderDurMult = config.thunder.durationMultiplier;

		if (override != null && override.preset != null && override.preset != WeatherPreset.CUSTOM) {
			WeatherPreset p = override.preset;
			rainEnabled = p.rainEnabled();
			clearMult = p.clearDelayMultiplier();
			rainDurMult = p.rainDurationMultiplier();
			thunderMode = p.thunderMode();
			thunderChance = p.thunderChanceDuringRain();
			thunderDelayMult = p.thunderDelayMultiplier();
			thunderDurMult = p.thunderDurationMultiplier();
			if (override.timingMode == null) {
				timingMode = TimingMode.MULTIPLIER;
			}
		}

		// Layer any explicit per-dimension scalar overrides on top
		int minClearMin = config.rain.minClearMinutes;
		int maxClearMin = config.rain.maxClearMinutes;
		int minRainDurMin = config.rain.minDurationMinutes;
		int maxRainDurMin = config.rain.maxDurationMinutes;
		int minThunderDelayMin = config.thunder.minDelayMinutes;
		int maxThunderDelayMin = config.thunder.maxDelayMinutes;
		int minThunderDurMin = config.thunder.minDurationMinutes;
		int maxThunderDurMin = config.thunder.maxDurationMinutes;
		boolean clearOnSleep = config.rules.clearWeatherOnSleep;

		if (override != null) {
			if (override.rainEnabled != null) rainEnabled = override.rainEnabled;
			if (override.clearDelayMultiplier != null) clearMult = override.clearDelayMultiplier;
			if (override.rainDurationMultiplier != null) rainDurMult = override.rainDurationMultiplier;
			if (override.minClearMinutes != null) minClearMin = override.minClearMinutes;
			if (override.maxClearMinutes != null) maxClearMin = override.maxClearMinutes;
			if (override.minRainDurationMinutes != null) minRainDurMin = override.minRainDurationMinutes;
			if (override.maxRainDurationMinutes != null) maxRainDurMin = override.maxRainDurationMinutes;
			if (override.thunderMode != null) thunderMode = override.thunderMode;
			if (override.thunderChanceDuringRain != null) thunderChance = override.thunderChanceDuringRain;
			if (override.thunderDelayMultiplier != null) thunderDelayMult = override.thunderDelayMultiplier;
			if (override.thunderDurationMultiplier != null) thunderDurMult = override.thunderDurationMultiplier;
			if (override.minThunderDelayMinutes != null) minThunderDelayMin = override.minThunderDelayMinutes;
			if (override.maxThunderDelayMinutes != null) maxThunderDelayMin = override.maxThunderDelayMinutes;
			if (override.minThunderDurationMinutes != null) minThunderDurMin = override.minThunderDurationMinutes;
			if (override.maxThunderDurationMinutes != null) maxThunderDurMin = override.maxThunderDurationMinutes;
			if (override.clearWeatherOnSleep != null) clearOnSleep = override.clearWeatherOnSleep;
		}

		int minClearTicks;
		int maxClearTicks;
		int minRainDurTicks;
		int maxRainDurTicks;
		int minThunderDelayTicks;
		int maxThunderDelayTicks;
		int minThunderDurTicks;
		int maxThunderDurTicks;

		if (timingMode == TimingMode.EXACT_MINUTES) {
			minClearTicks = minutesToTicks(minClearMin);
			maxClearTicks = Math.max(minClearTicks, minutesToTicks(maxClearMin));
			minRainDurTicks = minutesToTicks(minRainDurMin);
			maxRainDurTicks = Math.max(minRainDurTicks, minutesToTicks(maxRainDurMin));
			minThunderDelayTicks = minutesToTicks(minThunderDelayMin);
			maxThunderDelayTicks = Math.max(minThunderDelayTicks, minutesToTicks(maxThunderDelayMin));
			minThunderDurTicks = minutesToTicks(minThunderDurMin);
			maxThunderDurTicks = Math.max(minThunderDurTicks, minutesToTicks(maxThunderDurMin));
		} else {
			minClearTicks = scaleTicks(VANILLA_MIN_RAIN_DELAY, clearMult);
			maxClearTicks = Math.max(minClearTicks, scaleTicks(VANILLA_MAX_RAIN_DELAY, clearMult));
			minRainDurTicks = scaleTicks(VANILLA_MIN_RAIN_DURATION, rainDurMult);
			maxRainDurTicks = Math.max(minRainDurTicks, scaleTicks(VANILLA_MAX_RAIN_DURATION, rainDurMult));
			minThunderDelayTicks = scaleTicks(VANILLA_MIN_THUNDER_DELAY, thunderDelayMult);
			maxThunderDelayTicks = Math.max(minThunderDelayTicks, scaleTicks(VANILLA_MAX_THUNDER_DELAY, thunderDelayMult));
			minThunderDurTicks = scaleTicks(VANILLA_MIN_THUNDER_DURATION, thunderDurMult);
			maxThunderDurTicks = Math.max(minThunderDurTicks, scaleTicks(VANILLA_MAX_THUNDER_DURATION, thunderDurMult));
		}

		WeatherProfile resolved = new WeatherProfile(
				active,
				preset,
				timingMode,
				rainEnabled,
				minClearTicks,
				maxClearTicks,
				minRainDurTicks,
				maxRainDurTicks,
				thunderMode,
				WeatherRegulatorConfig.clampDouble(thunderChance, 0.0, 1.0, 0.20),
				minThunderDelayTicks,
				maxThunderDelayTicks,
				minThunderDurTicks,
				maxThunderDurTicks,
				config.rules.applyToWeatherCommand,
				clearOnSleep,
				hasOverride);

		List<WeatherProfileModifier> modifiers = WeatherRegulatorApi.getModifiersSnapshot();
		for (WeatherProfileModifier modifier : modifiers) {
			WeatherProfile next = modifier.modify(dimensionId, resolved);
			if (next != null) {
				resolved = next;
			}
		}
		return resolved;
	}

	public static int sampleClearDelay(WeatherProfile profile, IntUnaryOperator nextIntBound) {
		if (!profile.rainEnabled()) {
			return MAX_SAFE_TICKS;
		}
		return sampleRange(profile.minClearTicks(), profile.maxClearTicks(), nextIntBound);
	}

	public static int sampleRainDuration(WeatherProfile profile, IntUnaryOperator nextIntBound) {
		if (!profile.rainEnabled()) {
			return 1;
		}
		return sampleRange(profile.minRainDurationTicks(), profile.maxRainDurationTicks(), nextIntBound);
	}

	public static int sampleThunderDelay(WeatherProfile profile, IntUnaryOperator nextIntBound) {
		if (!profile.rainEnabled() || profile.thunderMode() != ThunderMode.INDEPENDENT) {
			return MAX_SAFE_TICKS;
		}
		return sampleRange(profile.minThunderDelayTicks(), profile.maxThunderDelayTicks(), nextIntBound);
	}

	public static int sampleThunderDuration(WeatherProfile profile, IntUnaryOperator nextIntBound) {
		if (!profile.rainEnabled() || profile.thunderMode() == ThunderMode.DISABLED) {
			return 1;
		}
		return sampleRange(profile.minThunderDurationTicks(), profile.maxThunderDurationTicks(), nextIntBound);
	}

	public static boolean shouldStartCoupledThunder(WeatherProfile profile, DoubleSupplier nextDouble) {
		if (!profile.rainEnabled() || profile.thunderMode() != ThunderMode.COUPLED) {
			return false;
		}
		double chance = profile.thunderChanceDuringRain();
		if (chance <= 0.0) {
			return false;
		}
		if (chance >= 1.0) {
			return true;
		}
		return nextDouble.getAsDouble() < chance;
	}

	/**
	 * Decides whether a leftover clear countdown on an existing world is shorter than the
	 * configured minimum and should be extended.
	 */
	public static boolean shouldExtendExistingClearTimer(WeatherProfile profile, boolean raining, int clearWeatherTime, int rainTime) {
		if (!profile.active() || !profile.rainEnabled()) {
			return false;
		}
		return !raining && clearWeatherTime <= 0 && rainTime > 0 && rainTime < profile.minClearTicks();
	}

	public static int sampleRange(int minInclusive, int maxInclusive, IntUnaryOperator nextIntBound) {
		int lo = clampTicks(minInclusive);
		int hi = Math.max(lo, clampTicks(maxInclusive));
		if (lo == hi) {
			return lo;
		}
		long span = (long) hi - (long) lo + 1L;
		if (span >= Integer.MAX_VALUE) {
			span = Integer.MAX_VALUE - 1;
		}
		return lo + nextIntBound.applyAsInt((int) span);
	}

	public static int scaleTicks(int vanillaTicks, double multiplier) {
		double scaled = Math.round((double) vanillaTicks * multiplier);
		if (!Double.isFinite(scaled) || scaled <= MIN_SAFE_TICKS) {
			return MIN_SAFE_TICKS;
		}
		if (scaled >= MAX_SAFE_TICKS) {
			return MAX_SAFE_TICKS;
		}
		return (int) scaled;
	}

	public static int minutesToTicks(int minutes) {
		long ticks = (long) Math.max(1, minutes) * (long) TICKS_PER_MINUTE;
		if (ticks >= MAX_SAFE_TICKS) {
			return MAX_SAFE_TICKS;
		}
		return Math.max(MIN_SAFE_TICKS, (int) ticks);
	}

	public static int clampTicks(int ticks) {
		return Math.max(MIN_SAFE_TICKS, Math.min(MAX_SAFE_TICKS, ticks));
	}

	/**
	 * Formats ticks into a compact, human-readable duration (e.g., {@code "45s"}, {@code "12m"},
	 * {@code "2h 30m"}, {@code "1d 4h"}).
	 */
	public static String formatDurationTicks(int ticks) {
		if (ticks <= 0) {
			return "0s";
		}
		long totalSeconds = Math.max(1L, ticks / TICKS_PER_SECOND);
		long days = totalSeconds / 86_400L;
		long hours = (totalSeconds % 86_400L) / 3_600L;
		long minutes = (totalSeconds % 3_600L) / 60L;
		long seconds = totalSeconds % 60L;

		if (days > 0) {
			return hours > 0 ? days + "d " + hours + "h" : days + "d";
		}
		if (hours > 0) {
			return minutes > 0 ? hours + "h " + minutes + "m" : hours + "h";
		}
		if (minutes > 0) {
			return seconds > 0 && minutes < 10 ? minutes + "m " + seconds + "s" : minutes + "m";
		}
		return seconds + "s";
	}

	/**
	 * Formats a min-max tick interval with its average (e.g., {@code "50m - 12h 30m (avg 6h 40m)"}).
	 */
	public static String formatRangeSummary(int minTicks, int maxTicks) {
		int avg = (int) (((long) minTicks + (long) maxTicks) / 2L);
		if (minTicks == maxTicks) {
			return formatDurationTicks(minTicks);
		}
		return formatDurationTicks(minTicks) + " - " + formatDurationTicks(maxTicks)
				+ " (avg " + formatDurationTicks(avg) + ")";
	}
}
