package net.weatherregulator.compat;

//? if <26.1 {
/*import net.minecraft.world.level.storage.ServerLevelData;
*///? }

/**
 * Bridge interface implemented by {@link net.weatherregulator.mixin.ServerLevelWeatherMixin}
 * so {@link Compat} can read/write weather timers on pre-26.1 versions where weather lives
 * on {@code ServerLevel.serverLevelData}.
 */
public interface ServerLevelWeatherAccess {
	//? if <26.1 {
	/*ServerLevelData weatherregulator$getServerLevelData();
	*///? }
}
