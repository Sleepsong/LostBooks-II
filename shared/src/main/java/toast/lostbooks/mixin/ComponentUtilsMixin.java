package toast.lostbooks.mixin;

import net.minecraft.commands.CommandSourceStack;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentUtils;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import toast.lostbooks.text.TextHooks;

/** Vanilla inserts selectors and scores here, which happens exactly once for every text created by commands or data packs. */
@Mixin(ComponentUtils.class)
abstract class ComponentUtilsMixin {
	@Inject(method = "updateForEntity(Lnet/minecraft/commands/CommandSourceStack;Lnet/minecraft/network/chat/Component;Lnet/minecraft/world/entity/Entity;I)Lnet/minecraft/network/chat/MutableComponent;", at = @At("RETURN"), cancellable = true)
	private static void lostbooks$resolveAdLibs(CommandSourceStack source, Component component, Entity entity, int depth, CallbackInfoReturnable<MutableComponent> callback) {
		if (depth == 0) {
			MutableComponent text = callback.getReturnValue();
			MutableComponent resolved = TextHooks.dynamicText(source, entity, text);
			if (resolved != text) {
				callback.setReturnValue(resolved);
			}
		}
	}
}
