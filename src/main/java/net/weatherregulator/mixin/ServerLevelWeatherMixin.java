package net.weatherregulator.mixin;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.util.valueproviders.IntProvider;
//? if <26.1 {
/*import net.minecraft.world.level.storage.ServerLevelData;
*///? }
import net.weatherregulator.WeatherRegulatorMod;
import net.weatherregulator.api.WeatherRegulatorApi;
import net.weatherregulator.compat.Compat;
import net.weatherregulator.compat.ServerLevelWeatherAccess;
import net.weatherregulator.config.ThunderMode;
import net.weatherregulator.config.WeatherRegulatorConfig;
import net.weatherregulator.core.WeatherProfile;
import net.weatherregulator.core.WeatherRegulatorEngine;
import net.weatherregulator.core.WeatherScheduleCalculator;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Surgical weather-cycle mixin on {@link ServerLevel}.
 *
 * <p>Intercepts the four {@link IntProvider#sample(RandomSource)} calls inside
 * {@code advanceWeatherCycle} by provider identity (no brittle opcode ordinals), handles coupled
 * thunderstorm rolls right after weather state commits, and respects {@code clearWeatherOnSleep}.
 */
@Mixin(ServerLevel.class)
public abstract class ServerLevelWeatherMixin implements ServerLevelWeatherAccess {
	@Shadow
	@Final
	public static IntProvider RAIN_DELAY;

	@Shadow
	@Final
	public static IntProvider RAIN_DURATION;

	@Shadow
	@Final
	private static IntProvider THUNDER_DELAY;

	@Shadow
	@Final
	public static IntProvider THUNDER_DURATION;

	//? if <26.1 {
	/*@Shadow
	@Final
	private ServerLevelData serverLevelData;

	@Override
	public ServerLevelData weatherregulator$getServerLevelData() {
		return this.serverLevelData;
	}
	*///? }

	@Unique
	private boolean weatherregulator$checkedInitialTimer;

	@Unique
	private boolean weatherregulator$pendingCoupledThunderRoll;

	@Unique
	private int weatherregulator$lastSampledRainDuration;

	@Inject(method = "advanceWeatherCycle", at = @At("HEAD"))
	private void weatherregulator$beforeAdvanceWeatherCycle(CallbackInfo ci) {
		ServerLevel self = (ServerLevel) (Object) this;
		if (!Compat.canHaveWeather(self) || !Compat.isWeatherCycleEnabled(self)) {
			return;
		}
		boolean firstCheck = !this.weatherregulator$checkedInitialTimer;
		this.weatherregulator$checkedInitialTimer = true;
		WeatherRegulatorEngine.onBeforeAdvanceWeatherCycle(self, firstCheck);
	}

	@Redirect(
			method = "advanceWeatherCycle",
			at = @At(
					value = "INVOKE",
					target = "Lnet/minecraft/util/valueproviders/IntProvider;sample(Lnet/minecraft/util/RandomSource;)I"
			)
	)
	private int weatherregulator$sampleWeatherInterval(IntProvider provider, RandomSource random) {
		ServerLevel self = (ServerLevel) (Object) this;
		String dimId = Compat.dimensionId(self);
		WeatherProfile profile = WeatherRegulatorApi.getProfile(dimId);
		if (!profile.active()) {
			return provider.sample(random);
		}

		int sampled;
		String label;
		if (provider == RAIN_DELAY) {
			sampled = WeatherScheduleCalculator.sampleClearDelay(profile, random::nextInt);
			label = "clear_delay";
		} else if (provider == RAIN_DURATION) {
			sampled = WeatherScheduleCalculator.sampleRainDuration(profile, random::nextInt);
			label = "rain_duration";
			if (profile.rainEnabled() && profile.thunderMode() == ThunderMode.COUPLED) {
				this.weatherregulator$pendingCoupledThunderRoll = true;
				this.weatherregulator$lastSampledRainDuration = sampled;
			}
		} else if (provider == THUNDER_DELAY) {
			sampled = WeatherScheduleCalculator.sampleThunderDelay(profile, random::nextInt);
			label = "thunder_delay";
		} else if (provider == THUNDER_DURATION) {
			sampled = WeatherScheduleCalculator.sampleThunderDuration(profile, random::nextInt);
			label = "thunder_duration";
		} else {
			return provider.sample(random);
		}

		if (WeatherRegulatorConfig.get().debugLogging) {
			WeatherRegulatorMod.LOGGER.info(
					"[{}] Sampled {} in {}: {} ({} ticks)",
					WeatherRegulatorMod.MOD_ID,
					label,
					dimId,
					WeatherScheduleCalculator.formatDurationTicks(sampled),
					sampled);
		}
		return sampled;
	}

	//? if >=26.1 {
	@Inject(
			method = "advanceWeatherCycle",
			at = @At(
					value = "INVOKE",
					target = "Lnet/minecraft/world/level/saveddata/WeatherData;setRaining(Z)V",
					shift = At.Shift.AFTER
			)
	)
	//? } else {
	/*@Inject(
			method = "advanceWeatherCycle",
			at = @At(
					value = "INVOKE",
					target = "Lnet/minecraft/world/level/storage/ServerLevelData;setRaining(Z)V",
					shift = At.Shift.AFTER
			)
	)
	*///? }
	private void weatherregulator$afterCommitWeatherState(CallbackInfo ci) {
		if (!this.weatherregulator$pendingCoupledThunderRoll) {
			return;
		}
		this.weatherregulator$pendingCoupledThunderRoll = false;
		WeatherRegulatorEngine.onRainStartedCoupledThunder(
				(ServerLevel) (Object) this,
				this.weatherregulator$lastSampledRainDuration);
	}

	@Inject(method = "resetWeatherCycle", at = @At("HEAD"), cancellable = true)
	private void weatherregulator$onResetWeatherCycle(CallbackInfo ci) {
		ServerLevel self = (ServerLevel) (Object) this;
		WeatherProfile profile = WeatherRegulatorApi.getProfile(Compat.dimensionId(self));
		if (profile.active() && !profile.clearWeatherOnSleep()) {
			ci.cancel();
		}
	}
}
