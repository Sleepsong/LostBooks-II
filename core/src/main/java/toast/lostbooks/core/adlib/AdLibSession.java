package toast.lostbooks.core.adlib;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.random.RandomGenerator;
import java.util.regex.Pattern;

/**
 * Replaces ad-lib tags in the texts which belong together, for example the title and all pages of one book. Variables
 * are remembered for the lifetime of the session.
 * <p>
 * Supported syntax:
 * <ul>
 * <li>{@code @noun;} - a random word, {@code @c.noun;} - the same but capitalised</li>
 * <li>{@code @hero=c.noun.name;} - a random word which can be repeated later on using {@code @hero;}</li>
 * <li>{@code #a;} / {@code #A;} - "a" or "an", depending on the following word</li>
 * <li>{@code @@noun;} - displays {@code @noun;} without replacing it</li>
 * </ul>
 */
public final class AdLibSession {
	public enum UnknownTags {
		/** Leave them alone, they probably are not meant to be ad-lib tags at all. */
		KEEP,
		/** Replace them by a made up word, which is what ad-lib books have always done. */
		MASH
	}

	/** Invisible character which stops an escaped tag from being replaced when the text is processed again. */
	private static final char ESCAPE_MARK = '\u200c';
	private static final char SECTION = '\u00a7';
	private static final int MAX_TAG_LENGTH = 96;
	private static final int MAX_DEPTH = 8;
	/** Limits the work a single text can cause, in particular by words which contain further tags. */
	private static final int MAX_REPLACEMENTS = 4096;
	private static final Pattern VARIABLE_NAME = Pattern.compile("[A-Za-z_][A-Za-z0-9_]{0,31}");
	private static final String[] SYLLABLES = { "cree", "per", "skel", "e", "ton", "zom", "bie", "spi", "der", "bla", "per",
			"the", "na", "ra", "a", "i", "o", "u", "do", "pa", "queb", "pin", "goo", "ball", "tall", "fu", "crab", "poo", "han",
			"so", "lo", "star", "me", "yo", "boo", "we", "jam", "ka", "tha", "che", "cha", "vu", "jack", "ed", "va", "ny", "she",
			"he", "ro", "bri", "ne", "fa", "ther", "to", "ast", "zap", "pick", "ax", "sho", "vel", "swo", "rd", "bow", "ar", "row",
			"arm", "or", "pump", "kin" };

	private final WordLibrary library;
	private final RandomGenerator random;
	private final SpecialWords special;
	private final UnknownTags unknownTags;
	private final Map<String, String> variables = new HashMap<>();
	private int replacements;
	private boolean hasInsertedWords;

	public AdLibSession(WordLibrary library, RandomGenerator random, SpecialWords special, UnknownTags unknownTags) {
		this.library = library;
		this.random = random;
		this.special = special;
		this.unknownTags = unknownTags;
	}

	/** Very fast check which rules out nearly every text without ad-lib tags. */
	public static boolean mightContainTags(String text) {
		int at = text.indexOf('@');
		return at >= 0 && text.indexOf(';', at + 2) >= 0;
	}

	/** Declares a variable up front, as done by the header of ad-lib books. */
	public void declare(String name, String code) {
		String word = this.word(code, 0);
		this.variables.put(name, word == null ? this.mash() : word);
	}

	public String resolve(String text) {
		return this.resolve(List.of(text)).get(0);
	}

	/**
	 * Resolves texts which are displayed one after another. Returns the very same list if there was nothing to replace.
	 */
	public List<String> resolve(List<String> texts) {
		List<String> resolved = null;
		this.hasInsertedWords = false;
		for (int i = 0; i < texts.size(); i++) {
			String before = texts.get(i);
			String after = mightContainTags(before) ? this.replaceTags(before, 0) : before;
			if (after != before && resolved == null) {
				resolved = new ArrayList<>(texts);
			}
			if (resolved != null) {
				resolved.set(i, after);
			}
		}
		// Articles only make sense next to generated words, any other text containing "#a;" is not our business.
		if (!this.hasInsertedWords && this.unknownTags == UnknownTags.KEEP)
			return resolved == null ? texts : resolved;
		if (resolved == null) {
			resolved = new ArrayList<>(texts);
		}
		insertArticles(resolved);
		return resolved;
	}

	private String replaceTags(String text, int depth) {
		StringBuilder out = null;
		int copied = 0;
		int at = text.indexOf('@');
		while (at >= 0) {
			boolean escaped = at + 1 < text.length() && text.charAt(at + 1) == '@';
			int start = escaped ? at + 1 : at;
			int end = findTagEnd(text, start);
			if (end < 0) {
				at = text.indexOf('@', start + 1);
				continue;
			}
			String tag = text.substring(start + 1, end);
			String replacement;
			if (escaped) {
				replacement = this.isKnown(tag) ? "@" + ESCAPE_MARK + tag + ";" : null;
			}
			else {
				replacement = this.replaceTag(tag, depth);
				this.hasInsertedWords |= replacement != null;
			}
			if (replacement != null) {
				if (out == null) {
					out = new StringBuilder(text.length() + 32);
				}
				out.append(text, copied, at).append(replacement);
				copied = end + 1;
			}
			at = text.indexOf('@', end + 1);
		}
		return out == null ? text : out.append(text, copied, text.length()).toString();
	}

