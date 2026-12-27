package net.weatherregulator.client;

//? if fabric {
import net.fabricmc.api.ClientModInitializer;
//? } else if forge {
/*import net.minecraftforge.client.ConfigScreenHandler;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
*///? } else if neoforge {
/*import net.neoforged.fml.ModContainer;
import net.neoforged.neoforge.client.gui.IConfigScreenFactory;
*///? }
import net.minecraft.client.Minecraft;
import net.minecraft.server.MinecraftServer;
import net.weatherregulator.WeatherRegulatorMod;
import net.weatherregulator.client.config.WeatherRegulatorConfigScreen;
import net.weatherregulator.core.WeatherRegulatorEngine;

/**
 * Client-side initializer: registers the optional config screen (Mod Menu / Forge / NeoForge)
 * and wires live singleplayer server rescaling when saving settings in-game.
 */
//? if fabric {
public final class WeatherRegulatorModClient implements ClientModInitializer {
//? } else {
/*public final class WeatherRegulatorModClient {
*///? }
	private static void registerSaveHook() {
		WeatherRegulatorMod.onClientConfigSaved = () -> {
			Minecraft mc = Minecraft.getInstance();
			if (mc == null) {
				return;
			}
			MinecraftServer server = mc.getSingleplayerServer();
			if (server != null) {
				server.execute(() -> WeatherRegulatorEngine.applyConfigChangeToServer(server));
			}
		};
	}

	//? if fabric {
	@Override
	public void onInitializeClient() {
		registerSaveHook();
	}
	//? } else if forge {
	/*public static void initForge(FMLJavaModLoadingContext context) {
		registerSaveHook();
		context.registerExtensionPoint(ConfigScreenHandler.ConfigScreenFactory.class,
				() -> new ConfigScreenHandler.ConfigScreenFactory((mc, parent) -> WeatherRegulatorConfigScreen.create(parent)));
	}
	*///? } else if neoforge {
	/*public static void initNeoForge(ModContainer modContainer) {
		registerSaveHook();
		modContainer.registerExtensionPoint(IConfigScreenFactory.class,
				(container, parent) -> WeatherRegulatorConfigScreen.create(parent));
	}
	*///? }
}
