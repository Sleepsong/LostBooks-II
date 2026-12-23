package toast.lostbooks.core;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import toast.lostbooks.core.adlib.AdLibSession;
import toast.lostbooks.core.adlib.SpecialWords;
import toast.lostbooks.core.adlib.WordFiles;
import toast.lostbooks.core.adlib.WordLibrary;
import toast.lostbooks.core.book.BookCategory;
import toast.lostbooks.core.book.BookLoader;
import toast.lostbooks.core.book.BookNode;
import toast.lostbooks.core.book.BookRules;
import toast.lostbooks.core.book.BookSelector;
import toast.lostbooks.core.book.BookText;
import toast.lostbooks.core.book.GeneratedBook;
import toast.lostbooks.core.book.LegacyBiomes;
import toast.lostbooks.core.book.PageLayout;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;
import java.util.function.Consumer;
import java.util.stream.IntStream;

import static org.junit.jupiter.api.Assertions.*;

class BookTest {
	private static final Path RESOURCES = Path.of(System.getProperty("lostbooks.resources"));
	private static final Path PACK = RESOURCES.resolve("lostbooks_default_pack");

	private static Map<BookCategory, BookNode.Folder> load(Path root, List<String> problems) {
		Map<BookCategory, BookNode.Folder> books = new EnumMap<>(BookCategory.class);
		for (BookCategory category : BookCategory.values()) {
			if (category != BookCategory.LOST) {
				books.put(category, BookLoader.load(root, category, problems::add));
			}
		}
		return books;
	}

	private static WordLibrary standardWords() throws IOException {
		WordLibrary.Builder builder = new WordLibrary.Builder();
		WordFiles.readJson(Files.newBufferedReader(RESOURCES.resolve("data/lostbooks/lostbooks/adlib/standard.json")), builder, problem -> fail(problem));
		return builder.build();
	}

	private static void forEachBook(BookNode node, Consumer<BookNode.Book> action) {
		if (node instanceof BookNode.Book book) {
			action.accept(book);
		}
		else {
			((BookNode.Folder) node).children().forEach(child -> forEachBook(child, action));
		}
	}

	@Test
	void decodesOldAndNewFiles() {
		assertEquals("\u00a7k\u00e9\u2019", BookText.decode(new byte[] { (byte) 0xa7, 'k', (byte) 0xe9, (byte) 0x92 }));
		assertEquals("\u00a7k\u00e9\u4e16", BookText.decode("\u00a7k\u00e9\u4e16".getBytes(StandardCharsets.UTF_8)));
		assertEquals("a", BookText.decode("\ufeffa".getBytes(StandardCharsets.UTF_8)));
	}

	@Test
	void parsesBooks() {
		BookText text = BookText.parse("Title\r\nAuthor\r\nLine 1\r\nLine 2", false);
		assertEquals(new BookText(List.of(), "Title", "Author", "Line 1\nLine 2"), text);
		assertEquals(new BookText(List.of(), "", "", ""), BookText.parse("", false));
		assertEquals("x = noun;", BookText.parse("x = noun;\nTitle", false).title(), "only ad-lib books have variables");
	}

	@Test
	void adLibBooksShareVariables() throws IOException {
		BookText text = BookText.parse("hero = c.noun.name;\r\nbeast = noun.living;\nTale of @hero;\n@hero;\n@hero; met #a; @beast;.\f@c.beast;", true);
		assertEquals(2, text.variables().size());
		for (int i = 0; i < 100; i++) {
			BookText done = text.resolve(new AdLibSession(standardWords(), new Random(i), SpecialWords.NONE, AdLibSession.UnknownTags.MASH));
			String hero = done.author();
			assertEquals("Tale of " + hero, done.title());
			String[] pages = done.body().split("\f");
			assertTrue(pages[0].matches("\\Q" + hero + "\\E met an? .+\\."), pages[0]);
			String beast = pages[0].replaceFirst("\\Q" + hero + "\\E met an? ", "").replace(".", "");
			assertEquals(beast.toLowerCase(), pages[1].toLowerCase());
			assertEquals("aeiou".indexOf(beast.charAt(0)) >= 0, pages[0].contains(" met an "));
		}
	}

