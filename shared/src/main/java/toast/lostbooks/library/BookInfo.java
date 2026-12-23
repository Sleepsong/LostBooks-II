package toast.lostbooks.library;

/**
 * Additional data of a book item.
 *
 * @param path        the path of the book, e.g. {@code unique/higgins/1}, or empty if it does not belong to this mod
 * @param fresh       whether no player has obtained the book yet
 * @param advancement the advancement granted for opening the book, or an empty string
 */
public record BookInfo(String path, boolean fresh, String advancement) {
	public static final BookInfo NONE = new BookInfo("", false, "");

	public BookInfo claimed() {
		return new BookInfo(this.path, false, this.advancement);
	}

	public boolean isUnique() {
		return this.path.startsWith("unique/");
	}
}
