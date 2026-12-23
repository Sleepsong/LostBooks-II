package toast.lostbooks.mixin;

import net.minecraft.core.BlockPos;
import net.minecraft.server.network.FilteredText;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.SignBlockEntity;
import net.minecraft.world.level.block.entity.SignText;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import toast.lostbooks.text.TextHooks;

import java.util.List;

@Mixin(SignBlockEntity.class)
abstract class SignBlockEntityMixin {
	/** Whether the text of this sign has been checked since it was last loaded. */
	@Unique
	private boolean lostbooks$checked;

	/** Called when a player has finished editing the sign. */
	@Inject(method = "setMessages", at = @At("RETURN"), cancellable = true)
	private void lostbooks$resolveAdLibs(Player player, List<FilteredText> lines, SignText text, CallbackInfoReturnable<SignText> callback) {
		SignText written = callback.getReturnValue();
		SignText resolved = TextHooks.sign((SignBlockEntity) (Object) this, player, written);
		if (resolved != written) {
			callback.setReturnValue(resolved);
		}
	}

	/** Called for each side of the sign when it is loaded or changed by a command. */
	@Inject(method = "loadLines", at = @At("HEAD"))
	private void lostbooks$linesLoaded(SignText text, CallbackInfoReturnable<SignText> callback) {
		this.lostbooks$checked = false;
	}

	/** Words are looked up in the world, which is not possible before the sign is part of it. */
	@Inject(method = "tick", at = @At("HEAD"))
	private static void lostbooks$checkSign(Level level, BlockPos pos, BlockState state, SignBlockEntity sign, CallbackInfo callback) {
		SignBlockEntityMixin self = (SignBlockEntityMixin) (Object) sign;
		if (!self.lostbooks$checked && !level.isClientSide) {
			self.lostbooks$checked = true;
			TextHooks.signLoaded(sign);
		}
	}
}