	@Test
	void splitsPages() {
		assertEquals(List.of("one", "two"), PageLayout.paginate("one\ftwo"));
		assertEquals(List.of("one"), PageLayout.paginate("one\f"));
		assertEquals(List.of("a", "", "b"), PageLayout.paginate("a\f\fb"));
		String lines = String.join("\n", IntStream.rangeClosed(1, 30).mapToObj(Integer::toString).toList());
		List<String> pages = PageLayout.paginate(lines);
		assertEquals(3, pages.size());
		assertTrue(pages.get(0).startsWith("1\n") && pages.get(0).endsWith("\n14"));
		assertTrue(pages.get(1).startsWith("15\n") && pages.get(1).endsWith("\n28"));
		assertEquals("29\n30", pages.get(2));
		assertEquals(PageLayout.MAX_PAGES, PageLayout.paginate("x\f".repeat(500) + "x").size());
	}

	@Test
	void wrapsLikeTheBookScreen() {
		// "i" is 2 pixels wide, "m" is 6 and a space is 4.
		assertEquals(List.of("m".repeat(19), "m"), PageLayout.wrap("m".repeat(20), 114));
		assertEquals(List.of("mmm mmm", "mmm"), PageLayout.wrap("mmm mmm mmm", 45));
		assertEquals(List.of("i".repeat(57), "i"), PageLayout.wrap("i".repeat(58), 114));
		assertEquals(List.of("\u00a7l" + "m".repeat(16), "\u00a7lm"), PageLayout.wrap("\u00a7l" + "m".repeat(17), 114));
		assertEquals(List.of("a", "", "b"), PageLayout.wrap("a\n\nb", 114));
	}

	@Test
	void formattingContinuesOnTheNextPage() {
		String text = "\u00a7c\u00a7o" + "x\n".repeat(20);
		List<String> pages = PageLayout.paginate(text);
		assertEquals(2, pages.size());
		assertTrue(pages.get(1).startsWith("\u00a7c\u00a7ox"));
		assertTrue(PageLayout.paginate("\u00a7cred\fblack").get(1).equals("black"));
		assertFalse(PageLayout.paginate("\u00a7cx\u00a7r\n" + "x\n".repeat(20)).get(1).contains("\u00a7"));
	}

	@Test
	void paginationKeepsAllText() {
		Random random = new Random(7);
		for (int run = 0; run < 200; run++) {
			StringBuilder text = new StringBuilder();
			for (int i = 0; i < 600; i++) {
				text.append("abcdefghijklmnopqrstuvwxyz".charAt(random.nextInt(26)));
				if (random.nextInt(6) == 0) {
					text.append(random.nextInt(8) == 0 ? '\n' : ' ');
				}
			}
			assertEquals(text.toString().replaceAll("\\s", ""), String.join("", PageLayout.paginate(text.toString())).replaceAll("\\s", ""));
			for (String page : PageLayout.paginate(text.toString())) {
				assertTrue(PageLayout.wrap(page, PageLayout.PAGE_WIDTH).size() <= PageLayout.PAGE_LINES, page);
			}
		}
	}

	@Test
	void shortensTitles() {
		assertEquals("short", GeneratedBook.shortenTitle("short"));
		String title = GeneratedBook.shortenTitle("a".repeat(30) + "\u00a7c" + "b".repeat(20));
		assertTrue(title.length() <= 32);
		assertFalse(title.contains("\u00a7\u2026"));
	}

	@Test
	void legacyBiomes() {
		assertEquals(List.of("#minecraft:is_nether"), LegacyBiomes.translate("8"));
		assertEquals(List.of("minecraft:desert"), LegacyBiomes.translate("130"));
		assertEquals(List.of("minecraft:cherry_grove"), LegacyBiomes.translate("minecraft:cherry_grove"));
		assertEquals(List.of(), LegacyBiomes.translate("9999"));
	}

