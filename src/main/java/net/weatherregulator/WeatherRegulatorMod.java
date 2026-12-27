package net.weatherregulator;

//? if fabric {
import net.fabricmc.api.ModInitializer;
//? } else if forge {
/*import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.fml.loading.FMLEnvironment;
import net.weatherregulator.client.WeatherRegulatorModClient;
*///? } else if neoforge {
/*import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.loading.FMLEnvironment;
import net.weatherregulator.client.WeatherRegulatorModClient;
*///? }
import net.weatherregulator.api.WeatherRegulatorApi;
import net.weatherregulator.compat.Compat;
import net.weatherregulator.config.WeatherRegulatorConfig;
import net.weatherregulator.core.WeatherProfile;
import net.weatherregulator.core.WeatherScheduleCalculator;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

//? if forge || neoforge {
/*@Mod(WeatherRegulatorMod.MOD_ID)
public final class WeatherRegulatorMod {
*///? } else {
public final class WeatherRegulatorMod implements ModInitializer {
//? }
	public static final String MOD_ID = "weatherregulator";
	public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

	/** Optional client hook invoked after GUI save so singleplayer servers apply changes immediately. */
	public static volatile Runnable onClientConfigSaved;

	private static void initCommon() {
		WeatherRegulatorConfig.init(Compat.configDir());
		WeatherRegulatorConfig cfg = WeatherRegulatorConfig.get();
		WeatherProfile overworld = WeatherRegulatorApi.getProfile("minecraft:overworld");
		if (!cfg.enabled) {
			LOGGER.info("[{}] Initialized (currently DISABLED in config)", MOD_ID);
		} else if (!overworld.rainEnabled()) {
			LOGGER.info("[{}] Initialized (preset: {}, rain disabled)", MOD_ID, overworld.sourcePreset().id());
		} else {
			LOGGER.info(
					"[{}] Initialized (preset: {}, clear interval: {}, rain duration: {}, thunder: {})",
					MOD_ID,
					overworld.sourcePreset().id(),
					WeatherScheduleCalculator.formatRangeSummary(overworld.minClearTicks(), overworld.maxClearTicks()),
					WeatherScheduleCalculator.formatRangeSummary(overworld.minRainDurationTicks(), overworld.maxRainDurationTicks()),
					overworld.thunderMode().id());
		}
	}

	//? if fabric {
	@Override
	public void onInitialize() {
		initCommon();
	}
	//? } else if forge {
	/*public WeatherRegulatorMod(FMLJavaModLoadingContext context) {
		initCommon();
		if (FMLEnvironment.dist == Dist.CLIENT) {
			WeatherRegulatorModClient.initForge(context);
		}
	}
	*///? } else if neoforge && >=1.21.9 {
	/*public WeatherRegulatorMod(IEventBus modBus, ModContainer modContainer) {
		initCommon();
		if (FMLEnvironment.getDist() == Dist.CLIENT) {
			WeatherRegulatorModClient.initNeoForge(modContainer);
		}
	}
	*///? } else if neoforge {
	/*public WeatherRegulatorMod(IEventBus modBus, ModContainer modContainer) {
		initCommon();
		if (FMLEnvironment.dist == Dist.CLIENT) {
			WeatherRegulatorModClient.initNeoForge(modContainer);
		}
	}
	*///? }
}
