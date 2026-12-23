package toast.lostbooks.core.book;

import java.util.List;

/** Either a book or a folder of books. */
public sealed interface BookNode {
	/** The path relative to the book folder and without any file extension, e.g. {@code unique/higgins/1}. */
	String path();

	int weight();

	default String name() {
		return this.path().substring(this.path().lastIndexOf('/') + 1);
	}

	/** @param advancement the advancement granted for opening the book, or an empty string */
	record Book(String path, int weight, BookRules rules, BookText text, String advancement) implements BookNode {}

	/** @param inOrder whether the books of this folder are found one after another */
	record Folder(String path, int weight, boolean inOrder, List<BookNode> children) implements BookNode {}
}
