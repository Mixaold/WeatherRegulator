package net.weatherregulator.mixin;

import net.minecraft.commands.CommandSourceStack;
import net.minecraft.server.commands.WeatherCommand;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.util.valueproviders.IntProvider;
import net.weatherregulator.api.WeatherRegulatorApi;
import net.weatherregulator.compat.Compat;
import net.weatherregulator.core.WeatherProfile;
import net.weatherregulator.core.WeatherScheduleCalculator;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Ensures {@code /weather clear|rain|thunder} (when called without an explicit duration) samples
 * Weather Regulator's configured interval instead of reverting to a short vanilla timer.
 */
@Mixin(WeatherCommand.class)
public final class WeatherCommandMixin {
	@Inject(method = "getDuration", at = @At("HEAD"), cancellable = true)
	private static void weatherregulator$getDefaultDuration(
			CommandSourceStack source,
			int input,
			IntProvider defaultDistribution,
			CallbackInfoReturnable<Integer> cir) {
		if (input != -1) {
			return;
		}
		ServerLevel level = source.getLevel();
		WeatherProfile profile = WeatherRegulatorApi.getProfile(Compat.dimensionId(level));
		if (!profile.active() || !profile.applyToWeatherCommand()) {
			return;
		}
		RandomSource random = level.getRandom();
		if (defaultDistribution == ServerLevel.RAIN_DELAY) {
			cir.setReturnValue(WeatherScheduleCalculator.sampleClearDelay(profile, random::nextInt));
		} else if (defaultDistribution == ServerLevel.RAIN_DURATION) {
			if (profile.rainEnabled()) {
				cir.setReturnValue(WeatherScheduleCalculator.sampleRainDuration(profile, random::nextInt));
			}
		} else if (defaultDistribution == ServerLevel.THUNDER_DURATION) {
			if (profile.rainEnabled()) {
				cir.setReturnValue(WeatherScheduleCalculator.sampleThunderDuration(profile, random::nextInt));
			}
		}
	}
}
