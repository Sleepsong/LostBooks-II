package toast.lostbooks.mixin;

import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import toast.lostbooks.text.TextHooks;

@Mixin(ServerPlayer.class)
abstract class ServerPlayerMixin {
	@ModifyVariable(method = "sendSystemMessage(Lnet/minecraft/network/chat/Component;Z)V", at = @At("HEAD"), argsOnly = true)
	private Component lostbooks$resolveAdLibs(Component message) {
		return TextHooks.systemMessage((ServerPlayer) (Object) this, message);
	}
}
