package toast.lostbooks.core.book;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.function.Consumer;

/** The key=value pairs of the optional .txt file next to a book or folder. */
final class Properties {
	private static final Set<String> KEYS = Set.of("weight", "whitelist", "blacklist", "can_buy", "in_order", "biomes", "advancement");

	static final Properties EMPTY = new Properties(Map.of(), problem -> {});

	private final Map<String, String> values;
	private final Consumer<String> problems;

	private Properties(Map<String, String> values, Consumer<String> problems) {
		this.values = values;
		this.problems = problems;
	}

	static Properties parse(String content, Consumer<String> problems) {
		Map<String, String> values = new HashMap<>();
		for (String line : content.split("\r?\n")) {
			int equals = line.indexOf('=');
			if (equals > 0) {
				String key = line.substring(0, equals).trim().toLowerCase(Locale.ROOT);
				// Anything else is a comment. These files traditionally do not require any special marker for them.
				if (KEYS.contains(key)) {
					values.put(key, line.substring(equals + 1).trim());
				}
			}
		}
		return new Properties(values, problems);
	}

	String string(String key, String fallback) {
		return this.values.getOrDefault(key, fallback);
	}

	boolean bool(String key, boolean fallback) {
		String value = this.values.get(key);
		if (value == null || value.isEmpty())
			return fallback;
		if (value.equalsIgnoreCase("true"))
			return true;
		if (value.equalsIgnoreCase("false"))
			return false;
		this.problems.accept(key + " must be true or false, but is '" + value + "'");
		return fallback;
	}

	int weight(int fallback) {
		String value = this.values.get("weight");
		if (value == null || value.isEmpty())
			return fallback;
		try {
			return Math.max(0, Math.min(1_000_000, Integer.parseInt(value)));
		}
		catch (NumberFormatException ex) {
			this.problems.accept("weight must be a number, but is '" + value + "'");
			return fallback;
		}
	}

	List<String> list(String key, List<String> fallback) {
		String value = this.values.get(key);
		return value == null ? fallback : splitList(value);
	}

	static List<String> splitList(String value) {
		List<String> list = new ArrayList<>();
		for (String entry : value.split(",")) {
			if (!entry.isBlank()) {
				list.add(entry.trim());
			}
		}
		return List.copyOf(list);
	}
}
