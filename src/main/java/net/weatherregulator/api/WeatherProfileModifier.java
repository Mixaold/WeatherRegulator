package net.weatherregulator.api;

import net.weatherregulator.core.WeatherProfile;

/**
 * Extension point for external mods (e.g., season mods, biome weather addons, custom events)
 * to adjust the resolved {@link WeatherProfile} for a dimension dynamically.
 */
@FunctionalInterface
public interface WeatherProfileModifier {
	/**
	 * Transforms the resolved weather profile for {@code dimensionId}.
	 *
	 * @param dimensionId dimension identifier such as {@code "minecraft:overworld"} (may be null)
	 * @param base the profile resolved from config and prior modifiers
	 * @return a replacement profile, or {@code base} (or {@code null}) to leave unchanged
	 */
	WeatherProfile modify(String dimensionId, WeatherProfile base);
}
