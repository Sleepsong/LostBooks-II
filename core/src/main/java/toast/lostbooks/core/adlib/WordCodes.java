package toast.lostbooks.core.adlib;

import java.util.Map;
import java.util.Set;
import java.util.regex.Pattern;

/** Knowledge about which word codes exist independently of any word library. */
public final class WordCodes {
	/** Prefix which capitalises the generated word, e.g. {@code @c.noun;}. */
	public static final String CAPITALIZE = "c.";

	/** Codes computed by the engine itself. */
	static final Set<String> GENERATED = Set.of("random", "random.number", "random.digit", "random.letter", "random.color",
			"random.color.readable", "random.format", "random.format.readable");

	/** Codes answered by the running game, see {@link SpecialWords}. */
	static final Set<String> SPECIAL = Set.of("entity", "entity.random", "entity.nearest", "entity.nearest.other",
			"player.random", "player.nearest", "player.nearest.other", "creature.random", "creature.nearest",
			"creature.nearest.other", "monster.random", "monster.nearest", "monster.nearest.other", "animal.random",
			"animal.nearest", "animal.nearest.other", "world", "world.dimension");

	/** Alternative spellings, kept so that books written for older versions keep working. */
	private static final Map<String, String> ALIASES = Map.of("verb.infinitive", "verb", "exclamation", "exclaimation");

	private static final Pattern VALID = Pattern.compile("[A-Za-z0-9_./:-]{1,48}");

	private WordCodes() {}

	public static String canonical(String code) {
		return ALIASES.getOrDefault(code, code);
	}

	/** True if the code always exists and its words can not be changed by a word library. */
	public static boolean isReserved(String code) {
		return GENERATED.contains(code) || SPECIAL.contains(code);
	}

	/** Explains why the code can not be used for a custom tag, or returns null if it can. */
	public static String problemWith(String code) {
		if (!VALID.matcher(code).matches())
			return "may only contain letters, digits and _ . / : - (at most 48 characters)";
		if (code.startsWith(CAPITALIZE))
			return "must not start with '" + CAPITALIZE + "', which is the capitalisation prefix";
		if (isReserved(code))
			return "is built in and can not be given custom words";
		return null;
	}
}
