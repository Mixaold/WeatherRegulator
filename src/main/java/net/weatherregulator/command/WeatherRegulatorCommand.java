package net.weatherregulator.command;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.DoubleArgumentType;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.suggestion.SuggestionProvider;
import com.mojang.brigadier.suggestion.Suggestions;
import com.mojang.brigadier.suggestion.SuggestionsBuilder;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.weatherregulator.api.WeatherRegulatorApi;
import net.weatherregulator.compat.Compat;
import net.weatherregulator.config.ThunderMode;
import net.weatherregulator.config.TimingMode;
import net.weatherregulator.config.WeatherPreset;
import net.weatherregulator.config.WeatherRegulatorConfig;
import net.weatherregulator.core.WeatherProfile;
import net.weatherregulator.core.WeatherRegulatorEngine;
import net.weatherregulator.core.WeatherScheduleCalculator;

import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.CompletableFuture;

/**
 * In-game server regulator command ({@code /weatherreg} and alias {@code /wreg}).
 *
 * <p>Works on dedicated servers with zero client mods: all messages use
 * {@link Component#translatableWithFallback} so modded clients see their own language while
 * vanilla clients see clean formatted English.
 */
public final class WeatherRegulatorCommand {
	private static final List<String> PRESET_SUGGESTIONS = Arrays.stream(WeatherPreset.values())
			.filter(p -> p != WeatherPreset.CUSTOM)
			.map(WeatherPreset::id)
			.toList();

	private static final List<String> THUNDER_SUGGESTIONS = List.of("coupled", "independent", "disabled");

	private static final SuggestionProvider<CommandSourceStack> SUGGEST_PRESETS =
			(ctx, builder) -> suggestWords(PRESET_SUGGESTIONS, builder);

	private static final SuggestionProvider<CommandSourceStack> SUGGEST_THUNDER =
			(ctx, builder) -> suggestWords(THUNDER_SUGGESTIONS, builder);

	private static CompletableFuture<Suggestions> suggestWords(Iterable<String> candidates, SuggestionsBuilder builder) {
		String remaining = builder.getRemaining().toLowerCase(Locale.ROOT);
		for (String candidate : candidates) {
			if (candidate.toLowerCase(Locale.ROOT).startsWith(remaining)) {
				builder.suggest(candidate);
			}
		}
		return builder.buildFuture();
	}

	private WeatherRegulatorCommand() {
	}

