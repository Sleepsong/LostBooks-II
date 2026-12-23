package toast.lostbooks.mixin.compat;

import net.minecraft.client.Minecraft;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import toast.lostbooks.config.LostBooksConfig;
import toast.lostbooks.text.AdLibText;

/** Easy NPC inserts its own macros into dialogue here, every time a dialogue is opened. Without Easy NPC, this does nothing. */
@Pseudo
@Mixin(targets = "de.markusbordihn.easynpc.data.dialog.DialogUtils", remap = false)
abstract class EasyNpcDialogMixin {
	@Inject(method = {
			"parseDialogText(Ljava/lang/String;Lnet/minecraft/world/entity/LivingEntity;Lnet/minecraft/world/entity/player/Player;)Ljava/lang/String;",
			"parseDialogText(Ljava/lang/String;Lnet/minecraft/world/entity/LivingEntity;Lnet/minecraft/world/entity/player/Player;Lde/markusbordihn/easynpc/data/scoreboard/ScoreboardData;)Ljava/lang/String;" },
			at = @At("RETURN"), cancellable = true, require = 0, remap = false)
	private static void lostbooks$resolveAdLibs(CallbackInfoReturnable<String> callback) {
		String text = callback.getReturnValue();
		if (text != null && LostBooksConfig.adLibDialogue.getAsBoolean()) {
			String resolved = AdLibText.resolveDisplayed(text, Minecraft.getInstance().player);
			if (!resolved.equals(text)) {
				callback.setReturnValue(resolved);
			}
		}
	}
}
