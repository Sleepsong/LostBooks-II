package toast.lostbooks.core.book;

import java.util.List;

/** A finished book, ready to be turned into an item. */
public record GeneratedBook(String path, String title, String author, List<String> pages, String advancement, boolean unique) {
	/** The most characters vanilla accepts as title of a written book. */
	public static final int MAX_TITLE_LENGTH = 32;

	public static GeneratedBook of(BookNode.Book book, BookText text, boolean unique) {
		String title = text.title().isBlank() ? "Untitled" : text.title();
		return new GeneratedBook(book.path(), title, text.author(), PageLayout.paginate(text.body()), book.advancement(), unique);
	}

	/** Shortens a title without cutting a character or formatting code in half. */
	public static String shortenTitle(String title) {
		if (title.length() <= MAX_TITLE_LENGTH)
			return title;
		int end = MAX_TITLE_LENGTH - 1;
		while (Character.isHighSurrogate(title.charAt(end - 1)) || title.charAt(end - 1) == '\u00a7') {
			end--;
		}
		return title.substring(0, end).stripTrailing() + "\u2026";
	}
}
