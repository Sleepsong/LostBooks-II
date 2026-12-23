package toast.lostbooks.core.book;

import java.util.List;

/**
 * Decides where a book can be found.
 *
 * @param whitelist entities which drop the book, empty for the default (hostile mobs, NPCs and merchants)
 * @param blacklist entities which never drop the book
 * @param biomes    biomes in which the book is dropped, empty for all of them
 * @param canBuy    whether librarians sell the book
 */
public record BookRules(List<String> whitelist, List<String> blacklist, List<String> biomes, boolean canBuy) {
	public static final BookRules DEFAULT = new BookRules(List.of(), List.of(), List.of(), true);

	public static BookRules parse(String whitelist, String blacklist, String biomes) {
		return new BookRules(Properties.splitList(whitelist), Properties.splitList(blacklist), Properties.splitList(biomes), true);
	}

	BookRules with(Properties properties) {
		return new BookRules(properties.list("whitelist", this.whitelist), properties.list("blacklist", this.blacklist),
				properties.list("biomes", this.biomes), properties.bool("can_buy", this.canBuy));
	}
}
