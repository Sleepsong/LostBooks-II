package toast.lostbooks.core.adlib;

/** Supplies words which depend on the running game, such as the name of the nearest player. */
@FunctionalInterface
public interface SpecialWords {
	SpecialWords NONE = code -> null;

	/** Returns the word for one of {@link WordCodes#SPECIAL}, or null if there currently is none. */
	String lookup(String code);
}
