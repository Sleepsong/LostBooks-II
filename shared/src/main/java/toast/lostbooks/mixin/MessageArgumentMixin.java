package toast.lostbooks.mixin;

import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.arguments.MessageArgument;
import net.minecraft.network.chat.Component;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import toast.lostbooks.text.TextHooks;

/** The messages of /say, /msg, /me and /teammsg. */
@Mixin(MessageArgument.Message.class)
abstract class MessageArgumentMixin {
	@Inject(method = "resolveComponent", at = @At("RETURN"), cancellable = true)
	private void lostbooks$resolveAdLibs(CommandSourceStack source, CallbackInfoReturnable<Component> callback) {
		Component message = callback.getReturnValue();
		Component resolved = TextHooks.commandMessage(source, message);
		if (resolved != message) {
			callback.setReturnValue(resolved);
		}
	}
}
