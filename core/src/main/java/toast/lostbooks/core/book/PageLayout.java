package toast.lostbooks.core.book;

import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.List;

/**
 * Splits texts into book pages the same way the book screen wraps them. The server has no access to fonts, so the size of
 * all characters of the default font is included in the mod.
 */
public final class PageLayout {
	/** Dimensions of a page in the vanilla book screen. */
	public static final int PAGE_WIDTH = 114;
	public static final int PAGE_LINES = 14;
	/** The most pages vanilla allows in a written book. */
	public static final int MAX_PAGES = 100;

	private static final char SECTION = '\u00a7';
	/** The characters in the order of {@link #CHAR_WIDTHS}. */
	private static final String CHARACTERS = "\u00c0\u00c1\u00c2\u00c8\u00ca\u00cb\u00cd\u00d3\u00d4\u00d5\u00da\u00df\u00e3\u00f5\u011f\u0130\u0131\u0152\u0153\u015e\u015f\u0174\u0175\u017e\u0207\u0000\u0000\u0000\u0000\u0000\u0000\u0000 !\"#$%&\'()*+,-./0123456789:;<=>?@ABCDEFGHIJKLMNOPQRSTUVWXYZ[\\]^_`abcdefghijklmnopqrstuvwxyz{|}~\u0000\u00c7\u00fc\u00e9\u00e2\u00e4\u00e0\u00e5\u00e7\u00ea\u00eb\u00e8\u00ef\u00ee\u00ec\u00c4\u00c5\u00c9\u00e6\u00c6\u00f4\u00f6\u00f2\u00fb\u00f9\u00ff\u00d6\u00dc\u00f8\u00a3\u00d8\u00d7\u0192\u00e1\u00ed\u00f3\u00fa\u00f1\u00d1\u00aa\u00ba\u00bf\u00ae\u00ac\u00bd\u00bc\u00a1\u00ab\u00bb\u2591\u2592\u2593\u2502\u2524\u2561\u2562\u2556\u2555\u2563\u2551\u2557\u255d\u255c\u255b\u2510\u2514\u2534\u252c\u251c\u2500\u253c\u255e\u255f\u255a\u2554\u2569\u2566\u2560\u2550\u256c\u2567\u2568\u2564\u2565\u2559\u2558\u2552\u2553\u256b\u256a\u2518\u250c\u2588\u2584\u258c\u2590\u2580\u03b1\u03b2\u0393\u03c0\u03a3\u03c3\u03bc\u03c4\u03a6\u0398\u03a9\u03b4\u221e\u2205\u2208\u2229\u2261\u00b1\u2265\u2264\u2320\u2321\u00f7\u2248\u00b0\u2219\u00b7\u221a\u207f\u00b2\u25a0\u0000";
	private static final byte[] CHAR_WIDTHS = load("/lostbooks/charWidths.bin", 256);
	/** Start and end column (in upper and lower nibble) of every other character. */
	private static final byte[] GLYPH_WIDTHS = load("/lostbooks/glyphWidths.bin", 65536);

	private PageLayout() {}

	private static byte[] load(String resource, int size) {
		try (InputStream in = PageLayout.class.getResourceAsStream(resource)) {
			byte[] bytes = in == null ? new byte[0] : in.readAllBytes();
			if (bytes.length != size)
				throw new IllegalStateException("Damaged mod file, " + resource + " is missing or incomplete");
			return bytes;
		}
		catch (IOException ex) {
			throw new IllegalStateException("Damaged mod file, can not read " + resource, ex);
		}
	}

	/** Splits the text into pages. Form feeds start a new page and reset the formatting. */
	public static List<String> paginate(String text) {
		List<String> pages = new ArrayList<>();
		String[] sections = text.split("\f", -1);
		for (int i = 0; i < sections.length; i++) {
			if (i == sections.length - 1 && i > 0 && sections[i].isBlank()) {
				break; // Just a form feed at the end of the file.
			}
			paginateSection(sections[i], pages);
		}
		return pages.size() > MAX_PAGES ? new ArrayList<>(pages.subList(0, MAX_PAGES)) : pages;
	}

