package toast.lostbooks.core.adlib;

import java.util.Collection;
import java.util.Collections;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.random.RandomGenerator;

/** An immutable set of word lists, addressed by word code. */
public final class WordLibrary {
	public static final WordLibrary EMPTY = new Builder().build();

	private final Map<String, WordList> lists;

	private WordLibrary(Map<String, WordList> lists) {
		this.lists = lists;
	}

	/** True if the code can be used in a tag, whether it comes from this library or is built in. */
	public boolean knows(String code) {
		String canonical = WordCodes.canonical(code);
		return WordCodes.isReserved(canonical) || this.lists.containsKey(canonical);
	}

	/** Returns a random word, or null if this library has none for the code. */
	public String pick(String code, RandomGenerator random) {
		WordList list = this.lists.get(WordCodes.canonical(code));
		return list == null ? null : list.pick(random);
	}

	/** All codes defined by this library, in alphabetical order. */
	public Set<String> codes() {
		return this.lists.keySet();
	}

	public Map<String, Integer> words(String code) {
		WordList list = this.lists.get(WordCodes.canonical(code));
		return list == null ? Map.of() : list.words;
	}

	/** Every code usable in a tag, including the built in ones. */
	public Set<String> allCodes() {
		Set<String> codes = new java.util.TreeSet<>(this.lists.keySet());
		codes.addAll(WordCodes.GENERATED);
		codes.addAll(WordCodes.SPECIAL);
		return codes;
	}

	private static final class WordList {
		final Map<String, Integer> words;
		private final String[] text;
		private final int[] cumulativeWeight;

		WordList(Map<String, Integer> words) {
			this.words = Collections.unmodifiableMap(words);
			this.text = words.keySet().toArray(new String[0]);
			this.cumulativeWeight = new int[this.text.length];
			int total = 0;
			int i = 0;
			for (int weight : words.values()) {
				total = Math.addExact(total, weight);
				this.cumulativeWeight[i++] = total;
			}
		}

		String pick(RandomGenerator random) {
			int roll = random.nextInt(this.cumulativeWeight[this.cumulativeWeight.length - 1]);
			int index = java.util.Arrays.binarySearch(this.cumulativeWeight, roll + 1);
			return this.text[index < 0 ? -index - 1 : index];
		}
	}

	public static final class Builder {
		/** Largest accepted weight of a single word, which keeps the sum far away from overflowing. */
		public static final int MAX_WEIGHT = 10_000;

		private final Map<String, Map<String, Integer>> words = new TreeMap<>();
		private final Map<String, Set<String>> combinations = new TreeMap<>();

		public Builder() {
			this.combine("noun", Set.of("noun.bodypart", "noun.living", "noun.object", "noun.place"));
			this.combine("noun.plural", Set.of("noun.bodypart.plural", "noun.living.plural", "noun.object.plural", "noun.place.plural"));
		}

		public Builder add(String code, String word, int weight) {
			this.words.computeIfAbsent(WordCodes.canonical(code), key -> new LinkedHashMap<>())
					.put(word, Math.max(1, Math.min(MAX_WEIGHT, weight)));
			return this;
		}

		/** Forgets every word and combination registered for the code so far. */
		public Builder clear(String code) {
			this.words.remove(WordCodes.canonical(code));
			this.combinations.remove(WordCodes.canonical(code));
			return this;
		}

		/** Makes all words of the source codes available under the target code as well. */
		public Builder combine(String target, Collection<String> sources) {
			Set<String> set = this.combinations.computeIfAbsent(WordCodes.canonical(target), key -> new LinkedHashSet<>());
			for (String source : sources) {
				set.add(WordCodes.canonical(source));
			}
			return this;
		}

		public WordLibrary build() {
			Map<String, WordList> lists = new TreeMap<>();
			Set<String> codes = new HashSet<>(this.words.keySet());
			codes.addAll(this.combinations.keySet());
			for (String code : codes) {
				Map<String, Integer> all = new LinkedHashMap<>();
				this.collect(code, all, new HashSet<>());
				if (!all.isEmpty()) {
					lists.put(code, new WordList(all));
				}
			}
			return new WordLibrary(Collections.unmodifiableMap(lists));
		}

		private void collect(String code, Map<String, Integer> into, Set<String> visited) {
			if (!visited.add(code))
				return;
			this.words.getOrDefault(code, Map.of()).forEach(into::putIfAbsent);
			for (String source : this.combinations.getOrDefault(code, Set.of())) {
				this.collect(source, into, visited);
			}
		}
	}
}
