package toast.lostbooks.core.book;

import toast.lostbooks.core.adlib.AdLibSession;

import java.nio.ByteBuffer;
import java.nio.charset.CharacterCodingException;
import java.nio.charset.Charset;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** The content of a .book file: title, author, and everything else. Ad-lib books may start with variable declarations. */
public record BookText(List<Variable> variables, String title, String author, String body) {
	private static final Pattern VARIABLE = Pattern.compile("(\\S+) = (\\S+);\\s*");

	public record Variable(String name, String code) {}

	public static BookText parse(String content, boolean adLib) {
		String text = content.replace("\r", "");
		List<Variable> variables = new ArrayList<>();
		String[] split = splitLine(text);
		if (adLib) {
			Matcher matcher;
			while ((matcher = VARIABLE.matcher(split[0])).matches() && !matcher.group(1).startsWith("@")) {
				variables.add(new Variable(matcher.group(1), matcher.group(2)));
				split = splitLine(split[1]);
			}
		}
		String title = split[0];
		split = splitLine(split[1]);
		return new BookText(List.copyOf(variables), title.replace("\f", ""), split[0].replace("\f", ""), split[1]);
	}

	private static String[] splitLine(String text) {
		int end = text.indexOf('\n');
		return end < 0 ? new String[] { text, "" } : new String[] { text.substring(0, end), text.substring(end + 1) };
	}

	/** Returns this book with all of its ad-lib tags replaced. */
	public BookText resolve(AdLibSession session) {
		for (Variable variable : this.variables) {
			session.declare(variable.name(), variable.code());
		}
		List<String> parts = session.resolve(List.of(this.title, this.author, this.body));
		return new BookText(List.of(), parts.get(0), parts.get(1), parts.get(2));
	}

	/**
	 * Decodes a text file. Old book packs are encoded in Latin-1 or its Windows variant, while any modern text editor
	 * writes UTF-8. A section sign in the former is never valid UTF-8, so there is no ambiguity in practice.
	 */
	public static String decode(byte[] bytes) {
		String text;
		try {
			text = StandardCharsets.UTF_8.newDecoder().decode(ByteBuffer.wrap(bytes)).toString();
		}
		catch (CharacterCodingException ex) {
			text = new String(bytes, Charset.isSupported("windows-1252") ? Charset.forName("windows-1252") : StandardCharsets.ISO_8859_1);
		}
		return text.startsWith("\ufeff") ? text.substring(1) : text;
	}
}
