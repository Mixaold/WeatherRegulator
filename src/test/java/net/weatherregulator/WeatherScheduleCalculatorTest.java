package net.weatherregulator;

import net.weatherregulator.api.WeatherRegulatorApi;
import net.weatherregulator.config.ThunderMode;
import net.weatherregulator.config.TimingMode;
import net.weatherregulator.config.WeatherPreset;
import net.weatherregulator.config.WeatherRegulatorConfig;
import net.weatherregulator.core.WeatherProfile;
import net.weatherregulator.core.WeatherScheduleCalculator;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Random;

import static org.junit.jupiter.api.Assertions.*;

final class WeatherScheduleCalculatorTest {
	@AfterEach
	void cleanup() {
		WeatherRegulatorApi.clearProfileModifiers();
		WeatherRegulatorConfig.setForTesting(WeatherRegulatorConfig.createDefault());
	}

	@Test
	void defaultConfigUsesVeryRarePreset() {
		WeatherRegulatorConfig cfg = WeatherRegulatorConfig.createDefault();
		assertTrue(cfg.enabled);
		assertEquals(WeatherPreset.VERY_RARE, cfg.preset);
		assertEquals(TimingMode.MULTIPLIER, cfg.timingMode);
		assertEquals(ThunderMode.COUPLED, cfg.thunder.mode);

		WeatherProfile profile = WeatherScheduleCalculator.resolveProfile(cfg, "minecraft:overworld");
		assertTrue(profile.active());
		assertTrue(profile.rainEnabled());
		assertEquals(60_000, profile.minClearTicks());     // 50 minutes (5x vanilla 12,000)
		assertEquals(900_000, profile.maxClearTicks());    // 750 minutes = 12h 30m (5x vanilla 180,000)
		assertEquals(10_200, profile.minRainDurationTicks());
		assertEquals(20_400, profile.maxRainDurationTicks());
		assertEquals(0.20, profile.thunderChanceDuringRain(), 1e-6);
	}

	@Test
	void neverPresetDisablesRainAndReturnsSafeMaxDelay() {
		WeatherRegulatorConfig cfg = WeatherRegulatorConfig.createDefault();
		cfg.applyPreset(WeatherPreset.NEVER);

		WeatherProfile profile = WeatherScheduleCalculator.resolveProfile(cfg, "minecraft:overworld");
		assertTrue(profile.active());
		assertFalse(profile.rainEnabled());
		assertEquals(ThunderMode.DISABLED, profile.thunderMode());
		assertEquals(WeatherScheduleCalculator.MAX_SAFE_TICKS,
				WeatherScheduleCalculator.sampleClearDelay(profile, b -> 0));
		assertFalse(WeatherScheduleCalculator.shouldStartCoupledThunder(profile, () -> 0.0));
	}

	@Test
	void vanillaPresetMatchesExactVanillaBounds() {
		WeatherRegulatorConfig cfg = WeatherRegulatorConfig.createDefault();
		cfg.applyPreset(WeatherPreset.VANILLA);

		WeatherProfile profile = WeatherScheduleCalculator.resolveProfile(cfg, "minecraft:overworld");
		assertEquals(WeatherScheduleCalculator.VANILLA_MIN_RAIN_DELAY, profile.minClearTicks());
		assertEquals(WeatherScheduleCalculator.VANILLA_MAX_RAIN_DELAY, profile.maxClearTicks());
		assertEquals(WeatherScheduleCalculator.VANILLA_MIN_RAIN_DURATION, profile.minRainDurationTicks());
		assertEquals(WeatherScheduleCalculator.VANILLA_MAX_RAIN_DURATION, profile.maxRainDurationTicks());
		assertEquals(ThunderMode.INDEPENDENT, profile.thunderMode());
	}

	@Test
	void exactMinutesModeComputesExactTickIntervals() {
		WeatherRegulatorConfig cfg = WeatherRegulatorConfig.createDefault();
		cfg.timingMode = TimingMode.EXACT_MINUTES;
		cfg.rain.minClearMinutes = 120;
		cfg.rain.maxClearMinutes = 360;
		cfg.rain.minDurationMinutes = 5;
		cfg.rain.maxDurationMinutes = 10;
		cfg.preset = WeatherPreset.CUSTOM;

		WeatherProfile profile = WeatherScheduleCalculator.resolveProfile(cfg, "minecraft:overworld");
		assertEquals(120 * 1200, profile.minClearTicks());
		assertEquals(360 * 1200, profile.maxClearTicks());
		assertEquals(5 * 1200, profile.minRainDurationTicks());
		assertEquals(10 * 1200, profile.maxRainDurationTicks());

		Random rng = new Random(42L);
		for (int i = 0; i < 500; i++) {
			int delay = WeatherScheduleCalculator.sampleClearDelay(profile, rng::nextInt);
			assertTrue(delay >= profile.minClearTicks() && delay <= profile.maxClearTicks(),
					"Sampled delay out of bounds: " + delay);
		}
	}

