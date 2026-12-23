package toast.lostbooks.mixin.compat;

import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import toast.lostbooks.config.LostBooksConfig;
import toast.lostbooks.text.AdLibText;

/**
 * The dialogue screen of MCA Reborn. Its method is called once for every line of dialogue. The type of its parameter depends
 * on the version of MCA, so only one of these two applies. Without MCA, this does nothing.
 */
@Pseudo
@Mixin(targets = {
		"net.conczin.mca.client.gui.InteractScreen", // since 7.7
		"net.mca.client.gui.InteractScreen",
		// The files for 1.20.1 support several mod loaders, whose classes have been moved to different packages.
		"forge.net.conczin.mca.client.gui.InteractScreen",
		"forge.net.mca.client.gui.InteractScreen" }, remap = false)
abstract class McaInteractScreenMixin {
	@ModifyVariable(method = "setLastPhrase", at = @At("HEAD"), argsOnly = true, ordinal = 0, require = 0, remap = false)
	private Component lostbooks$resolveAdLibs(Component phrase) {
		return lostbooks$resolve(phrase);
	}

	@ModifyVariable(method = "setLastPhrase", at = @At("HEAD"), argsOnly = true, ordinal = 0, require = 0, remap = false)
	private MutableComponent lostbooks$resolveMutableAdLibs(MutableComponent phrase) {
		Component resolved = lostbooks$resolve(phrase);
		return resolved instanceof MutableComponent mutable ? mutable : resolved.copy();
	}

	@Unique
	private static Component lostbooks$resolve(Component phrase) {
		return LostBooksConfig.adLibDialogue.getAsBoolean() ? AdLibText.resolveDisplayed(phrase, Minecraft.getInstance().player) : phrase;
	}
}
