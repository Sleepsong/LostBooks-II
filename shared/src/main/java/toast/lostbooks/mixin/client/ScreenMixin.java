package toast.lostbooks.mixin.client;

import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.BookEditScreen;
import net.minecraft.client.gui.screens.inventory.BookViewScreen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import toast.lostbooks.config.LostBooksConfig;

/** The book screens do not override this method, so it can only be changed here. */
@Mixin(Screen.class)
abstract class ScreenMixin {
	@Inject(method = "isPauseScreen", at = @At("HEAD"), cancellable = true)
	private void lostbooks$readWithoutPausing(CallbackInfoReturnable<Boolean> callback) {
		Object self = this;
		if ((self instanceof BookViewScreen || self instanceof BookEditScreen) && !LostBooksConfig.pauseWhileReading.getAsBoolean()) {
			callback.setReturnValue(false);
		}
	}
}