	@Test
	void perDimensionOverrideLayersCleanlyOverGlobalConfig() {
		WeatherRegulatorConfig cfg = WeatherRegulatorConfig.createDefault();
		cfg.applyPreset(WeatherPreset.VERY_RARE);

		WeatherRegulatorConfig.DimensionOverride tf = new WeatherRegulatorConfig.DimensionOverride();
		tf.preset = WeatherPreset.RARE;
		tf.thunderChanceDuringRain = 0.50;
		cfg.dimensionOverrides.put("twilightforest:twilight_forest", tf);

		WeatherProfile overworld = WeatherScheduleCalculator.resolveProfile(cfg, "minecraft:overworld");
		WeatherProfile twilight = WeatherScheduleCalculator.resolveProfile(cfg, "twilightforest:twilight_forest");

		assertFalse(overworld.dimensionOverridden());
		assertEquals(60_000, overworld.minClearTicks());
		assertEquals(0.20, overworld.thunderChanceDuringRain(), 1e-6);

		assertTrue(twilight.dimensionOverridden());
		assertEquals(36_000, twilight.minClearTicks()); // 3x vanilla
		assertEquals(0.50, twilight.thunderChanceDuringRain(), 1e-6);
	}

	@Test
	void apiModifierCanAdjustResolvedProfile() {
		WeatherRegulatorConfig cfg = WeatherRegulatorConfig.createDefault();
		WeatherRegulatorConfig.setForTesting(cfg);

		WeatherRegulatorApi.registerProfileModifier((dim, base) ->
				"minecraft:overworld".equals(dim) ? base.withThunderChance(0.75) : base);

		WeatherProfile overworld = WeatherRegulatorApi.getProfile("minecraft:overworld");
		assertEquals(0.75, overworld.thunderChanceDuringRain(), 1e-6);
	}

	@Test
	void coupledThunderRollRespectsProbabilityBounds() {
		WeatherRegulatorConfig cfg = WeatherRegulatorConfig.createDefault();
		cfg.thunder.mode = ThunderMode.COUPLED;
		cfg.thunder.chanceDuringRain = 0.25;
		WeatherProfile profile = WeatherScheduleCalculator.resolveProfile(cfg, "minecraft:overworld");

		assertTrue(WeatherScheduleCalculator.shouldStartCoupledThunder(profile, () -> 0.10));
		assertTrue(WeatherScheduleCalculator.shouldStartCoupledThunder(profile, () -> 0.2499));
		assertFalse(WeatherScheduleCalculator.shouldStartCoupledThunder(profile, () -> 0.25));
		assertFalse(WeatherScheduleCalculator.shouldStartCoupledThunder(profile, () -> 0.99));
	}

	@Test
	void existingShortClearTimerDetectionWorksSafely() {
		WeatherRegulatorConfig cfg = WeatherRegulatorConfig.createDefault(); // minClear = 60,000
		WeatherProfile profile = WeatherScheduleCalculator.resolveProfile(cfg, "minecraft:overworld");

		assertTrue(WeatherScheduleCalculator.shouldExtendExistingClearTimer(profile, false, 0, 15_000));
		assertFalse(WeatherScheduleCalculator.shouldExtendExistingClearTimer(profile, true, 0, 15_000));
		assertFalse(WeatherScheduleCalculator.shouldExtendExistingClearTimer(profile, false, 1000, 15_000));
		assertFalse(WeatherScheduleCalculator.shouldExtendExistingClearTimer(profile, false, 0, 120_000));
	}

	@Test
	void configClampingAndRoundTripPersistence(@TempDir Path tempDir) throws Exception {
		Path file = tempDir.resolve("weatherregulator.json");
		// Write intentionally extreme / partial JSON to verify clamping and section backfilling
		Files.writeString(file, """
				{
				  "enabled": true,
				  "preset": "CUSTOM",
				  "rain": {
				    "clearDelayMultiplier": 999999.0,
				    "durationMultiplier": -5.0,
				    "minClearMinutes": 500,
				    "maxClearMinutes": 100
				  }
				}
				""", StandardCharsets.UTF_8);

		assertTrue(WeatherRegulatorConfig.load(file));
		WeatherRegulatorConfig loaded = WeatherRegulatorConfig.get();
		assertNotNull(loaded.thunder);
		assertNotNull(loaded.rules);
		assertNotNull(loaded.dimensionOverrides);
		assertEquals(WeatherRegulatorConfig.MAX_CLEAR_MULTIPLIER, loaded.rain.clearDelayMultiplier);
		assertEquals(WeatherRegulatorConfig.MIN_DURATION_MULTIPLIER, loaded.rain.durationMultiplier);
		assertEquals(500, loaded.rain.minClearMinutes);
		assertEquals(500, loaded.rain.maxClearMinutes); // max clamped >= min
	}

	@Test
	void humanDurationFormattingIsReadable() {
		assertEquals("30s", WeatherScheduleCalculator.formatDurationTicks(600));
		assertEquals("5m", WeatherScheduleCalculator.formatDurationTicks(6_000));
		assertEquals("50m", WeatherScheduleCalculator.formatDurationTicks(60_000));
		assertEquals("2h 30m", WeatherScheduleCalculator.formatDurationTicks(180_000));
		assertEquals("1d 1h", WeatherScheduleCalculator.formatDurationTicks(1_800_000));
	}
}
