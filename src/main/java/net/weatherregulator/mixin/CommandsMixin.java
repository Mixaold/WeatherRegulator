package net.weatherregulator.mixin;

import com.mojang.brigadier.CommandDispatcher;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.weatherregulator.command.WeatherRegulatorCommand;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Registers {@code /weatherreg} and {@code /wreg} directly on vanilla's command dispatcher so the
 * mod requires zero loader command APIs (no Fabric API dependency).
 */
@Mixin(Commands.class)
public final class CommandsMixin {
	@Shadow
	@Final
	private CommandDispatcher<CommandSourceStack> dispatcher;

	@Inject(method = "<init>", at = @At("RETURN"))
	private void weatherregulator$registerCommands(CallbackInfo ci) {
		WeatherRegulatorCommand.register(this.dispatcher);
	}
}
