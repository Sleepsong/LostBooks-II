package toast.lostbooks.mixin;

import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import toast.lostbooks.text.TextHooks;

@Mixin(Entity.class)
abstract class EntityMixin {
	@ModifyVariable(method = "setCustomName", at = @At("HEAD"), argsOnly = true)
	private Component lostbooks$resolveAdLibs(Component name) {
		return TextHooks.entityName((Entity) (Object) this, name);
	}
}