	private static void paginateSection(String text, List<String> pages) {
		String pageFormat = "";
		String lineFormat = "";
		int pageStart = 0;
		int lineStart = 0;
		int lines = 0;
		while (lineStart < text.length()) {
			if (lines == PAGE_LINES) {
				pages.add(pageFormat + stripLineBreak(text.substring(pageStart, lineStart)));
				pageFormat = lineFormat;
				pageStart = lineStart;
				lines = 0;
			}
			int next = nextLine(text, lineStart, lineFormat, PAGE_WIDTH);
			lineFormat = formatAfter(lineFormat, text, lineStart, next);
			lineStart = next;
			lines++;
		}
		pages.add(pageFormat + text.substring(pageStart));
	}

	private static String stripLineBreak(String page) {
		return page.endsWith("\n") ? page.substring(0, page.length() - 1) : page;
	}

	/** Splits the text into lines of the given width in pixels. */
	public static List<String> wrap(String text, int width) {
		List<String> lines = new ArrayList<>();
		String format = "";
		int start = 0;
		do {
			int next = nextLine(text, start, format, width);
			lines.add(format + text.substring(start, next).stripTrailing());
			format = formatAfter(format, text, start, next);
			start = next;
		}
		while (start < text.length());
		return lines;
	}

	/** Returns the index of the first character of the following line. */
	private static int nextLine(String text, int start, String format, int maxWidth) {
		boolean bold = format.contains("\u00a7l");
		int width = 0;
		int lastSpace = -1;
		for (int i = start; i < text.length(); i++) {
			char c = text.charAt(i);
			if (c == '\n')
				return i + 1;
			if (c == SECTION && i + 1 < text.length()) {
				char code = Character.toLowerCase(text.charAt(++i));
				if (code == 'l') {
					bold = true;
				}
				else if (code == 'r' || isColor(code)) {
					bold = false;
				}
				continue;
			}
			if (c == ' ') {
				lastSpace = i;
			}
			width += width(c) + (bold ? 1 : 0);
			if (width > maxWidth && i > start) {
				int end = lastSpace >= 0 ? lastSpace : i;
				// The space at which a line is broken is not displayed.
				if (end < text.length() && text.charAt(end) == ' ') {
					end++;
				}
				return end;
			}
		}
		return text.length();
	}

	private static String formatAfter(String format, String text, int from, int to) {
		StringBuilder result = null;
		for (int i = from; i + 1 < to; i++) {
			if (text.charAt(i) != SECTION) {
				continue;
			}
			char code = Character.toLowerCase(text.charAt(++i));
			if (result == null) {
				result = new StringBuilder(format);
			}
			if (code == 'r' || isColor(code)) {
				result.setLength(0);
			}
			if (code == 'r' || code == '0') {
				continue; // Black is the default color.
			}
			String formatting = String.valueOf(SECTION) + code;
			if ((isColor(code) || code >= 'k' && code <= 'o') && result.indexOf(formatting) < 0) {
				result.append(formatting);
			}
		}
		return result == null ? format : result.toString();
	}

	private static boolean isColor(char code) {
		return code >= '0' && code <= '9' || code >= 'a' && code <= 'f';
	}

	private static int width(char c) {
		if (c == ' ')
			return 4;
		int index = c == 0 ? -1 : CHARACTERS.indexOf(c);
		if (index >= 0)
			return CHAR_WIDTHS[index];
		if (GLYPH_WIDTHS[c] == 0)
			return 0;
		int left = GLYPH_WIDTHS[c] >>> 4 & 15;
		int right = GLYPH_WIDTHS[c] & 15;
		if (right > 7) {
			right = 15;
			left = 0;
		}
		// Latin Extended, Greek and Cyrillic letters have been redrawn since and are usually five pixels wide.
		return Math.max((right + 1 - left) / 2 + 1, c >= 0x100 && c < 0x590 ? 6 : 0);
	}
}
