package net.weatherregulator.config;

import java.util.Locale;

/**
 * How weather intervals are configured: either by scaling vanilla distributions with intuitive
 * multipliers, or by specifying exact wall-clock minute bounds directly.
 */
public enum TimingMode {
	MULTIPLIER("multiplier"),
	EXACT_MINUTES("exact_minutes");

	private final String id;

	TimingMode(String id) {
		this.id = id;
	}

	public String id() {
		return this.id;
	}

	public static TimingMode fromId(String raw) {
		if (raw == null || raw.isBlank()) {
			return null;
		}
		String normalized = raw.trim().toLowerCase(Locale.ROOT).replace('-', '_');
		for (TimingMode mode : values()) {
			if (mode.id.equals(normalized) || mode.name().toLowerCase(Locale.ROOT).equals(normalized)) {
				return mode;
			}
		}
		return null;
	}
}
