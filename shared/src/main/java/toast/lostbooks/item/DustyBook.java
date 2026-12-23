package toast.lostbooks.item;

import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.stats.Stats;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import toast.lostbooks.BookHooks;
import toast.lostbooks.library.BookFinder;

/** Turns into a random book when used. */
public abstract class DustyBook extends Item {
	protected static final String TOOLTIP = "item.lostbooks.random_book.tooltip";

	protected DustyBook() {
		super(new Properties().stacksTo(16));
	}

	@Override
	public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
		ItemStack stack = player.getItemInHand(hand);
		if (!(player instanceof ServerPlayer serverPlayer))
			return InteractionResultHolder.consume(stack);

		ItemStack book = BookFinder.forDustyBook(serverPlayer);
		if (book.isEmpty()) {
			serverPlayer.displayClientMessage(Component.translatable("item.lostbooks.random_book.empty"), true);
			return InteractionResultHolder.fail(stack);
		}
		BookHooks.claim(serverPlayer, book);
		serverPlayer.awardStat(Stats.ITEM_USED.get(this));
		level.playSound(null, player.blockPosition(), SoundEvents.BOOK_PAGE_TURN, player.getSoundSource(), 1.0F, 0.8F);
		if (!player.getAbilities().instabuild) {
			player.getCooldowns().addCooldown(this, 20);
			stack.shrink(1);
			if (stack.isEmpty())
				return InteractionResultHolder.success(book);
		}
		if (!player.getInventory().add(book)) {
			player.drop(book, false);
		}
		return InteractionResultHolder.success(stack);
	}
}
