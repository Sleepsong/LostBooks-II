package toast.lostbooks.trade;

import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.npc.VillagerTrades;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.trading.MerchantOffer;
import toast.lostbooks.config.LostBooksConfig;
import toast.lostbooks.library.BookFinder;
import toast.lostbooks.platform.Platform;

import java.util.List;

/** Offers of novice librarians. Null means that this offer is not available. */
public final class BookTrades {
	public static final List<VillagerTrades.ItemListing> LIBRARIAN = List.of(BookTrades::randomBook, BookTrades::dustyBook);

	private BookTrades() {}

	private static MerchantOffer randomBook(Entity trader, RandomSource random) {
		if (random.nextDouble() >= LostBooksConfig.tradeChance.getAsDouble())
			return null;
		ItemStack book = BookFinder.forTrade(trader);
		if (book.isEmpty())
			return null;
		int min = LostBooksConfig.minBookCost.getAsInt();
		int max = Math.max(min, LostBooksConfig.maxBookCost.getAsInt());
		return Platform.createOffer(min + random.nextInt(max - min + 1), book, 8, 2);
	}

	private static MerchantOffer dustyBook(Entity trader, RandomSource random) {
		if (!LostBooksConfig.sellDustyBook.getAsBoolean())
			return null;
		return Platform.createOffer(7 + random.nextInt(5), new ItemStack(Platform.dustyBook()), 8, 2);
	}
}
