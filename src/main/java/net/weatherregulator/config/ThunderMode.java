package net.weatherregulator.config;

import java.util.Locale;

/**
 * Controls how thunderstorms are scheduled relative to rain.
 *
 * <ul>
 *   <li>{@link #COUPLED}: Whenever a rainstorm begins, rolls {@code chanceDuringRain} to decide
 *       whether that storm becomes a thunderstorm. Keeps thunder natural even when rain is very rare.</li>
 *   <li>{@link #INDEPENDENT}: Vanilla-style separate thunder delay and duration timers.</li>
 *   <li>{@link #DISABLED}: Natural thunderstorms never start (manual {@code /weather thunder} still works).</li>
 * </ul>
 */
public enum ThunderMode {
	COUPLED("coupled"),
	INDEPENDENT("independent"),
	DISABLED("disabled");

	private final String id;

	ThunderMode(String id) {
		this.id = id;
	}

	public String id() {
		return this.id;
	}

	public static ThunderMode fromId(String raw) {
		if (raw == null || raw.isBlank()) {
			return null;
		}
		String normalized = raw.trim().toLowerCase(Locale.ROOT).replace('-', '_');
		if ("off".equals(normalized) || "none".equals(normalized)) {
			return DISABLED;
		}
		if ("vanilla".equals(normalized)) {
			return INDEPENDENT;
		}
		for (ThunderMode mode : values()) {
			if (mode.id.equals(normalized) || mode.name().toLowerCase(Locale.ROOT).equals(normalized)) {
				return mode;
			}
		}
		return null;
	}
}
