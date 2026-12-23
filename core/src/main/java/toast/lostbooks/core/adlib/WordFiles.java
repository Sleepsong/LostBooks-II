package toast.lostbooks.core.adlib;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;
import com.google.gson.JsonParser;
import com.google.gson.JsonPrimitive;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.Reader;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;
import java.util.zip.GZIPInputStream;
import java.util.zip.GZIPOutputStream;

/**
 * Reads word libraries. A mistake in a file never prevents the rest of it from loading, it is reported and skipped.
 */
public final class WordFiles {
	/** Longest accepted word; anything beyond this is almost certainly a mistake. */
	private static final int MAX_WORD_LENGTH = 1024;
	/** Upper bound for the unpacked size of a synchronised library, as a protection against malicious servers. */
	private static final int MAX_UNPACKED_BYTES = 16 * 1024 * 1024;

	private WordFiles() {}

	/**
	 * Reads the JSON format. The short form maps word codes to arrays of words:
	 * <pre>{ "noun.food": ["bread", "stew"] }</pre>
	 * The long form additionally supports replacing and combining word codes:
	 * <pre>{ "replace": ["noun.name"], "words": { ... }, "combine": { "noun": ["noun.food"] } }</pre>
	 */
	public static void readJson(Reader reader, WordLibrary.Builder library, Consumer<String> problems) {
		JsonElement root;
		try {
			root = JsonParser.parseReader(reader);
		}
		catch (JsonParseException ex) {
			problems.accept("not valid JSON: " + ex.getMessage());
			return;
		}
		readJson(root, library, problems);
	}

	public static void readJson(JsonElement root, WordLibrary.Builder library, Consumer<String> problems) {
		if (!root.isJsonObject()) {
			problems.accept("expected a JSON object");
			return;
		}
		JsonObject object = root.getAsJsonObject();
		boolean longForm = isObject(object.get("words")) || isObject(object.get("combine"));
		JsonObject words = longForm ? (isObject(object.get("words")) ? object.getAsJsonObject("words") : new JsonObject()) : object;

		if (longForm && object.has("replace")) {
			JsonElement replace = object.get("replace");
			if (replace.isJsonArray()) {
				for (String code : strings(replace.getAsJsonArray(), "replace", problems)) {
					library.clear(code);
				}
			}
			else if (replace.isJsonPrimitive() && replace.getAsJsonPrimitive().isBoolean()) {
				if (replace.getAsBoolean()) {
					words.keySet().forEach(library::clear);
				}
			}
			else {
				problems.accept("'replace' must be true, false or an array of word codes");
			}
		}

		for (Map.Entry<String, JsonElement> entry : words.entrySet()) {
			String code = entry.getKey();
			if (code.startsWith("_") || code.startsWith("$")) {
				continue; // comments
			}
			String problem = WordCodes.problemWith(code);
			if (problem != null) {
				problems.accept("word code '" + code + "' " + problem);
			}
			else if (!entry.getValue().isJsonArray()) {
				problems.accept("word code '" + code + "' must be an array of words");
			}
			else {
				for (JsonElement word : entry.getValue().getAsJsonArray()) {
					readWord(code, word, library, problems);
				}
			}
		}

		if (longForm && isObject(object.get("combine"))) {
			for (Map.Entry<String, JsonElement> entry : object.getAsJsonObject("combine").entrySet()) {
				String problem = WordCodes.problemWith(entry.getKey());
				if (problem != null) {
					problems.accept("combined word code '" + entry.getKey() + "' " + problem);
				}
				else if (!entry.getValue().isJsonArray()) {
					problems.accept("combined word code '" + entry.getKey() + "' must be an array of word codes");
				}
				else {
					library.combine(entry.getKey(), strings(entry.getValue().getAsJsonArray(), entry.getKey(), problems));
				}
			}
		}
	}

