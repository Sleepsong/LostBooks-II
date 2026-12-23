package toast.lostbooks.library;

import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import toast.lostbooks.config.LostBooksConfig;
import toast.lostbooks.core.adlib.AdLibSession;
import toast.lostbooks.core.adlib.SpecialWords;
import toast.lostbooks.core.book.BookCategory;
import toast.lostbooks.core.book.BookNode;
import toast.lostbooks.core.book.BookRules;
import toast.lostbooks.core.book.BookSelector;
import toast.lostbooks.core.book.BookText;
import toast.lostbooks.core.book.GeneratedBook;
import toast.lostbooks.data.WorldRecords;
import toast.lostbooks.platform.BookStacks;
import toast.lostbooks.platform.Platform;
import toast.lostbooks.text.GameWords;

import java.util.concurrent.ThreadLocalRandom;
import java.util.function.ToIntFunction;

/** Decides which book is found next and creates it. Every method returns an empty stack if there is none. */
public final class BookFinder {
	private BookFinder() {}

	/** Returns a book dropped by a mob. */
	public static ItemStack forDrop(ServerLevel level, LivingEntity mob, ServerPlayer killer) {
		WorldRecords records = Platform.records(level.getServer());
		BookSelector.Conditions conditions = new BookSelector.Conditions() {
			@Override
			public boolean allows(BookRules rules) {
				return EntityFilter.canDrop(mob, rules);
			}

			@Override
			public boolean isUsedUp(String path) {
				return LostBooksConfig.uniqueBlackouts.getAsBoolean() && isKnownByEveryone(level.getServer(), records, path);
			}

			@Override
			public boolean isKnown(String path) {
				return killer != null && LostBooksConfig.uniqueBlackouts.getAsBoolean() ? records.hasFound(killer.getUUID(), path) : this.isUsedUp(path);
			}
		};
		BookRules lostRules = BookRules.parse(LostBooksConfig.lostBookWhitelist.get(), LostBooksConfig.lostBookBlacklist.get(), LostBooksConfig.lostBookBiomes.get());
		boolean lost = records.hasLostBooks() && EntityFilter.canDrop(mob, lostRules);
		return find(LostBooksConfig::weight, LostBooksConfig.adaptiveDrops.getAsBoolean(), conditions, lost, mob, records);
	}

	/** Returns the book hidden below the dust of a dusty book. */
	public static ItemStack forDustyBook(ServerPlayer player) {
		WorldRecords records = Platform.records(player.getServer());
		BookSelector.Conditions conditions = new BookSelector.Conditions() {
			@Override
			public boolean allows(BookRules rules) {
				return true;
			}

			@Override
			public boolean isUsedUp(String path) {
				return LostBooksConfig.uniqueBlackouts.getAsBoolean() && records.hasFound(player.getUUID(), path);
			}
		};
		return find(LostBooksConfig::weight, LostBooksConfig.adaptiveDrops.getAsBoolean(), conditions, records.hasLostBooks(), player, records);
	}

	/**
	 * Returns a book sold by a villager.
	 *
	 * @param trader may be null or belong to an incomplete client world, as some mods display all possible trades
	 */
	public static ItemStack forTrade(Entity trader) {
		// Never take lost books out of the world merely to display them.
		WorldRecords records = trader != null && trader.level() instanceof ServerLevel level ? Platform.records(level.getServer()) : null;
		BookSelector.Conditions conditions = new BookSelector.Conditions() {
			@Override
			public boolean allows(BookRules rules) {
				return rules.canBuy();
			}

			@Override
			public boolean isUsedUp(String path) {
				return false;
			}
		};
		ToIntFunction<BookCategory> weights = category -> category == BookCategory.UNIQUE && !LostBooksConfig.sellUnique.getAsBoolean()
				|| category == BookCategory.LOST && !LostBooksConfig.sellLost.getAsBoolean() ? 0 : LostBooksConfig.weight(category);
		ItemStack book = find(weights, true, conditions, records != null && records.hasLostBooks(), trader, records);
		if (!book.isEmpty()) {
			BookStacks.setInfo(book, BookStacks.info(book).claimed());
		}
		return book;
	}

	private static ItemStack find(ToIntFunction<BookCategory> weights, boolean adaptive, BookSelector.Conditions conditions, boolean hasLostBooks,
			Entity finder, WorldRecords records) {
		ThreadLocalRandom random = ThreadLocalRandom.current();
		BookSelector.Choice choice = new BookSelector(Libraries.books(), weights, adaptive, random).choose(conditions, hasLostBooks);
		if (choice == null)
			return ItemStack.EMPTY;
		return choice.category() == BookCategory.LOST ? records.takeLostBook(random) : create(choice.book(), finder);
	}

	/** Creates the given book. All ad-lib tags are replaced once and for all. */
	public static ItemStack create(BookNode.Book book, Entity finder) {
		boolean unique = book.path().startsWith(BookCategory.UNIQUE.folder + "/");
		BookText text = book.text();
		boolean adLib = book.path().startsWith(BookCategory.AD_LIB.folder + "/");
		if (adLib || LostBooksConfig.adLibItems.getAsBoolean()) {
			SpecialWords words = finder == null || finder.level() == null ? SpecialWords.NONE : GameWords.of(finder, true);
			text = text.resolve(new AdLibSession(Libraries.words(), ThreadLocalRandom.current(), words,
					adLib ? AdLibSession.UnknownTags.MASH : AdLibSession.UnknownTags.KEEP));
		}
		return BookStacks.create(GeneratedBook.of(book, text, unique), unique && LostBooksConfig.markUnique.getAsBoolean());
	}

	/** Returns the book with the given path, or null. */
	public static BookNode.Book byPath(String path) {
		for (BookNode.Folder folder : Libraries.books().values()) {
			if (path.startsWith(folder.path() + "/")) {
				BookNode node = folder;
				while (node instanceof BookNode.Folder parent) {
					node = parent.children().stream().filter(child -> path.equals(child.path()) || path.startsWith(child.path() + "/")).findFirst().orElse(null);
				}
				return node != null && node.path().equals(path) ? (BookNode.Book) node : null;
			}
		}
		return null;
	}

	private static boolean isKnownByEveryone(MinecraftServer server, WorldRecords records, String path) {
		if (server.getPlayerList().getPlayers().isEmpty())
			return false;
		for (ServerPlayer player : server.getPlayerList().getPlayers()) {
			if (!records.hasFound(player.getUUID(), path))
				return false;
		}
		return true;
	}
}
