package toast.lostbooks.library;

import java.util.regex.Pattern;

/**
 * Conditions of the criterion {@code lostbooks:read_book}. Empty strings match everything and an asterisk stands for any
 * text.
 *
 * @param book the path of the book, e.g. {@code unique/higgins/*}
 */
public record ReadBookFilter(String book, String title, String author) {
	public static final ReadBookFilter ANY = new ReadBookFilter("", "", "");

	public boolean matches(String path, String title, String author) {
		return matches(this.book, path) && matches(this.title, title) && matches(this.author, author);
	}

	private static boolean matches(String pattern, String text) {
		if (pattern.isEmpty() || pattern.equals(text))
			return true;
		return pattern.indexOf('*') >= 0
				&& Pattern.compile(Pattern.quote(pattern).replace("*", "\\E.*\\Q"), Pattern.DOTALL).matcher(text).matches();
	}
}
