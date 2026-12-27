package net.weatherregulator.client.config;

import net.minecraft.client.gui.components.AbstractSliderButton;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.StringWidget;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import net.weatherregulator.WeatherRegulatorMod;
import net.weatherregulator.compat.Compat;
import net.weatherregulator.config.ThunderMode;
import net.weatherregulator.config.TimingMode;
import net.weatherregulator.config.WeatherPreset;
import net.weatherregulator.config.WeatherRegulatorConfig;
import net.weatherregulator.core.WeatherScheduleCalculator;

import java.util.Locale;
import java.util.function.IntConsumer;
import java.util.function.IntFunction;

/**
 * Pure vanilla fallback configuration screen used whenever Cloth Config is absent.
 * Provides preset cycling, live-preview rarity/duration sliders, thunder controls, and rules.
 */
public final class NativeConfigScreen extends Screen {
	private final Screen parent;
	private final int page;

	public NativeConfigScreen(Screen parent) {
		this(parent, 0);
	}

	private NativeConfigScreen(Screen parent, int page) {
		super(Compat.translatable("weatherregulator.config.title"));
		this.parent = parent;
		this.page = page;
	}

	@Override
	protected void init() {
		WeatherRegulatorConfig cfg = WeatherRegulatorConfig.get();
		cfg.fillMissingSections();
		int cx = this.width / 2;

		this.addRenderableWidget(new StringWidget(cx - 130, 10, 260, 14, this.title, this.font));

		int tabW = 96;
		int tabY = 28;
		this.addRenderableWidget(makeTabButton(cx - tabW - 4 - tabW / 2, tabY, tabW, "category.regulator", 0));
		this.addRenderableWidget(makeTabButton(cx - tabW / 2, tabY, tabW, "category.thunder", 1));
		this.addRenderableWidget(makeTabButton(cx + tabW / 2 + 4, tabY, tabW, "category.rules", 2));

		int w = 260;
		int x = cx - w / 2;
		int y = 56;
		int step = 24;

		if (this.page == 0) {
			this.addRenderableWidget(Button.builder(boolLabel("enabled", cfg.enabled), btn -> {
				cfg.enabled = !cfg.enabled;
				btn.setMessage(boolLabel("enabled", cfg.enabled));
			}).bounds(x, y, w, 20).build());
			y += step;

			this.addRenderableWidget(Button.builder(presetLabel(cfg.preset), btn -> {
				WeatherPreset next = nextPreset(cfg.preset);
				cfg.applyPreset(next);
				setScreenSafe(new NativeConfigScreen(this.parent, this.page));
			}).bounds(x, y, w, 20).build());
			y += step;

			this.addRenderableWidget(Button.builder(boolLabel("rainEnabled", cfg.rain.enabled), btn -> {
				cfg.rain.enabled = !cfg.rain.enabled;
				cfg.markCustomIfDeviates();
				btn.setMessage(boolLabel("rainEnabled", cfg.rain.enabled));
			}).bounds(x, y, w, 20).build());
			y += step;

			int clearStep = (int) Math.round(Math.max(1, Math.min(100, cfg.rain.clearDelayMultiplier * 4.0)));
			this.addRenderableWidget(new FormattedSlider(
					x, y, w, 20, 1, 100, clearStep,
					s -> {
						double mult = s * 0.25;
						int minT = WeatherScheduleCalculator.scaleTicks(WeatherScheduleCalculator.VANILLA_MIN_RAIN_DELAY, mult);
						int maxT = WeatherScheduleCalculator.scaleTicks(WeatherScheduleCalculator.VANILLA_MAX_RAIN_DELAY, mult);
						String label = Compat.translatable("weatherregulator.config.clearDelayMultiplier").getString();
						return Compat.literal(String.format(Locale.ROOT, "%s: %.2fx (%s-%s)",
								label, mult,
								WeatherScheduleCalculator.formatDurationTicks(minT),
								WeatherScheduleCalculator.formatDurationTicks(maxT)));
					},
					s -> {
						cfg.timingMode = TimingMode.MULTIPLIER;
						cfg.rain.clearDelayMultiplier = s * 0.25;
						cfg.syncMinuteHintsFromMultipliers();
						cfg.markCustomIfDeviates();
					}));
			y += step;

			int durStep = (int) Math.round(Math.max(2, Math.min(80, cfg.rain.durationMultiplier * 20.0)));
			this.addRenderableWidget(new FormattedSlider(
					x, y, w, 20, 2, 80, durStep,
					s -> {
						double mult = s * 0.05;
						int minT = WeatherScheduleCalculator.scaleTicks(WeatherScheduleCalculator.VANILLA_MIN_RAIN_DURATION, mult);
						int maxT = WeatherScheduleCalculator.scaleTicks(WeatherScheduleCalculator.VANILLA_MAX_RAIN_DURATION, mult);
						String label = Compat.translatable("weatherregulator.config.rainDurationMultiplier").getString();
						return Compat.literal(String.format(Locale.ROOT, "%s: %.2fx (%s-%s)",
								label, mult,
								WeatherScheduleCalculator.formatDurationTicks(minT),
								WeatherScheduleCalculator.formatDurationTicks(maxT)));
					},
					s -> {
						cfg.timingMode = TimingMode.MULTIPLIER;
						cfg.rain.durationMultiplier = s * 0.05;
						cfg.syncMinuteHintsFromMultipliers();
						cfg.markCustomIfDeviates();
					}));
		} else if (this.page == 1) {
			this.addRenderableWidget(Button.builder(thunderModeLabel(cfg.thunder.mode), btn -> {
				ThunderMode[] values = ThunderMode.values();
				cfg.thunder.mode = values[(cfg.thunder.mode.ordinal() + 1) % values.length];
				cfg.markCustomIfDeviates();
				btn.setMessage(thunderModeLabel(cfg.thunder.mode));
			}).bounds(x, y, w, 20).build());
			y += step;

			int chancePct = (int) Math.round(cfg.thunder.chanceDuringRain * 100.0);
			this.addRenderableWidget(new FormattedSlider(
					x, y, w, 20, 0, 100, chancePct,
					pct -> {
						String label = Compat.translatable("weatherregulator.config.thunderChance").getString();
						return Compat.literal(label + ": " + pct + "%");
					},
					pct -> {
						cfg.thunder.chanceDuringRain = pct / 100.0;
						cfg.markCustomIfDeviates();
					}));
			y += step;

			int delayStep = (int) Math.round(Math.max(1, Math.min(100, cfg.thunder.delayMultiplier * 4.0)));
			this.addRenderableWidget(new FormattedSlider(
					x, y, w, 20, 1, 100, delayStep,
					s -> {
						double mult = s * 0.25;
						String label = Compat.translatable("weatherregulator.config.thunderDelayMultiplier").getString();
						return Compat.literal(String.format(Locale.ROOT, "%s: %.2fx", label, mult));
					},
					s -> {
						cfg.thunder.delayMultiplier = s * 0.25;
						cfg.syncMinuteHintsFromMultipliers();
						cfg.markCustomIfDeviates();
					}));
			y += step;

			int durStep = (int) Math.round(Math.max(2, Math.min(80, cfg.thunder.durationMultiplier * 20.0)));
			this.addRenderableWidget(new FormattedSlider(
					x, y, w, 20, 2, 80, durStep,
					s -> {
						double mult = s * 0.05;
						String label = Compat.translatable("weatherregulator.config.thunderDurationMultiplier").getString();
						return Compat.literal(String.format(Locale.ROOT, "%s: %.2fx", label, mult));
					},
					s -> {
						cfg.thunder.durationMultiplier = s * 0.05;
						cfg.syncMinuteHintsFromMultipliers();
						cfg.markCustomIfDeviates();
					}));
		} else {
			this.addRenderableWidget(Button.builder(boolLabel("applyToWeatherCommand", cfg.rules.applyToWeatherCommand), btn -> {
				cfg.rules.applyToWeatherCommand = !cfg.rules.applyToWeatherCommand;
				btn.setMessage(boolLabel("applyToWeatherCommand", cfg.rules.applyToWeatherCommand));
			}).bounds(x, y, w, 20).build());
			y += step;

			this.addRenderableWidget(Button.builder(boolLabel("clearWeatherOnSleep", cfg.rules.clearWeatherOnSleep), btn -> {
				cfg.rules.clearWeatherOnSleep = !cfg.rules.clearWeatherOnSleep;
				btn.setMessage(boolLabel("clearWeatherOnSleep", cfg.rules.clearWeatherOnSleep));
			}).bounds(x, y, w, 20).build());
			y += step;

			this.addRenderableWidget(Button.builder(boolLabel("autoRescaleOnChange", cfg.rules.autoRescaleOnChange), btn -> {
				cfg.rules.autoRescaleOnChange = !cfg.rules.autoRescaleOnChange;
				btn.setMessage(boolLabel("autoRescaleOnChange", cfg.rules.autoRescaleOnChange));
			}).bounds(x, y, w, 20).build());
			y += step;

			this.addRenderableWidget(Button.builder(boolLabel("extendShortClearTimerOnLoad", cfg.rules.extendShortClearTimerOnLoad), btn -> {
				cfg.rules.extendShortClearTimerOnLoad = !cfg.rules.extendShortClearTimerOnLoad;
				btn.setMessage(boolLabel("extendShortClearTimerOnLoad", cfg.rules.extendShortClearTimerOnLoad));
			}).bounds(x, y, w, 20).build());
			y += step;

			this.addRenderableWidget(Button.builder(boolLabel("debugLogging", cfg.debugLogging), btn -> {
				cfg.debugLogging = !cfg.debugLogging;
				btn.setMessage(boolLabel("debugLogging", cfg.debugLogging));
			}).bounds(x, y, w, 20).build());
		}

		int footerY = Math.max(196, this.height - 28);
		this.addRenderableWidget(Button.builder(Compat.translatable("weatherregulator.config.reset"), btn -> {
			WeatherRegulatorConfig.resetDefaults();
			setScreenSafe(new NativeConfigScreen(this.parent, this.page));
		}).bounds(cx - 110, footerY, 105, 20).build());
		this.addRenderableWidget(Button.builder(CommonComponents.GUI_DONE, btn -> onClose())
				.bounds(cx + 5, footerY, 105, 20).build());
	}

