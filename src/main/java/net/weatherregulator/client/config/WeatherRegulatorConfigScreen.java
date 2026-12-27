package net.weatherregulator.client.config;

import net.minecraft.client.gui.screens.Screen;
import net.weatherregulator.compat.Compat;

/**
 * Config screen entry point: uses Cloth Config when installed and supported on the active loader,
 * and seamlessly falls back to {@link NativeConfigScreen} otherwise.
 */
public final class WeatherRegulatorConfigScreen {
	private WeatherRegulatorConfigScreen() {
	}

	public static Screen create(Screen parent) {
		//? if cloth_config {
		if (Compat.isClothConfigLoaded()) {
			return ClothConfigScreenFactory.create(parent);
		}
		//? }
		return new NativeConfigScreen(parent);
	}
}
