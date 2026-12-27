package net.weatherregulator.core;

import net.weatherregulator.config.ThunderMode;
import net.weatherregulator.config.TimingMode;
import net.weatherregulator.config.WeatherPreset;

/**
 * Immutable, validated weather scheduling profile resolved for a specific dimension.
 *
 * <p>Consumed both by Weather Regulator's own hooks and by external mods via
 * {@link net.weatherregulator.api.WeatherRegulatorApi}.
 */
public record WeatherProfile(
		boolean active,
		WeatherPreset sourcePreset,
		TimingMode timingMode,
		boolean rainEnabled,
		int minClearTicks,
		int maxClearTicks,
		int minRainDurationTicks,
		int maxRainDurationTicks,
		ThunderMode thunderMode,
		double thunderChanceDuringRain,
		int minThunderDelayTicks,
		int maxThunderDelayTicks,
		int minThunderDurationTicks,
		int maxThunderDurationTicks,
		boolean applyToWeatherCommand,
		boolean clearWeatherOnSleep,
		boolean dimensionOverridden) {

	public int averageClearTicks() {
		return (int) (((long) this.minClearTicks + (long) this.maxClearTicks) / 2L);
	}

	public int averageRainDurationTicks() {
		return (int) (((long) this.minRainDurationTicks + (long) this.maxRainDurationTicks) / 2L);
	}

	public WeatherProfile withClearTicks(int minTicks, int maxTicks) {
		int clampedMin = WeatherScheduleCalculator.clampTicks(minTicks);
		int clampedMax = Math.max(clampedMin, WeatherScheduleCalculator.clampTicks(maxTicks));
		return new WeatherProfile(
				this.active, this.sourcePreset, this.timingMode, this.rainEnabled,
				clampedMin, clampedMax,
				this.minRainDurationTicks, this.maxRainDurationTicks,
				this.thunderMode, this.thunderChanceDuringRain,
				this.minThunderDelayTicks, this.maxThunderDelayTicks,
				this.minThunderDurationTicks, this.maxThunderDurationTicks,
				this.applyToWeatherCommand, this.clearWeatherOnSleep, this.dimensionOverridden);
	}

	public WeatherProfile withThunderChance(double chance) {
		double clamped = Math.max(0.0, Math.min(1.0, Double.isFinite(chance) ? chance : 0.0));
		return new WeatherProfile(
				this.active, this.sourcePreset, this.timingMode, this.rainEnabled,
				this.minClearTicks, this.maxClearTicks,
				this.minRainDurationTicks, this.maxRainDurationTicks,
				this.thunderMode, clamped,
				this.minThunderDelayTicks, this.maxThunderDelayTicks,
				this.minThunderDurationTicks, this.maxThunderDurationTicks,
				this.applyToWeatherCommand, this.clearWeatherOnSleep, this.dimensionOverridden);
	}
}
