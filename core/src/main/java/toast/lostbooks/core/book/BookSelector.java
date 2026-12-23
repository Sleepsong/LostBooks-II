package toast.lostbooks.core.book;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Predicate;
import java.util.function.ToIntFunction;
import java.util.random.RandomGenerator;

/** Chooses the next book to be found. */
public final class BookSelector {
	/** Decides which books are currently available. */
	public interface Conditions {
		/** Whether the book can be obtained here at all. */
		boolean allows(BookRules rules);

		/** Whether there is no point in handing out this unique book, since everyone involved already knows it. */
		boolean isUsedUp(String path);

		/** Whether the finder knows this unique book. Books of a series are found one after another. */
		default boolean isKnown(String path) {
			return this.isUsedUp(path);
		}
	}

	/**
	 * The outcome. Either a book, or the category of lost books, whose content only the game knows, or nothing.
	 *
	 * @param book null for a lost book
	 */
	public record Choice(BookCategory category, BookNode.Book book) {}

	private final Map<BookCategory, BookNode.Folder> books;
	private final ToIntFunction<BookCategory> categoryWeight;
	private final boolean adaptive;
	private final RandomGenerator random;

	/**
	 * @param categoryWeight the weight of each category, 0 disables it
	 * @param adaptive       whether used up unique books are substituted by books of other categories, instead of increasing
	 *                       the chance to find the remaining unique books
	 */
	public BookSelector(Map<BookCategory, BookNode.Folder> books, ToIntFunction<BookCategory> categoryWeight, boolean adaptive, RandomGenerator random) {
		this.books = new EnumMap<>(BookCategory.class);
		this.books.putAll(books);
		this.categoryWeight = categoryWeight;
		this.adaptive = adaptive;
		this.random = random;
	}

	/** Returns null if there is no suitable book. */
	public Choice choose(Conditions conditions, boolean hasLostBooks) {
		List<BookCategory> candidates = new ArrayList<>(4);
		Map<BookCategory, Availability> availability = new EnumMap<>(BookCategory.class);
		for (BookCategory category : BookCategory.values()) {
			if (this.categoryWeight.applyAsInt(category) <= 0) {
				continue;
			}
			if (category == BookCategory.LOST) {
				if (hasLostBooks) {
					candidates.add(category);
				}
				continue;
			}
			BookNode.Folder folder = this.books.get(category);
			if (folder == null) {
				continue;
			}
			Availability available = new Availability(conditions, category == BookCategory.UNIQUE && !this.adaptive);
			if (available.test(folder)) {
				candidates.add(category);
				availability.put(category, available);
			}
		}

		while (!candidates.isEmpty()) {
			BookCategory category = this.weighted(candidates, this.categoryWeight, candidate -> true);
			if (category == BookCategory.LOST)
				return new Choice(category, null);
			BookNode.Book book = this.pick(this.books.get(category), availability.get(category), conditions, category);
			if (book != null)
				return new Choice(category, book);
			candidates.remove(category);
		}
		return null;
	}

	private BookNode.Book pick(BookNode node, Availability available, Conditions conditions, BookCategory category) {
		while (node instanceof BookNode.Folder folder) {
			if (folder.inOrder()) {
				List<BookNode> useful = folder.children().stream().filter(available)
						.filter(child -> !(child instanceof BookNode.Book book) || !conditions.isUsedUp(book.path())).toList();
				// If the finder has the whole series already, it is still useful for somebody else.
				node = useful.stream().filter(child -> !(child instanceof BookNode.Book book) || !conditions.isKnown(book.path()))
						.findFirst().orElse(useful.isEmpty() ? null : useful.get(0));
			}
			else {
				node = this.weighted(folder.children(), BookNode::weight, available);
			}
		}
		BookNode.Book book = (BookNode.Book) node;
		return book == null || category == BookCategory.UNIQUE && conditions.isUsedUp(book.path()) ? null : book;
	}

	private <T> T weighted(List<T> items, ToIntFunction<? super T> weight, Predicate<? super T> filter) {
		List<T> valid = new ArrayList<>(items.size());
		long total = 0;
		for (T item : items) {
			if (weight.applyAsInt(item) > 0 && filter.test(item)) {
				valid.add(item);
				total += weight.applyAsInt(item);
			}
		}
		if (total == 0)
			return null;
		long roll = this.random.nextLong(total);
		for (T item : valid) {
			roll -= weight.applyAsInt(item);
			if (roll < 0)
				return item;
		}
		throw new AssertionError();
	}

	/** Remembers which nodes contain suitable books, as checking entities and biomes repeatedly would be a waste. */
	private static final class Availability implements Predicate<BookNode> {
		private final Conditions conditions;
		private final boolean excludeUsedUp;
		private final Map<BookNode, Boolean> folders = new java.util.IdentityHashMap<>();
		private final Map<BookRules, Boolean> rules = new HashMap<>();

		Availability(Conditions conditions, boolean excludeUsedUp) {
			this.conditions = conditions;
			this.excludeUsedUp = excludeUsedUp;
		}

		@Override
		public boolean test(BookNode node) {
			if (node.weight() <= 0)
				return false;
			if (node instanceof BookNode.Book book)
				return this.rules.computeIfAbsent(book.rules(), this.conditions::allows)
						&& !(this.excludeUsedUp && this.conditions.isUsedUp(book.path()));
			Boolean known = this.folders.get(node);
			if (known == null) {
				known = ((BookNode.Folder) node).children().stream().anyMatch(this);
				this.folders.put(node, known);
			}
			return known;
		}
	}
}
