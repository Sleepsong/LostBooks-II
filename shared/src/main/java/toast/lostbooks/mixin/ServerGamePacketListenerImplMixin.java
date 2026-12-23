package toast.lostbooks.mixin;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.FilteredText;
import net.minecraft.server.network.ServerGamePacketListenerImpl;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import toast.lostbooks.BookHooks;

import java.util.List;

@Mixin(ServerGamePacketListenerImpl.class)
abstract class ServerGamePacketListenerImplMixin {
	@Shadow
	public ServerPlayer player;

	@Inject(method = "signBook", at = @At("TAIL"))
	private void lostbooks$bookSigned(FilteredText title, List<FilteredText> pages, int slot, CallbackInfo callback) {
		BookHooks.bookSigned(this.player, this.player.getInventory().getItem(slot));
	}
}
