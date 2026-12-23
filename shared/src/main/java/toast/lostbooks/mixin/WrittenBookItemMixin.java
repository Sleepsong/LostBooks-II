package toast.lostbooks.mixin;

import net.minecraft.commands.CommandSourceStack;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.WrittenBookItem;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import toast.lostbooks.BookHooks;

/** Resolves all pages together before vanilla does so one by one. Only relevant for books which never were in an inventory. */
@Mixin(WrittenBookItem.class)
abstract class WrittenBookItemMixin {
	@Inject(method = "resolveBookComponents", at = @At("HEAD"))
	private static void lostbooks$resolveAdLibs(ItemStack book, CommandSourceStack source, Player player, CallbackInfoReturnable<Boolean> callback) {
		BookHooks.resolveText(book, player);
	}
}
