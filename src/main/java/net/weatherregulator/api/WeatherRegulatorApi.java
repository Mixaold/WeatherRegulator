package net.weatherregulator.api;

import net.weatherregulator.config.WeatherRegulatorConfig;
import net.weatherregulator.core.WeatherProfile;
import net.weatherregulator.core.WeatherScheduleCalculator;

import java.util.List;
import java.util.Objects;
import java.util.concurrent.CopyOnWriteArrayList;

/**
 * Stable public API facade for querying Weather Regulator profiles and registering dynamic
 * modifiers (e.g. seasonal curves, custom dimension rules, modpack integrations).
 */
public final class WeatherRegulatorApi {
	private static final CopyOnWriteArrayList<WeatherProfileModifier> MODIFIERS = new CopyOnWriteArrayList<>();

	private WeatherRegulatorApi() {
	}

	/** Resolves the effective weather profile for a given dimension ID (e.g. {@code "minecraft:overworld"}). */
	public static WeatherProfile getProfile(String dimensionId) {
		return WeatherScheduleCalculator.resolveProfile(WeatherRegulatorConfig.get(), dimensionId);
	}

	/** Registers a dynamic profile modifier. Thread-safe. */
	public static void registerProfileModifier(WeatherProfileModifier modifier) {
		Objects.requireNonNull(modifier, "modifier");
		MODIFIERS.addIfAbsent(modifier);
	}

	/** Unregisters a previously registered profile modifier. */
	public static void unregisterProfileModifier(WeatherProfileModifier modifier) {
		if (modifier != null) {
			MODIFIERS.remove(modifier);
		}
	}

	/** Clears all registered external modifiers (primarily for tests). */
	public static void clearProfileModifiers() {
		MODIFIERS.clear();
	}

	/** Returns an immutable snapshot of currently registered profile modifiers. */
	public static List<WeatherProfileModifier> getModifiersSnapshot() {
		return List.copyOf(MODIFIERS);
	}
}
