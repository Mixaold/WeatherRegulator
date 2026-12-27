package net.weatherregulator.client.config;

//? if fabric {
import com.terraformersmc.modmenu.api.ConfigScreenFactory;
import com.terraformersmc.modmenu.api.ModMenuApi;

/**
 * Optional Mod Menu integration. Compile-time-only dependency: never loaded unless Mod Menu is
 * installed at runtime.
 */
public final class WeatherRegulatorModMenu implements ModMenuApi {
	@Override
	public ConfigScreenFactory<?> getModConfigScreenFactory() {
		return WeatherRegulatorConfigScreen::create;
	}
}
//? }
