package toast.lostbooks.mixin;

import net.minecraft.advancements.critereon.InventoryChangeTrigger;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import toast.lostbooks.BookHooks;

/** Called for every changed inventory slot, no matter whether an item was picked up, traded, taken out of a chest or given by a command. */
@Mixin(InventoryChangeTrigger.class)
abstract class InventoryChangeTriggerMixin {
	@Inject(method = "trigger(Lnet/minecraft/server/level/ServerPlayer;Lnet/minecraft/world/entity/player/Inventory;Lnet/minecraft/world/item/ItemStack;)V", at = @At("HEAD"))
	private void lostbooks$inventoryChanged(ServerPlayer player, Inventory inventory, ItemStack stack, CallbackInfo callback) {
		BookHooks.inventoryChanged(player, inventory, stack);
	}
}
