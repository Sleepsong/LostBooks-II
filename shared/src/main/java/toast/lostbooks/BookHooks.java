package toast.lostbooks;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameRules;
import toast.lostbooks.config.LostBooksConfig;
import toast.lostbooks.core.adlib.SpecialWords;
import toast.lostbooks.library.BookFinder;
import toast.lostbooks.library.BookInfo;
import toast.lostbooks.platform.BookStacks;
import toast.lostbooks.platform.Platform;
import toast.lostbooks.text.AdLibText;
import toast.lostbooks.text.GameWords;

import java.util.function.Consumer;

/** Everything that happens to books during the game. All methods are called on the server only. */
public final class BookHooks {
	private BookHooks() {}

	/** Called when a mob drops its loot. */
	public static void mobDrops(LivingEntity mob, DamageSource source, boolean recentlyHit, Consumer<ItemEntity> drops) {
		if (!recentlyHit || !(mob.level() instanceof ServerLevel level) || !level.getGameRules().getBoolean(GameRules.RULE_DOMOBLOOT)
				|| level.random.nextDouble() >= LostBooksConfig.dropRate.getAsDouble())
			return;
		ServerPlayer killer = source != null && source.getEntity() instanceof ServerPlayer player ? player
				: mob.getKillCredit() instanceof ServerPlayer player ? player : null;
		ItemStack book = BookFinder.forDrop(level, mob, killer);
		if (!book.isEmpty()) {
			ItemEntity drop = new ItemEntity(level, mob.getX(), mob.getY(), mob.getZ(), book);
			drop.setDefaultPickUpDelay();
			drops.accept(drop);
		}
	}

	/** Returns whether the player must not pick up the item, since they already know this unique book. */
	public static boolean isPickupDenied(ServerPlayer player, ItemStack stack) {
		if (!stack.is(Items.WRITTEN_BOOK) || !LostBooksConfig.uniqueBlackouts.getAsBoolean() || !LostBooksConfig.hardUniqueBlackouts.getAsBoolean())
			return false;
		BookInfo info = BookStacks.info(stack);
		return info.fresh() && info.isUnique() && Platform.records(player.getServer()).hasFound(player.getUUID(), info.path());
	}

	/**
	 * Called whenever a slot of a player's inventory has changed.
	 *
	 * @param changed a copy of the new content, which is why the actual item has to be found first
	 */
	public static void inventoryChanged(ServerPlayer player, Inventory inventory, ItemStack changed) {
		if (changed.isEmpty() || !isNewBook(changed) && !hasUnresolvedText(changed))
			return;
		for (int i = 0; i < inventory.getContainerSize(); i++) {
			ItemStack stack = inventory.getItem(i);
			if (ItemStack.matches(stack, changed)) {
				if (isNewBook(stack)) {
					claim(player, stack);
				}
				resolveText(stack, player);
			}
		}
	}

	private static boolean isNewBook(ItemStack stack) {
		return stack.is(Items.WRITTEN_BOOK) && BookStacks.info(stack).fresh();
	}

	/** Marks a new book as found by the player. */
	public static void claim(ServerPlayer player, ItemStack stack) {
		BookInfo info = BookStacks.info(stack);
		if (info.isUnique()) {
			Platform.records(player.getServer()).markAsFound(player.getUUID(), info.path());
		}
		BookStacks.setInfo(stack, info.claimed());
	}

	private static boolean hasUnresolvedText(ItemStack stack) {
		// The text of these is not final yet. Name tags pass it on to a mob, while the other one is still being written.
		return !stack.isEmpty() && !stack.is(Items.NAME_TAG) && !stack.is(Items.WRITABLE_BOOK) && LostBooksConfig.adLibItems.getAsBoolean()
				&& BookStacks.mightContainTags(stack, false);
	}

	/** Replaces the ad-lib tags in the text of an item, once and for all. */
	public static void resolveText(ItemStack stack, Entity finder) {
		if (hasUnresolvedText(stack)) {
			BookStacks.resolveText(stack, AdLibText.session(finder == null ? SpecialWords.NONE : GameWords.of(finder, true)), false);
		}
	}

	/** Called after a player has signed a book. */
	public static void bookSigned(ServerPlayer author, ItemStack book) {
		if (book.is(Items.WRITTEN_BOOK) && LostBooksConfig.adLibItems.getAsBoolean() && BookStacks.mightContainTags(book, true)) {
			BookStacks.resolveText(book, AdLibText.session(GameWords.of(author, false)), true);
		}
	}

	/** Called when a player starts reading a book, either in their hand or on a lectern. */
	public static void bookOpened(ServerPlayer player, ItemStack book) {
		if (!book.is(Items.WRITTEN_BOOK))
			return;
		BookInfo info = BookStacks.info(book);
		Platform.triggerReadBook(player, book, info.path());
		if (!info.advancement().isEmpty() && !Platform.grantAdvancement(player, info.advancement())) {
			LostBooks.LOG.warn("Book {} refers to the unknown advancement {}", info.path(), info.advancement());
		}
	}

	/** Called when an item is about to despawn. */
	public static void itemExpires(ItemEntity entity) {
		ItemStack stack = entity.getItem();
		if (!(entity.level() instanceof ServerLevel level) || !stack.is(Items.WRITTEN_BOOK) || BookStacks.info(stack).fresh()
				|| level.random.nextDouble() >= LostBooksConfig.lostBookCaptureRate.getAsDouble())
			return;
		if (Platform.records(level.getServer()).addLostBook(stack)) {
			entity.discard();
		}
	}
}
