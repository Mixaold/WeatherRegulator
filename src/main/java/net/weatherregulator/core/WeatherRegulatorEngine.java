package net.weatherregulator.core;

import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.weatherregulator.WeatherRegulatorMod;
import net.weatherregulator.api.WeatherRegulatorApi;
import net.weatherregulator.compat.Compat;
import net.weatherregulator.config.ThunderMode;
import net.weatherregulator.config.WeatherRegulatorConfig;

/**
 * Server-side weather runtime bridge connecting {@link WeatherScheduleCalculator} to
 * {@link ServerLevel} weather transitions, live rescaling, and existing-world adoption.
 */
public final class WeatherRegulatorEngine {
	private WeatherRegulatorEngine() {
	}

	/**
	 * Called at the start of {@link ServerLevel#advanceWeatherCycle()} for sky-bearing dimensions
	 * when the weather cycle gamerule is active.
	 */
	public static void onBeforeAdvanceWeatherCycle(ServerLevel level, boolean firstTickCheck) {
		WeatherRegulatorConfig config = WeatherRegulatorConfig.get();
		if (!config.enabled) {
			return;
		}
		String dimId = Compat.dimensionId(level);
		WeatherProfile profile = WeatherRegulatorApi.getProfile(dimId);
		if (!profile.active()) {
			return;
		}

		// 1. If rain is completely disabled (e.g., NEVER preset), guarantee clear skies.
		if (!profile.rainEnabled()) {
			if (Compat.isRainingFlag(level) || Compat.isThunderingFlag(level)
					|| Compat.getRainTime(level) < WeatherScheduleCalculator.MAX_SAFE_TICKS / 2
					|| Compat.getThunderTime(level) < WeatherScheduleCalculator.MAX_SAFE_TICKS / 2) {
				Compat.setRainingFlag(level, false);
				Compat.setThunderingFlag(level, false);
				Compat.setClearWeatherTime(level, 0);
				Compat.setRainTime(level, WeatherScheduleCalculator.MAX_SAFE_TICKS);
				Compat.setThunderTime(level, WeatherScheduleCalculator.MAX_SAFE_TICKS);
			}
			return;
		}

		// 2. First tick on an existing world: smoothly extend a short leftover vanilla clear timer.
		if (firstTickCheck && config.rules.extendShortClearTimerOnLoad) {
			boolean raining = Compat.isRainingFlag(level);
			int clearTime = Compat.getClearWeatherTime(level);
			int rainTime = Compat.getRainTime(level);
			if (WeatherScheduleCalculator.shouldExtendExistingClearTimer(profile, raining, clearTime, rainTime)) {
				int extended = WeatherScheduleCalculator.sampleClearDelay(profile, level.getRandom()::nextInt);
				Compat.setRainTime(level, extended);
				WeatherRegulatorMod.LOGGER.info(
						"[{}] Extended existing clear timer in {} from {} to {}",
						WeatherRegulatorMod.MOD_ID,
						dimId,
						WeatherScheduleCalculator.formatDurationTicks(rainTime),
						WeatherScheduleCalculator.formatDurationTicks(extended));
			}
		}

		// 3. Keep independent thunder timer parked when thunder is COUPLED or DISABLED.
		if (profile.thunderMode() == ThunderMode.COUPLED) {
			if (!Compat.isRainingFlag(level)) {
				if (Compat.isThunderingFlag(level) || Compat.getThunderTime(level) < WeatherScheduleCalculator.MAX_SAFE_TICKS / 2) {
					Compat.setThunderingFlag(level, false);
					Compat.setThunderTime(level, WeatherScheduleCalculator.MAX_SAFE_TICKS);
				}
			}
		} else if (profile.thunderMode() == ThunderMode.DISABLED) {
			if (!Compat.isThunderingFlag(level) && Compat.getThunderTime(level) < WeatherScheduleCalculator.MAX_SAFE_TICKS / 2) {
				Compat.setThunderTime(level, WeatherScheduleCalculator.MAX_SAFE_TICKS);
			}
		}
	}