	/** Returns the index of the semicolon which ends the tag, or -1 if this is just an ordinary at sign. */
	private static int findTagEnd(String text, int start) {
		int limit = Math.min(text.length(), start + MAX_TAG_LENGTH);
		for (int i = start + 1; i < limit; i++) {
			char c = text.charAt(i);
			if (c == ';')
				return i == start + 1 ? -1 : i;
			if (c == '@' || c == SECTION || c == ESCAPE_MARK || Character.isWhitespace(c))
				return -1;
		}
		return -1;
	}

	private boolean isKnown(String tag) {
		int equals = tag.indexOf('=');
		String code = stripPrefix(equals < 0 ? tag : tag.substring(equals + 1));
		return this.library.knows(code) || equals < 0 && this.variables.containsKey(code);
	}

	private String replaceTag(String tag, int depth) {
		if (this.replacements >= MAX_REPLACEMENTS)
			return null;
		int equals = tag.indexOf('=');
		if (equals > 0) {
			String name = tag.substring(0, equals);
			String code = tag.substring(equals + 1);
			if (VARIABLE_NAME.matcher(name).matches() && !this.library.knows(name) && this.library.knows(stripPrefix(code))) {
				String word = this.word(code, depth);
				if (word != null) {
					this.variables.put(name, word);
				}
				return word;
			}
		}
		String word = this.word(tag, depth);
		if (word == null && this.unknownTags == UnknownTags.MASH)
			return tag.startsWith(WordCodes.CAPITALIZE) ? capitalize(this.mash()) : this.mash();
		return word;
	}

	/** Returns the word for the code or variable, or null if it is unknown. */
	private String word(String tag, int depth) {
		String code = stripPrefix(tag);
		String word;
		if (this.library.knows(code)) {
			this.replacements++;
			word = this.knownWord(WordCodes.canonical(code), depth);
		}
		else {
			word = this.variables.get(code);
		}
		return word != null && code.length() != tag.length() ? capitalize(word) : word;
	}

	private String knownWord(String code, int depth) {
		if (WordCodes.GENERATED.contains(code))
			return this.generate(code);
		if (WordCodes.SPECIAL.contains(code)) {
			String word = this.special.lookup(code);
			if (word != null && !word.isEmpty())
				return word;
			word = this.library.pick(code.startsWith("world") ? "noun.place" : "noun.name", this.random);
			return word == null ? this.mash() : word;
		}
		String word = this.library.pick(code, this.random);
		// Words may be made of other tags, e.g. a "title" consisting of "the @adjective; @noun.living;".
		return depth < MAX_DEPTH && mightContainTags(word) ? this.replaceTags(word, depth + 1) : word;
	}

	private String generate(String code) {
		return switch (code) {
			case "random.number" -> Integer.toString(this.random.nextInt(9) + 1);
			case "random.digit" -> Integer.toString(this.random.nextInt(10));
			case "random.letter" -> String.valueOf((char) ('a' + this.random.nextInt(26)));
			case "random.color" -> SECTION + Integer.toHexString(this.random.nextInt(16));
			case "random.color.readable" -> {
				int color = this.random.nextInt(12);
				yield SECTION + Integer.toHexString(color < 10 ? color : color + 2);
			}
			case "random.format" -> SECTION + String.valueOf((char) ('k' + this.random.nextInt(5)));
			case "random.format.readable" -> SECTION + String.valueOf((char) ('l' + this.random.nextInt(4)));
			default -> this.mash();
		};
	}

	/** Makes up a new word. */
	private String mash() {
		StringBuilder word = new StringBuilder();
		for (int syllables = 2 + this.random.nextInt(3); syllables-- > 0;) {
			word.append(SYLLABLES[this.random.nextInt(SYLLABLES.length)]);
		}
		return word.toString();
	}

	private static String stripPrefix(String tag) {
		return tag.startsWith(WordCodes.CAPITALIZE) ? tag.substring(WordCodes.CAPITALIZE.length()) : tag;
	}

	static String capitalize(String word) {
		int i = 0;
		while (i + 1 < word.length() && word.charAt(i) == SECTION) {
			i += 2;
		}
		if (i >= word.length())
			return word;
		int first = word.codePointAt(i);
		return word.substring(0, i) + Character.toString(Character.toTitleCase(first)) + word.substring(i + Character.charCount(first));
	}

	/** Goes over the finished texts from back to front, since the correct article depends on what follows. */
	private static void insertArticles(List<String> texts) {
		Boolean vowelAhead = null;
		for (int i = texts.size() - 1; i >= 0; i--) {
			String text = texts.get(i);
			int index = lastArticle(text, text.length());
			while (index >= 0) {
				Boolean vowel = startsWithVowel(text, index + 3);
				if (vowel == null) {
					vowel = vowelAhead;
				}
				String article = text.charAt(index + 1) == 'A' ? "A" : "a";
				text = text.substring(0, index) + article + (Boolean.TRUE.equals(vowel) ? "n" : "") + text.substring(index + 3);
				index = lastArticle(text, index - 1);
			}
			texts.set(i, text);
			Boolean vowel = startsWithVowel(text, 0);
			if (vowel != null) {
				vowelAhead = vowel;
			}
		}
	}

	private static int lastArticle(String text, int from) {
		return Math.max(text.lastIndexOf("#a;", from), text.lastIndexOf("#A;", from));
	}

	/** Returns whether the next word starts with a vowel, or null if there is no next word in this text. */
	private static Boolean startsWithVowel(String text, int from) {
		for (int i = from; i < text.length(); i++) {
			char c = text.charAt(i);
			if (c == SECTION) {
				i++; // The letter of a formatting code is not displayed.
			}
			else if (Character.isLetterOrDigit(c))
				return "aeiouAEIOU8".indexOf(c) >= 0;
		}
		return null;
	}
}
