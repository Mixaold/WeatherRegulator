package net.weatherregulator.config;

import java.util.Locale;

/**
 * Built-in regulator presets covering the full spectrum from completely disabled weather
 * to frequent storms. {@link #VERY_RARE} is the default out-of-the-box profile.
 */
public enum WeatherPreset {
	NEVER("never", false, 100.0, 1.0, ThunderMode.DISABLED, 0.0, 100.0, 1.0),
	EXTREMELY_RARE("extremely_rare", true, 10.0, 0.75, ThunderMode.COUPLED, 0.20, 10.0, 0.75),
	VERY_RARE("very_rare", true, 5.0, 0.85, ThunderMode.COUPLED, 0.20, 5.0, 0.85),
	RARE("rare", true, 3.0, 1.0, ThunderMode.COUPLED, 0.20, 3.0, 1.0),
	UNCOMMON("uncommon", true, 2.0, 1.0, ThunderMode.COUPLED, 0.20, 2.0, 1.0),
	VANILLA("vanilla", true, 1.0, 1.0, ThunderMode.INDEPENDENT, 0.20, 1.0, 1.0),
	FREQUENT("frequent", true, 0.5, 1.25, ThunderMode.COUPLED, 0.30, 0.5, 1.25),
	STORMY("stormy", true, 0.25, 1.5, ThunderMode.COUPLED, 0.50, 0.25, 1.5),
	CUSTOM("custom", true, 5.0, 0.85, ThunderMode.COUPLED, 0.20, 5.0, 0.85);

	private final String id;
	private final boolean rainEnabled;
	private final double clearDelayMultiplier;
	private final double rainDurationMultiplier;
	private final ThunderMode thunderMode;
	private final double thunderChanceDuringRain;
	private final double thunderDelayMultiplier;
	private final double thunderDurationMultiplier;

	WeatherPreset(
			String id,
			boolean rainEnabled,
			double clearDelayMultiplier,
			double rainDurationMultiplier,
			ThunderMode thunderMode,
			double thunderChanceDuringRain,
			double thunderDelayMultiplier,
			double thunderDurationMultiplier) {
		this.id = id;
		this.rainEnabled = rainEnabled;
		this.clearDelayMultiplier = clearDelayMultiplier;
		this.rainDurationMultiplier = rainDurationMultiplier;
		this.thunderMode = thunderMode;
		this.thunderChanceDuringRain = thunderChanceDuringRain;
		this.thunderDelayMultiplier = thunderDelayMultiplier;
		this.thunderDurationMultiplier = thunderDurationMultiplier;
	}

	public String id() {
		return this.id;
	}

	public boolean rainEnabled() {
		return this.rainEnabled;
	}

	public double clearDelayMultiplier() {
		return this.clearDelayMultiplier;
	}

	public double rainDurationMultiplier() {
		return this.rainDurationMultiplier;
	}

	public ThunderMode thunderMode() {
		return this.thunderMode;
	}

	public double thunderChanceDuringRain() {
		return this.thunderChanceDuringRain;
	}

	public double thunderDelayMultiplier() {
		return this.thunderDelayMultiplier;
	}

	public double thunderDurationMultiplier() {
		return this.thunderDurationMultiplier;
	}

	public static WeatherPreset fromId(String raw) {
		if (raw == null || raw.isBlank()) {
			return null;
		}
		String normalized = raw.trim().toLowerCase(Locale.ROOT).replace('-', '_').replace(' ', '_');
		for (WeatherPreset preset : values()) {
			if (preset.id.equals(normalized) || preset.name().toLowerCase(Locale.ROOT).equals(normalized)) {
				return preset;
			}
		}
		return null;
	}
}