	/**
	 * Resolves coupled thunderstorm start immediately after vanilla commits weather state.
	 */
	public static void onRainStartedCoupledThunder(ServerLevel level, int sampledRainDurationTicks) {
		String dimId = Compat.dimensionId(level);
		WeatherProfile profile = WeatherRegulatorApi.getProfile(dimId);
		if (!profile.active() || !profile.rainEnabled() || profile.thunderMode() != ThunderMode.COUPLED) {
			return;
		}
		RandomSource random = level.getRandom();
		if (WeatherScheduleCalculator.shouldStartCoupledThunder(profile, random::nextDouble)) {
			int thunderDur = WeatherScheduleCalculator.sampleThunderDuration(profile, random::nextInt);
			int boundedDur = Math.max(1, Math.min(sampledRainDurationTicks, thunderDur));
			Compat.setThunderingFlag(level, true);
			Compat.setThunderTime(level, boundedDur);
			if (WeatherRegulatorConfig.get().debugLogging) {
				WeatherRegulatorMod.LOGGER.info(
						"[{}] Coupled thunderstorm started in {} for {} (rain lasts {})",
						WeatherRegulatorMod.MOD_ID,
						dimId,
						WeatherScheduleCalculator.formatDurationTicks(boundedDur),
						WeatherScheduleCalculator.formatDurationTicks(sampledRainDurationTicks));
			}
		} else {
			Compat.setThunderingFlag(level, false);
			Compat.setThunderTime(level, WeatherScheduleCalculator.MAX_SAFE_TICKS);
		}
	}

	/**
	 * Immediately re-rolls or enforces the active weather timer on a single level.
	 *
	 * @return the newly assigned timer in ticks, or -1 if the level does not support weather
	 */
	public static int rerollLevelWeatherTimer(ServerLevel level) {
		if (!Compat.canHaveWeather(level)) {
			return -1;
		}
		String dimId = Compat.dimensionId(level);
		WeatherProfile profile = WeatherRegulatorApi.getProfile(dimId);
		RandomSource random = level.getRandom();

		if (!profile.active()) {
			return Compat.getRainTime(level);
		}

		if (!profile.rainEnabled()) {
			Compat.setWeatherParameters(level, 0, WeatherScheduleCalculator.MAX_SAFE_TICKS, false, false);
			return WeatherScheduleCalculator.MAX_SAFE_TICKS;
		}

		boolean raining = Compat.isRainingFlag(level);
		if (raining) {
			int rainDur = WeatherScheduleCalculator.sampleRainDuration(profile, random::nextInt);
			Compat.setRainTime(level, rainDur);
			if (profile.thunderMode() == ThunderMode.DISABLED) {
				Compat.setThunderingFlag(level, false);
				Compat.setThunderTime(level, WeatherScheduleCalculator.MAX_SAFE_TICKS);
			} else if (profile.thunderMode() == ThunderMode.COUPLED && Compat.isThunderingFlag(level)) {
				int thunderDur = Math.min(rainDur, WeatherScheduleCalculator.sampleThunderDuration(profile, random::nextInt));
				Compat.setThunderTime(level, Math.max(1, thunderDur));
			}
			return rainDur;
		} else {
			int clearDelay = WeatherScheduleCalculator.sampleClearDelay(profile, random::nextInt);
			Compat.setClearWeatherTime(level, 0);
			Compat.setRainingFlag(level, false);
			Compat.setRainTime(level, clearDelay);
			if (profile.thunderMode() == ThunderMode.INDEPENDENT) {
				int thunderDelay = WeatherScheduleCalculator.sampleThunderDelay(profile, random::nextInt);
				Compat.setThunderingFlag(level, false);
				Compat.setThunderTime(level, thunderDelay);
			} else {
				Compat.setThunderingFlag(level, false);
				Compat.setThunderTime(level, WeatherScheduleCalculator.MAX_SAFE_TICKS);
			}
			return clearDelay;
		}
	}

	/**
	 * Applies a configuration edit across all sky-bearing levels on the running server
	 * (when {@code rules.autoRescaleOnChange} is enabled).
	 */
	public static void applyConfigChangeToServer(MinecraftServer server) {
		if (server == null || !WeatherRegulatorConfig.get().rules.autoRescaleOnChange) {
			return;
		}
		for (ServerLevel level : server.getAllLevels()) {
			if (!Compat.canHaveWeather(level)) {
				continue;
			}
			WeatherProfile profile = WeatherRegulatorApi.getProfile(Compat.dimensionId(level));
			if (!profile.active()) {
				continue;
			}
			if (!profile.rainEnabled()) {
				Compat.setWeatherParameters(level, 0, WeatherScheduleCalculator.MAX_SAFE_TICKS, false, false);
				continue;
			}
			// If clear, re-roll the clear countdown so the new rarity takes effect immediately.
			if (!Compat.isRainingFlag(level)) {
				rerollLevelWeatherTimer(level);
			} else if (profile.thunderMode() == ThunderMode.DISABLED && Compat.isThunderingFlag(level)) {
				Compat.setThunderingFlag(level, false);
				Compat.setThunderTime(level, WeatherScheduleCalculator.MAX_SAFE_TICKS);
			}
		}
	}
}