	private static void readWord(String code, JsonElement json, WordLibrary.Builder library, Consumer<String> problems) {
		String text;
		int weight = 1;
		if (json.isJsonPrimitive()) {
			text = json.getAsString();
		}
		else if (isObject(json) && isString(json.getAsJsonObject().get("text"))) {
			JsonObject object = json.getAsJsonObject();
			text = object.get("text").getAsString();
			JsonElement number = object.get("weight");
			if (number != null) {
				if (!number.isJsonPrimitive() || !number.getAsJsonPrimitive().isNumber() || number.getAsDouble() < 1
						|| number.getAsDouble() > WordLibrary.Builder.MAX_WEIGHT) {
					problems.accept("weight of '" + text + "' in '" + code + "' must be a number from 1 to " + WordLibrary.Builder.MAX_WEIGHT);
				}
				else {
					weight = number.getAsInt();
				}
			}
		}
		else {
			problems.accept("words in '" + code + "' must be strings or objects with a 'text'");
			return;
		}
		if (text.isEmpty() || text.length() > MAX_WORD_LENGTH) {
			problems.accept("skipped an empty or overlong word in '" + code + "'");
			return;
		}
		library.add(code, text, weight);
	}

	/** Reads the original plain text format: a word code, followed by one word per line, terminated by an empty line. */
	public static void readLegacy(String content, WordLibrary.Builder library, Consumer<String> problems) {
		String code = null;
		boolean skipping = false;
		for (String line : content.split("\r?\n", -1)) {
			if (line.isEmpty()) {
				code = null;
				skipping = false;
			}
			else if (skipping) {
				continue;
			}
			else if (code != null) {
				if (line.length() > MAX_WORD_LENGTH) {
					problems.accept("skipped an overlong word in '" + code + "'");
				}
				else {
					library.add(code, line, 1);
				}
			}
			else if (!line.startsWith("#")) {
				String problem = WordCodes.problemWith(line.trim());
				if (problem != null) {
					problems.accept("word code '" + line + "' " + problem);
					// Without this, every word of the broken section would be taken for a word code of its own.
					skipping = true;
				}
				else {
					code = line.trim();
				}
			}
		}
	}

	/** Packs a library so that it can be sent to a client. */
	public static byte[] pack(WordLibrary library) {
		JsonObject words = new JsonObject();
		for (String code : library.codes()) {
			JsonArray array = new JsonArray();
			library.words(code).forEach((text, weight) -> {
				if (weight == 1) {
					array.add(text);
				}
				else {
					JsonObject word = new JsonObject();
					word.addProperty("text", text);
					word.addProperty("weight", weight);
					array.add(word);
				}
			});
			words.add(code, array);
		}
		JsonObject root = new JsonObject();
		root.add("words", words);
		ByteArrayOutputStream bytes = new ByteArrayOutputStream();
		try (GZIPOutputStream zip = new GZIPOutputStream(bytes)) {
			zip.write(root.toString().getBytes(StandardCharsets.UTF_8));
		}
		catch (IOException ex) {
			throw new UncheckedIOException(ex);
		}
		return bytes.toByteArray();
	}

	public static WordLibrary unpack(byte[] packed) throws IOException {
		byte[] json;
		try (GZIPInputStream zip = new GZIPInputStream(new ByteArrayInputStream(packed))) {
			json = zip.readNBytes(MAX_UNPACKED_BYTES + 1);
		}
		if (json.length > MAX_UNPACKED_BYTES)
			throw new IOException("Word library is too large");
		WordLibrary.Builder builder = new WordLibrary.Builder();
		List<String> problems = new ArrayList<>();
		readJson(new InputStreamReader(new ByteArrayInputStream(json), StandardCharsets.UTF_8), builder, problems::add);
		if (!problems.isEmpty())
			throw new IOException("Malformed word library: " + problems.get(0));
		return builder.build();
	}

	private static List<String> strings(JsonArray array, String where, Consumer<String> problems) {
		List<String> strings = new ArrayList<>(array.size());
		for (JsonElement element : array) {
			if (isString(element)) {
				strings.add(element.getAsString());
			}
			else {
				problems.accept("'" + where + "' may only contain strings");
			}
		}
		return strings;
	}

	private static boolean isObject(JsonElement element) {
		return element != null && element.isJsonObject();
	}

	private static boolean isString(JsonElement element) {
		return element instanceof JsonPrimitive primitive && primitive.isString();
	}
}