	@Test
	void defaultPackLoads() throws IOException {
		List<String> problems = new ArrayList<>();
		Map<BookCategory, BookNode.Folder> books = load(PACK, problems);
		assertEquals(List.of(), problems);
		WordLibrary words = standardWords();
		Set<String> paths = new HashSet<>();
		int[] count = new int[1];
		books.forEach((category, folder) -> forEachBook(folder, book -> {
			count[0]++;
			assertTrue(paths.add(book.path()));
			assertFalse(book.text().title().isBlank(), book.path());
			assertFalse((book.text().title() + book.text().author() + book.text().body()).contains("\ufffd"), book.path());
			for (int seed = 0; seed < 20; seed++) {
				BookText text = category == BookCategory.AD_LIB
						? book.text().resolve(new AdLibSession(words, new Random(seed), SpecialWords.NONE, AdLibSession.UnknownTags.MASH)) : book.text();
				GeneratedBook generated = GeneratedBook.of(book, text, false);
				assertFalse(generated.pages().isEmpty(), book.path());
				if (category == BookCategory.AD_LIB) {
					assertFalse(String.join("", generated.pages()).matches("(?s).*[@#][^\\s]*;.*"), () -> book.path() + generated.pages());
				}
				for (String page : generated.pages()) {
					assertTrue(PageLayout.wrap(page, PageLayout.PAGE_WIDTH).size() <= PageLayout.PAGE_LINES, () -> book.path() + ": " + page);
				}
			}
		}));
		assertEquals(Files.walk(PACK).filter(path -> path.toString().endsWith(".book")).count(), count[0]);
		BookNode.Folder higgins = (BookNode.Folder) books.get(BookCategory.UNIQUE).children().stream().filter(node -> node.name().equals("higgins")).findFirst().orElseThrow();
		assertTrue(higgins.inOrder());
		assertEquals(9, higgins.children().size());
		assertEquals("unique/higgins/1", higgins.children().get(0).path());
	}

	private static BookSelector.Conditions conditions(Set<String> usedUp) {
		return new BookSelector.Conditions() {
			@Override
			public boolean allows(BookRules rules) {
				return !rules.whitelist().contains("Nobody");
			}

			@Override
			public boolean isUsedUp(String path) {
				return usedUp.contains(path);
			}
		};
	}

	private static void book(Path root, String path, String properties) throws IOException {
		Path file = root.resolve(path + ".book");
		Files.createDirectories(file.getParent());
		Files.writeString(file, "Title\nAuthor\nText");
		if (properties != null) {
			Files.writeString(root.resolve(path + ".txt"), properties);
		}
	}

	@Test
	void selectsBooks(@TempDir Path root) throws IOException {
		book(root, "unique/series/1", null);
		book(root, "unique/series/2", null);
		book(root, "unique/series/10", null);
		book(root, "common/often", "weight=300");
		book(root, "common/rare", "weight = 100\nadvancement=test:read");
		book(root, "common/never", "weight=0");
		book(root, "common/hidden", "whitelist=Nobody");
		List<String> problems = new ArrayList<>();
		Map<BookCategory, BookNode.Folder> books = load(root, problems);
		assertEquals(List.of(), problems);

		BookSelector unique = new BookSelector(books, category -> category == BookCategory.UNIQUE ? 1 : 0, true, new Random(1));
		Set<String> found = new HashSet<>();
		for (String expected : List.of("unique/series/1", "unique/series/2", "unique/series/10")) {
			assertEquals(expected, unique.choose(conditions(found), false).book().path());
			found.add(expected);
		}
		assertNull(unique.choose(conditions(found), false));

		// Used up unique books are substituted by others.
		BookSelector all = new BookSelector(books, category -> 1, true, new Random(1));
		Map<String, Integer> counts = new java.util.HashMap<>();
		for (int i = 0; i < 4000; i++) {
			counts.merge(all.choose(conditions(found), false).book().path(), 1, Integer::sum);
		}
		assertEquals(Set.of("common/often", "common/rare"), counts.keySet());
		assertEquals(3000, counts.get("common/often"), 150);

		assertEquals(BookCategory.LOST, new BookSelector(books, category -> category == BookCategory.LOST ? 1 : 0, true, new Random(1)).choose(conditions(found), true).category());
		assertNull(new BookSelector(books, category -> category == BookCategory.LOST ? 1 : 0, true, new Random(1)).choose(conditions(found), false));
		assertNull(new BookSelector(Map.of(), category -> 1, true, new Random(1)).choose(conditions(found), false));
		forEachBook(books.get(BookCategory.COMMON), book -> assertEquals(book.name().equals("rare") ? "test:read" : "", book.advancement()));
	}
}
