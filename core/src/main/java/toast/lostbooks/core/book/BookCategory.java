package toast.lostbooks.core.book;

import java.util.Locale;

public enum BookCategory {
	/** Only found once by each player. */
	UNIQUE("unique"),
	COMMON("common"),
	/** Contain ad-lib tags, which are replaced each time such a book is found. */
	AD_LIB("adLib"),
	/** Written by players and left on the ground. */
	LOST("lost");

	public final String folder;

	BookCategory(String folder) {
		this.folder = folder;
	}

	/** The prefix used in the config. */
	public String id() {
		return this.folder.toLowerCase(Locale.ROOT);
	}
}
