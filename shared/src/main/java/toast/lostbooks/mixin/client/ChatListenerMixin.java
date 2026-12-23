package toast.lostbooks.mixin.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.chat.ChatListener;
import net.minecraft.network.chat.Component;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import toast.lostbooks.config.LostBooksConfig;
import toast.lostbooks.text.AdLibText;

/** Messages consisting of translated text, which includes everything said by the villagers of MCA. */
@Mixin(ChatListener.class)
abstract class ChatListenerMixin {
	@ModifyVariable(method = "handleSystemMessage", at = @At("HEAD"), argsOnly = true)
	private Component lostbooks$resolveAdLibs(Component message) {
		// If there are tags outside of the language files, the server has seen them and left them alone on purpose.
		if (!LostBooksConfig.adLibDialogue.getAsBoolean() || AdLibText.mightContainTags(message))
			return message;
		return AdLibText.resolveDisplayed(message, Minecraft.getInstance().player);
	}
}
