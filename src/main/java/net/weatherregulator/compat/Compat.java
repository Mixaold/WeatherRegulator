package net.weatherregulator.compat;

//? if fabric {
import net.fabricmc.loader.api.FabricLoader;
//? } else if forge {
/*import net.minecraftforge.fml.ModList;
import net.minecraftforge.fml.loading.FMLPaths;
*///? } else if neoforge {
/*import net.neoforged.fml.ModList;
import net.neoforged.fml.loading.FMLPaths;
*///? }
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
//? if >=26.4 {
/*import net.minecraft.commands.CommandPermissionLevels;
*///? }
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.level.ServerLevel;
//? if >=26.1 {
import net.minecraft.world.level.gamerules.GameRules;
import net.minecraft.world.level.saveddata.WeatherData;
//? } else {
/*import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.storage.ServerLevelData;
*///? }

import java.nio.file.Path;

/**
 * Multi-loader and cross-version shims isolating Fabric/Forge/NeoForge and 1.21-26.4 API differences.
 */
public final class Compat {
	private Compat() {
	}

	public static Path configDir() {
		//? if fabric {
		return FabricLoader.getInstance().getConfigDir();
		//? } else {
		/*return FMLPaths.CONFIGDIR.get();
		*///? }
	}

	public static boolean isClothConfigLoaded() {
		//? if fabric {
		return FabricLoader.getInstance().isModLoaded("cloth-config")
				|| FabricLoader.getInstance().isModLoaded("cloth-config2");
		//? } else if forge && >=26.1 {
		/*return ModList.isLoaded("cloth_config") || ModList.isLoaded("cloth-config");
		*///? } else {
		/*return ModList.get().isLoaded("cloth_config") || ModList.get().isLoaded("cloth-config");
		*///? }
	}

	public static String dimensionId(ServerLevel level) {
		//? if >=26.1 {
		return level.dimension().identifier().toString();
		//? } else {
		/*return level.dimension().location().toString();
		*///? }
	}

	public static boolean canHaveWeather(ServerLevel level) {
		//? if >=26.1 {
		return level.canHaveWeather();
		//? } else {
		/*return level.dimensionType().hasSkyLight();
		*///? }
	}

	public static boolean isWeatherCycleEnabled(ServerLevel level) {
		//? if >=26.1 {
		return level.getGameRules().get(GameRules.ADVANCE_WEATHER);
		//? } else {
		/*return level.getGameRules().getBoolean(GameRules.RULE_WEATHER_CYCLE);
		*///? }
	}

	public static boolean hasOperatorPermission(CommandSourceStack source) {
		//? if >=26.4 {
		/*return Commands.hasPermission(CommandPermissionLevels.LEVEL_GAMEMASTERS).test(source);
		*///? } else if >=26.1 {
		return Commands.hasPermission(Commands.LEVEL_GAMEMASTERS).test(source);
		//? } else {
		/*return source.hasPermission(2);
		*///? }
	}

	public static void setWeatherParameters(ServerLevel level, int clearTime, int rainTime, boolean raining, boolean thundering) {
		//? if >=26.1 {
		level.getServer().setWeatherParameters(clearTime, rainTime, raining, thundering);
		//? } else {
		/*level.setWeatherParameters(clearTime, rainTime, raining, thundering);
		*///? }
	}

	public static int getClearWeatherTime(ServerLevel level) {
		//? if >=26.1 {
		return level.getWeatherData().getClearWeatherTime();
		//? } else {
		/*return levelData(level).getClearWeatherTime();
		*///? }
	}

	public static void setClearWeatherTime(ServerLevel level, int ticks) {
		//? if >=26.1 {
		level.getWeatherData().setClearWeatherTime(ticks);
		//? } else {
		/*levelData(level).setClearWeatherTime(ticks);
		*///? }
	}

	public static int getRainTime(ServerLevel level) {
		//? if >=26.1 {
		return level.getWeatherData().getRainTime();
		//? } else {
		/*return levelData(level).getRainTime();
		*///? }
	}

	public static void setRainTime(ServerLevel level, int ticks) {
		//? if >=26.1 {
		level.getWeatherData().setRainTime(ticks);
		//? } else {
		/*levelData(level).setRainTime(ticks);
		*///? }
	}

	public static int getThunderTime(ServerLevel level) {
		//? if >=26.1 {
		return level.getWeatherData().getThunderTime();
		//? } else {
		/*return levelData(level).getThunderTime();
		*///? }
	}

	public static void setThunderTime(ServerLevel level, int ticks) {
		//? if >=26.1 {
		level.getWeatherData().setThunderTime(ticks);
		//? } else {
		/*levelData(level).setThunderTime(ticks);
		*///? }
	}

	public static boolean isRainingFlag(ServerLevel level) {
		//? if >=26.1 {
		WeatherData data = level.getWeatherData();
		return data.isRaining();
		//? } else {
		/*return levelData(level).isRaining();
		*///? }
	}

	public static void setRainingFlag(ServerLevel level, boolean raining) {
		//? if >=26.1 {
		level.getWeatherData().setRaining(raining);
		//? } else {
		/*levelData(level).setRaining(raining);
		*///? }
	}

	public static boolean isThunderingFlag(ServerLevel level) {
		//? if >=26.1 {
		return level.getWeatherData().isThundering();
		//? } else {
		/*return levelData(level).isThundering();
		*///? }
	}

	public static void setThunderingFlag(ServerLevel level, boolean thundering) {
		//? if >=26.1 {
		level.getWeatherData().setThundering(thundering);
		//? } else {
		/*levelData(level).setThundering(thundering);
		*///? }
	}

	//? if <26.1 {
	/*private static ServerLevelData levelData(ServerLevel level) {
		return ((ServerLevelWeatherAccess) level).weatherregulator$getServerLevelData();
	}
	*///? }

	/**
	 * Localized text that degrades cleanly to English on vanilla clients that do not have
	 * Weather Regulator installed.
	 */
	public static MutableComponent text(String key, String fallback, Object... args) {
		return Component.translatableWithFallback(key, fallback, args);
	}

	public static MutableComponent translatable(String key) {
		return Component.translatable(key);
	}

	public static MutableComponent literal(String text) {
		return Component.literal(text);
	}
}