	private Button makeTabButton(int x, int y, int w, String key, int targetPage) {
		String label = Compat.translatable("weatherregulator.config." + key).getString();
		Component text = Compat.literal(targetPage == this.page ? "[" + label + "]" : label);
		Button btn = Button.builder(text, b -> setScreenSafe(new NativeConfigScreen(this.parent, targetPage)))
				.bounds(x, y, w, 20).build();
		btn.active = targetPage != this.page;
		return btn;
	}

	private static WeatherPreset nextPreset(WeatherPreset current) {
		WeatherPreset[] selectable = {
				WeatherPreset.NEVER,
				WeatherPreset.EXTREMELY_RARE,
				WeatherPreset.VERY_RARE,
				WeatherPreset.RARE,
				WeatherPreset.UNCOMMON,
				WeatherPreset.VANILLA,
				WeatherPreset.FREQUENT,
				WeatherPreset.STORMY
		};
		for (int i = 0; i < selectable.length; i++) {
			if (selectable[i] == current) {
				return selectable[(i + 1) % selectable.length];
			}
		}
		return WeatherPreset.VERY_RARE;
	}

	private static Component presetLabel(WeatherPreset preset) {
		String base = Compat.translatable("weatherregulator.config.preset").getString();
		String val = Compat.translatable("weatherregulator.preset." + preset.id()).getString();
		return Compat.literal(base + ": " + val);
	}