	public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
		LiteralArgumentBuilder<CommandSourceStack> root = buildCommand("weatherreg");
		dispatcher.register(root);
		dispatcher.register(buildCommand("wreg"));
	}

	private static LiteralArgumentBuilder<CommandSourceStack> buildCommand(String literal) {
		return Commands.literal(literal)
				.requires(Compat::hasOperatorPermission)
				.executes(ctx -> showStatus(ctx.getSource()))
				.then(Commands.literal("status").executes(ctx -> showStatus(ctx.getSource())))
				.then(Commands.literal("preset")
						.then(Commands.argument("name", StringArgumentType.word())
								.suggests(SUGGEST_PRESETS)
								.executes(ctx -> setPreset(ctx.getSource(), StringArgumentType.getString(ctx, "name")))))
				.then(Commands.literal("rarity")
						.then(Commands.argument("multiplier", DoubleArgumentType.doubleArg(
										WeatherRegulatorConfig.MIN_CLEAR_MULTIPLIER,
										WeatherRegulatorConfig.MAX_CLEAR_MULTIPLIER))
								.executes(ctx -> setRarityMultiplier(ctx.getSource(), DoubleArgumentType.getDouble(ctx, "multiplier")))))
				.then(Commands.literal("duration")
						.then(Commands.argument("multiplier", DoubleArgumentType.doubleArg(
										WeatherRegulatorConfig.MIN_DURATION_MULTIPLIER,
										WeatherRegulatorConfig.MAX_DURATION_MULTIPLIER))
								.executes(ctx -> setDurationMultiplier(ctx.getSource(), DoubleArgumentType.getDouble(ctx, "multiplier")))))
				.then(Commands.literal("range")
						.then(Commands.argument("minMinutes", IntegerArgumentType.integer(
										WeatherRegulatorConfig.MIN_INTERVAL_MINUTES,
										WeatherRegulatorConfig.MAX_CLEAR_MINUTES))
								.then(Commands.argument("maxMinutes", IntegerArgumentType.integer(
												WeatherRegulatorConfig.MIN_INTERVAL_MINUTES,
												WeatherRegulatorConfig.MAX_CLEAR_MINUTES))
										.executes(ctx -> setClearRange(
												ctx.getSource(),
												IntegerArgumentType.getInteger(ctx, "minMinutes"),
												IntegerArgumentType.getInteger(ctx, "maxMinutes"))))))
				.then(Commands.literal("rainduration")
						.then(Commands.argument("minMinutes", IntegerArgumentType.integer(
										WeatherRegulatorConfig.MIN_INTERVAL_MINUTES,
										WeatherRegulatorConfig.MAX_DURATION_MINUTES))
								.then(Commands.argument("maxMinutes", IntegerArgumentType.integer(
												WeatherRegulatorConfig.MIN_INTERVAL_MINUTES,
												WeatherRegulatorConfig.MAX_DURATION_MINUTES))
										.executes(ctx -> setRainDurationRange(
												ctx.getSource(),
												IntegerArgumentType.getInteger(ctx, "minMinutes"),
												IntegerArgumentType.getInteger(ctx, "maxMinutes"))))))
				.then(Commands.literal("thunder")
						.then(Commands.argument("mode", StringArgumentType.word())
								.suggests(SUGGEST_THUNDER)
								.executes(ctx -> setThunder(ctx.getSource(), StringArgumentType.getString(ctx, "mode"), -1))
								.then(Commands.argument("chancePercent", IntegerArgumentType.integer(0, 100))
										.executes(ctx -> setThunder(
												ctx.getSource(),
												StringArgumentType.getString(ctx, "mode"),
												IntegerArgumentType.getInteger(ctx, "chancePercent"))))))
				.then(Commands.literal("toggle")
						.then(Commands.literal("on").executes(ctx -> setEnabled(ctx.getSource(), true)))
						.then(Commands.literal("off").executes(ctx -> setEnabled(ctx.getSource(), false))))
				.then(Commands.literal("sleep")
						.then(Commands.literal("reset").executes(ctx -> setClearOnSleep(ctx.getSource(), true)))
						.then(Commands.literal("keep").executes(ctx -> setClearOnSleep(ctx.getSource(), false))))
				.then(Commands.literal("apply").executes(ctx -> applyNow(ctx.getSource())))
				.then(Commands.literal("reroll").executes(ctx -> applyNow(ctx.getSource())))
				.then(Commands.literal("reload").executes(ctx -> reloadConfig(ctx.getSource())))
				.then(Commands.literal("reset").executes(ctx -> resetConfig(ctx.getSource())));
	}

	private static int showStatus(CommandSourceStack source) {
		ServerLevel level = source.getLevel();
		String dimId = Compat.dimensionId(level);
		WeatherRegulatorConfig cfg = WeatherRegulatorConfig.get();
		WeatherProfile profile = WeatherRegulatorApi.getProfile(dimId);

		source.sendSuccess(() -> Compat.text(
				"weatherregulator.cmd.status.header",
				"=== Weather Regulator (%s) ===",
				dimId).withStyle(ChatFormatting.AQUA), false);

		String stateStr = profile.active() ? "ON" : "OFF";
		source.sendSuccess(() -> Compat.text(
				"weatherregulator.cmd.status.preset",
				"State: %s | Preset: %s | Mode: %s",
				stateStr,
				profile.sourcePreset().id(),
				profile.timingMode().id()).withStyle(ChatFormatting.WHITE), false);

		if (!profile.rainEnabled()) {
			source.sendSuccess(() -> Compat.text(
					"weatherregulator.cmd.status.rain_disabled",
					"Rain: DISABLED (always clear skies)").withStyle(ChatFormatting.YELLOW), false);
		} else {
			String clearSummary = WeatherScheduleCalculator.formatRangeSummary(
					profile.minClearTicks(), profile.maxClearTicks());
			String durSummary = WeatherScheduleCalculator.formatRangeSummary(
					profile.minRainDurationTicks(), profile.maxRainDurationTicks());
			source.sendSuccess(() -> Compat.text(
					"weatherregulator.cmd.status.clear_interval",
					"Clear interval: %s",
					clearSummary).withStyle(ChatFormatting.GREEN), false);
			source.sendSuccess(() -> Compat.text(
					"weatherregulator.cmd.status.rain_duration",
					"Rain duration: %s",
					durSummary).withStyle(ChatFormatting.GREEN), false);
		}

		String thunderDesc = switch (profile.thunderMode()) {
			case COUPLED -> String.format(Locale.ROOT, "coupled (%d%% of rains)", Math.round(profile.thunderChanceDuringRain() * 100.0));
			case INDEPENDENT -> "independent (" + WeatherScheduleCalculator.formatRangeSummary(
					profile.minThunderDelayTicks(), profile.maxThunderDelayTicks()) + ")";
			case DISABLED -> "disabled";
		};
		source.sendSuccess(() -> Compat.text(
				"weatherregulator.cmd.status.thunder",
				"Thunder: %s | Sleep clears rain: %s",
				thunderDesc,
				profile.clearWeatherOnSleep() ? "yes" : "no").withStyle(ChatFormatting.GRAY), false);

		if (Compat.canHaveWeather(level)) {
			boolean raining = Compat.isRainingFlag(level);
			boolean thundering = Compat.isThunderingFlag(level);
			int clearTime = Compat.getClearWeatherTime(level);
			int rainTime = Compat.getRainTime(level);
			int remainingTicks = clearTime > 0 ? clearTime : rainTime;
			String currentKind = thundering && raining ? "Thunderstorm" : (raining ? "Raining" : "Clear");
			String nextDesc = !profile.rainEnabled() && !raining
					? "never"
					: WeatherScheduleCalculator.formatDurationTicks(remainingTicks) + " (" + remainingTicks + "t)";
			source.sendSuccess(() -> Compat.text(
					"weatherregulator.cmd.status.live",
					"Current weather: %s | Next change in: %s",
					currentKind,
					nextDesc).withStyle(ChatFormatting.GOLD), false);
		} else {
			source.sendSuccess(() -> Compat.text(
					"weatherregulator.cmd.status.no_weather_dim",
					"This dimension does not have sky weather.").withStyle(ChatFormatting.DARK_GRAY), false);
		}

		if (profile.dimensionOverridden()) {
			source.sendSuccess(() -> Compat.text(
					"weatherregulator.cmd.status.dim_override",
					"Note: per-dimension override is active for %s",
					dimId).withStyle(ChatFormatting.LIGHT_PURPLE), false);
		}

		if (!Compat.isWeatherCycleEnabled(level)) {
			source.sendSuccess(() -> Compat.text(
					"weatherregulator.cmd.status.gamerule_off",
					"Warning: weather cycle gamerule is currently disabled in this world!").withStyle(ChatFormatting.RED), false);
		}

		return 1;
	}

	private static int setPreset(CommandSourceStack source, String rawName) {
		WeatherPreset preset = WeatherPreset.fromId(rawName);
		if (preset == null || preset == WeatherPreset.CUSTOM) {
			source.sendFailure(Compat.text(
					"weatherregulator.cmd.error.unknown_preset",
					"Unknown preset '%s'. Available: %s",
					rawName,
					String.join(", ", PRESET_SUGGESTIONS)));
			return 0;
		}
		WeatherRegulatorConfig cfg = WeatherRegulatorConfig.get();
		cfg.enabled = true;
		cfg.applyPreset(preset);
		WeatherRegulatorConfig.save();
		WeatherRegulatorEngine.applyConfigChangeToServer(source.getServer());

		WeatherProfile profile = WeatherRegulatorApi.getProfile(Compat.dimensionId(source.getLevel()));
		String summary = profile.rainEnabled()
				? WeatherScheduleCalculator.formatRangeSummary(profile.minClearTicks(), profile.maxClearTicks())
				: "rain disabled";
		source.sendSuccess(() -> Compat.text(
				"weatherregulator.cmd.preset.set",
				"[Weather Regulator] Preset set to '%s' (clear interval: %s)",
				preset.id(),
				summary).withStyle(ChatFormatting.GREEN), true);
		return 1;
	}

	private static int setRarityMultiplier(CommandSourceStack source, double multiplier) {
		WeatherRegulatorConfig cfg = WeatherRegulatorConfig.get();
		cfg.enabled = true;
		cfg.rain.enabled = true;
		cfg.timingMode = TimingMode.MULTIPLIER;
		cfg.rain.clearDelayMultiplier = multiplier;
		cfg.thunder.delayMultiplier = multiplier;
		cfg.syncMinuteHintsFromMultipliers();
		cfg.markCustomIfDeviates();
		WeatherRegulatorConfig.save();
		WeatherRegulatorEngine.applyConfigChangeToServer(source.getServer());

		WeatherProfile profile = WeatherRegulatorApi.getProfile(Compat.dimensionId(source.getLevel()));
		String summary = WeatherScheduleCalculator.formatRangeSummary(profile.minClearTicks(), profile.maxClearTicks());
		source.sendSuccess(() -> Compat.text(
				"weatherregulator.cmd.rarity.set",
				"[Weather Regulator] Clear delay multiplier set to %sx (clear interval: %s)",
				String.format(Locale.ROOT, "%.2f", multiplier),
				summary).withStyle(ChatFormatting.GREEN), true);
		return 1;
	}

	private static int setDurationMultiplier(CommandSourceStack source, double multiplier) {
		WeatherRegulatorConfig cfg = WeatherRegulatorConfig.get();
		cfg.timingMode = TimingMode.MULTIPLIER;
		cfg.rain.durationMultiplier = multiplier;
		cfg.thunder.durationMultiplier = multiplier;
		cfg.syncMinuteHintsFromMultipliers();
		cfg.markCustomIfDeviates();
		WeatherRegulatorConfig.save();

		WeatherProfile profile = WeatherRegulatorApi.getProfile(Compat.dimensionId(source.getLevel()));
		String summary = WeatherScheduleCalculator.formatRangeSummary(profile.minRainDurationTicks(), profile.maxRainDurationTicks());
		source.sendSuccess(() -> Compat.text(
				"weatherregulator.cmd.duration.set",
				"[Weather Regulator] Rain/thunder duration multiplier set to %sx (rain lasts: %s)",
				String.format(Locale.ROOT, "%.2f", multiplier),
				summary).withStyle(ChatFormatting.GREEN), true);
		return 1;
	}

	private static int setClearRange(CommandSourceStack source, int minMinutes, int maxMinutes) {
		if (maxMinutes < minMinutes) {
			int tmp = minMinutes;
			minMinutes = maxMinutes;
			maxMinutes = tmp;
		}
		WeatherRegulatorConfig cfg = WeatherRegulatorConfig.get();
		cfg.enabled = true;
		cfg.rain.enabled = true;
		cfg.timingMode = TimingMode.EXACT_MINUTES;
		cfg.rain.minClearMinutes = minMinutes;
		cfg.rain.maxClearMinutes = maxMinutes;
		cfg.preset = WeatherPreset.CUSTOM;
		WeatherRegulatorConfig.save();
		WeatherRegulatorEngine.applyConfigChangeToServer(source.getServer());

		WeatherProfile profile = WeatherRegulatorApi.getProfile(Compat.dimensionId(source.getLevel()));
		String summary = WeatherScheduleCalculator.formatRangeSummary(profile.minClearTicks(), profile.maxClearTicks());
		source.sendSuccess(() -> Compat.text(
				"weatherregulator.cmd.range.set",
				"[Weather Regulator] Exact clear interval set to %s",
				summary).withStyle(ChatFormatting.GREEN), true);
		return 1;
	}

	private static int setRainDurationRange(CommandSourceStack source, int minMinutes, int maxMinutes) {
		if (maxMinutes < minMinutes) {
			int tmp = minMinutes;
			minMinutes = maxMinutes;
			maxMinutes = tmp;
		}
		WeatherRegulatorConfig cfg = WeatherRegulatorConfig.get();
		cfg.timingMode = TimingMode.EXACT_MINUTES;
		cfg.rain.minDurationMinutes = minMinutes;
		cfg.rain.maxDurationMinutes = maxMinutes;
		cfg.preset = WeatherPreset.CUSTOM;
		WeatherRegulatorConfig.save();

		WeatherProfile profile = WeatherRegulatorApi.getProfile(Compat.dimensionId(source.getLevel()));
		String summary = WeatherScheduleCalculator.formatRangeSummary(profile.minRainDurationTicks(), profile.maxRainDurationTicks());
		source.sendSuccess(() -> Compat.text(
				"weatherregulator.cmd.rainduration.set",
				"[Weather Regulator] Exact rain duration set to %s",
				summary).withStyle(ChatFormatting.GREEN), true);
		return 1;
	}

	private static int setThunder(CommandSourceStack source, String rawMode, int chancePercent) {
		ThunderMode mode = ThunderMode.fromId(rawMode);
		if (mode == null) {
			source.sendFailure(Compat.text(
					"weatherregulator.cmd.error.unknown_thunder",
					"Unknown thunder mode '%s'. Available: coupled, independent, disabled",
					rawMode));
			return 0;
		}
		WeatherRegulatorConfig cfg = WeatherRegulatorConfig.get();
		cfg.thunder.mode = mode;
		if (chancePercent >= 0) {
			cfg.thunder.chanceDuringRain = chancePercent / 100.0;
		}
		cfg.markCustomIfDeviates();
		WeatherRegulatorConfig.save();
		WeatherRegulatorEngine.applyConfigChangeToServer(source.getServer());

		String extra = mode == ThunderMode.COUPLED
				? " (" + Math.round(cfg.thunder.chanceDuringRain * 100.0) + "% chance during rain)"
				: "";
		source.sendSuccess(() -> Compat.text(
				"weatherregulator.cmd.thunder.set",
				"[Weather Regulator] Thunder mode set to %s%s",
				mode.id(),
				extra).withStyle(ChatFormatting.GREEN), true);
		return 1;
	}

	private static int setEnabled(CommandSourceStack source, boolean enabled) {
		WeatherRegulatorConfig cfg = WeatherRegulatorConfig.get();
		cfg.enabled = enabled;
		WeatherRegulatorConfig.save();
		if (enabled) {
			WeatherRegulatorEngine.applyConfigChangeToServer(source.getServer());
		}
		source.sendSuccess(() -> Compat.text(
				enabled ? "weatherregulator.cmd.toggle.on" : "weatherregulator.cmd.toggle.off",
				enabled
						? "[Weather Regulator] Enabled."
						: "[Weather Regulator] Disabled (vanilla weather cycle restored).").withStyle(
				enabled ? ChatFormatting.GREEN : ChatFormatting.YELLOW), true);
		return 1;
	}

	private static int setClearOnSleep(CommandSourceStack source, boolean clearOnSleep) {
		WeatherRegulatorConfig cfg = WeatherRegulatorConfig.get();
		cfg.rules.clearWeatherOnSleep = clearOnSleep;
		WeatherRegulatorConfig.save();
		source.sendSuccess(() -> Compat.text(
				clearOnSleep ? "weatherregulator.cmd.sleep.reset" : "weatherregulator.cmd.sleep.keep",
				clearOnSleep
						? "[Weather Regulator] Sleeping through rain will now clear weather (vanilla)."
						: "[Weather Regulator] Rain will now persist after players sleep.").withStyle(ChatFormatting.GREEN), true);
		return 1;
	}

	private static int applyNow(CommandSourceStack source) {
		ServerLevel level = source.getLevel();
		int newTicks = WeatherRegulatorEngine.rerollLevelWeatherTimer(level);
		if (newTicks < 0) {
			source.sendFailure(Compat.text(
					"weatherregulator.cmd.status.no_weather_dim",
					"This dimension does not have sky weather."));
			return 0;
		}
		String stateLabel = Compat.isRainingFlag(level) ? "rain duration" : "clear countdown";
		source.sendSuccess(() -> Compat.text(
				"weatherregulator.cmd.apply.done",
				"[Weather Regulator] Re-rolled %s: %s (%s ticks)",
				stateLabel,
				WeatherScheduleCalculator.formatDurationTicks(newTicks),
				Integer.toString(newTicks)).withStyle(ChatFormatting.GREEN), true);
		return 1;
	}

	private static int reloadConfig(CommandSourceStack source) {
		boolean ok = WeatherRegulatorConfig.reload();
		if (!ok) {
			source.sendFailure(Compat.text(
					"weatherregulator.cmd.reload.fail",
					"[Weather Regulator] Failed to reload config/weatherregulator.json (check JSON syntax)."));
			return 0;
		}
		WeatherRegulatorEngine.applyConfigChangeToServer(source.getServer());
		source.sendSuccess(() -> Compat.text(
				"weatherregulator.cmd.reload.ok",
				"[Weather Regulator] Reloaded config/weatherregulator.json (preset: %s)",
				WeatherRegulatorConfig.get().preset.id()).withStyle(ChatFormatting.GREEN), true);
		return 1;
	}

	private static int resetConfig(CommandSourceStack source) {
		WeatherRegulatorConfig.resetDefaults();
		WeatherRegulatorEngine.applyConfigChangeToServer(source.getServer());
		source.sendSuccess(() -> Compat.text(
				"weatherregulator.cmd.reset.ok",
				"[Weather Regulator] Reset configuration to defaults (preset: %s)",
				WeatherRegulatorConfig.get().preset.id()).withStyle(ChatFormatting.GREEN), true);
		return 1;
	}
}
