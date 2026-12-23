package toast.lostbooks.core.book;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.function.Consumer;
import java.util.stream.Stream;

/** Reads all .book files of a folder and its subfolders. */
public final class BookLoader {
	private static final String BOOK = ".book";
	/** Numbered books are sorted by their number, all others by name. */
	private static final Comparator<BookNode> ORDER = Comparator.<BookNode>comparingInt(node -> {
		int number = number(node);
		return number < 0 ? Integer.MAX_VALUE : number;
	}).thenComparing(BookNode::path);

	private final Consumer<String> problems;

	private BookLoader(Consumer<String> problems) {
		this.problems = problems;
	}

	/** Loads one category, e.g. all books of the folder "unique". */
	public static BookNode.Folder load(Path root, BookCategory category, Consumer<String> problems) {
		Path folder = root.resolve(category.folder);
		BookLoader loader = new BookLoader(problems);
		boolean inOrder = category == BookCategory.UNIQUE;
		List<BookNode> children = Files.isDirectory(folder) ? loader.children(folder, category, category.folder, BookRules.DEFAULT, inOrder) : List.of();
		return new BookNode.Folder(category.folder, 1, false, children);
	}

	private List<BookNode> children(Path folder, BookCategory category, String path, BookRules rules, boolean inOrder) {
		List<Path> files;
		try (Stream<Path> stream = Files.list(folder)) {
			files = stream.sorted().toList();
		}
		catch (IOException ex) {
			this.problems.accept(path + ": can not be read (" + ex + ")");
			return List.of();
		}
		List<BookNode> children = new ArrayList<>();
		for (Path file : files) {
			String name = file.getFileName().toString();
			BookNode node = null;
			if (Files.isDirectory(file)) {
				node = this.folder(file, category, path + "/" + stripSlash(name), rules, inOrder);
			}
			else if (name.endsWith(BOOK)) {
				node = this.book(file, category, path + "/" + name.substring(0, name.length() - BOOK.length()), rules);
			}
			if (node != null) {
				children.add(node);
			}
		}
		children.sort(ORDER);
		return List.copyOf(children);
	}

	private BookNode folder(Path folder, BookCategory category, String path, BookRules parentRules, boolean parentInOrder) {
		Properties properties = this.properties(folder, path);
		boolean inOrder = category == BookCategory.UNIQUE && properties.bool("in_order", parentInOrder);
		List<BookNode> children = this.children(folder, category, path, parentRules.with(properties), inOrder);
		if (children.isEmpty())
			return null;
		// Only a complete set of numbers says something about the order in which the books should be read.
		inOrder = inOrder && children.stream().allMatch(child -> number(child) >= 0);
		return new BookNode.Folder(path, properties.weight(100), inOrder, children);
	}

	private BookNode book(Path file, BookCategory category, String path, BookRules parentRules) {
		String content;
		try {
			content = BookText.decode(Files.readAllBytes(file));
		}
		catch (IOException ex) {
			this.problems.accept(path + ": can not be read (" + ex + ")");
			return null;
		}
		Properties properties = this.properties(file, path);
		return new BookNode.Book(path, properties.weight(100), parentRules.with(properties),
				BookText.parse(content, category == BookCategory.AD_LIB), properties.string("advancement", ""));
	}

	private Properties properties(Path bookOrFolder, String path) {
		Path file = bookOrFolder.resolveSibling(path.substring(path.lastIndexOf('/') + 1) + ".txt");
		if (!Files.isRegularFile(file))
			return Properties.EMPTY;
		try {
			return Properties.parse(BookText.decode(Files.readAllBytes(file)), problem -> this.problems.accept(path + ".txt: " + problem));
		}
		catch (IOException ex) {
			this.problems.accept(path + ".txt: can not be read (" + ex + ")");
			return Properties.EMPTY;
		}
	}

	private static int number(BookNode node) {
		String name = node.name();
		return name.length() < 7 && !name.isEmpty() && name.chars().allMatch(c -> c >= '0' && c <= '9') ? Integer.parseInt(name) : -1;
	}

	private static String stripSlash(String name) {
		return name.endsWith("/") ? name.substring(0, name.length() - 1) : name;
	}
}