	private static Component thunderModeLabel(ThunderMode mode) {
		String base = Compat.translatable("weatherregulator.config.thunderMode").getString();
		String val = Compat.translatable("weatherregulator.thunder." + mode.id()).getString();
		return Compat.literal(base + ": " + val);
	}

	private static Component boolLabel(String key, boolean val) {
		String base = Compat.translatable("weatherregulator.config." + key).getString();
		String onOff = (val ? CommonComponents.OPTION_ON : CommonComponents.OPTION_OFF).getString();
		return Compat.literal(base + ": " + onOff);
	}

	private void setScreenSafe(Screen target) {
		if (this.minecraft == null) {
			return;
		}
		//? if >=26.3 {
		this.minecraft.gui.setScreen(target);
		//? } else {
		/*this.minecraft.setScreen(target);
		*///? }
	}

	@Override
	public void onClose() {
		WeatherRegulatorConfig.save();
		Runnable hook = WeatherRegulatorMod.onClientConfigSaved;
		if (hook != null) {
			hook.run();
		}
		setScreenSafe(this.parent);
	}

	private static final class FormattedSlider extends AbstractSliderButton {
		private final int min;
		private final int max;
		private final IntFunction<Component> formatter;
		private final IntConsumer setter;

		FormattedSlider(int x, int y, int w, int h, int min, int max, int initial,
				IntFunction<Component> formatter, IntConsumer setter) {
			super(x, y, w, h, Compat.literal(""),
					(double) (Math.max(min, Math.min(max, initial)) - min) / (double) Math.max(1, max - min));
			this.min = min;
			this.max = max;
			this.formatter = formatter;
			this.setter = setter;
			updateMessage();
		}

		private int currentInt() {
			return (int) Math.round(this.min + this.value * (this.max - this.min));
		}

		@Override
		protected void updateMessage() {
			this.setMessage(this.formatter.apply(currentInt()));
		}

		@Override
		protected void applyValue() {
			this.setter.accept(currentInt());
		}
	}
}
