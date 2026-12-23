package toast.lostbooks.core;

import org.junit.jupiter.api.Test;
import toast.lostbooks.core.adlib.AdLibSession;
import toast.lostbooks.core.adlib.AdLibSession.UnknownTags;
import toast.lostbooks.core.adlib.SpecialWords;
import toast.lostbooks.core.adlib.WordFiles;
import toast.lostbooks.core.adlib.WordLibrary;

import java.io.IOException;
import java.io.StringReader;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Random;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

class AdLibTest {
	private static WordLibrary json(String json, List<String> problems) {
		WordLibrary.Builder builder = new WordLibrary.Builder();
		WordFiles.readJson(new StringReader(json), builder, problems::add);
		return builder.build();
	}

	private static WordLibrary json(String json) {
		List<String> problems = new ArrayList<>();
		WordLibrary library = json(json, problems);
		assertEquals(List.of(), problems);
		return library;
	}

	private static final WordLibrary WORDS = json("{'noun.object':['apple'],'adjective':['big'],'noun.name':['bob'],'colour':['\u00a7cred']}".replace('\'', '"'));

	private static AdLibSession session(WordLibrary library, UnknownTags unknown) {
		return new AdLibSession(library, new Random(1), SpecialWords.NONE, unknown);
	}

	private static String keep(String text) {
		return session(WORDS, UnknownTags.KEEP).resolve(text);
	}

	@Test
	void replacesTags() {
		assertEquals("a big apple", keep("a @adjective; @noun.object;"));
		assertEquals("Big apple, bigapple", keep("@c.adjective; @noun;, @adjective;@noun;"));
		assertEquals("<Bob> hi", keep("<@c.noun.name;> hi"));
	}

	@Test
	void leavesOrdinaryTextAlone() {
		for (String text : List.of("mail me@example.com; thanks", "@everyone; hello", "@", "@;", "a; @noun", "@ noun;", "#a; thing",
				"@p @a[distance=..5];", "50% @ 3; ok", "@noun\n;")) {
			List<String> texts = List.of(text);
			assertSame(texts, session(WORDS, UnknownTags.KEEP).resolve(texts), text);
		}
		assertEquals("me@home apple", keep("me@home @noun;"));
	}

	@Test
	void escapedTagsStayVisibleEvenIfProcessedAgain() {
		String once = keep("use @@noun; for @noun;");
		assertEquals("use @noun; for apple", once.replace("\u200c", ""));
		assertEquals(once, keep(once));
		assertEquals("@@unknown;", keep("@@unknown;"));
		assertEquals("use #a; before @noun;", keep("use #a; before @@noun;").replace("\u200c", ""));
	}

	@Test
	void unknownTagsAreMashedInBooksOnly() {
		assertEquals("@unknown;", keep("@unknown;"));
		String mashed = session(WORDS, UnknownTags.MASH).resolve("@unknown;");
		assertTrue(mashed.matches("[a-z]{2,}"), mashed);
	}

	@Test
	void insertsArticles() {
		assertEquals("an apple and a big apple", keep("#a; @noun; and #a; @adjective; @noun;"));
		assertEquals("An apple", keep("#A; @noun;"));
		assertEquals("an \u00a7capple @x", keep("#a; \u00a7c@noun; @x"));
		// The next word is in the following text.
		assertEquals(List.of("I found an ", "", "apple"), session(WORDS, UnknownTags.KEEP).resolve(List.of("I found #a; ", "", "@noun;")));
	}

	@Test
	void capitalizesBehindFormatting() {
		assertEquals("\u00a7cRed", keep("@c.colour;"));
	}

	@Test
	void variablesAreRememberedWithinASession() {
		WordLibrary many = json("{\"noun.name\":[\"a\",\"b\",\"c\",\"d\",\"e\",\"f\",\"g\",\"h\",\"i\",\"j\",\"k\",\"l\"]}");
		for (int seed = 0; seed < 50; seed++) {
			AdLibSession session = new AdLibSession(many, new Random(seed), SpecialWords.NONE, UnknownTags.KEEP);
			List<String> texts = session.resolve(List.of("@hero=noun.name;", "@hero;", "@c.hero;"));
			assertEquals(texts.get(0), texts.get(1));
			assertEquals(texts.get(0).toUpperCase(), texts.get(2));
			assertEquals(texts.get(0), session.resolve("@hero;"));
		}
		assertEquals("@hero;", keep("@hero;"));
		assertEquals("@noun=adjective;", keep("@noun=adjective;"), "existing codes can not be redefined");
	}

	@Test
	void wordsMayContainTags() {
		WordLibrary library = json("{\"title\":[\"the @adjective; one\"],\"adjective\":[\"old\"],\"loop\":[\"x@loop;\"]}");
		assertEquals("the old one", session(library, UnknownTags.KEEP).resolve("@title;"));
		assertTrue(session(library, UnknownTags.KEEP).resolve("@loop;").startsWith("xxxx"), "must terminate");
	}

	@Test
	void explosiveLibrariesAreLimited() {
		WordLibrary library = json("{\"boom\":[\"@boom;@boom;@boom;@boom;@boom;@boom;@boom;@boom;@boom;@boom;\"]}");
		assertTimeoutPreemptively(java.time.Duration.ofSeconds(5), () -> session(library, UnknownTags.KEEP).resolve("@boom;"));
	}

	@Test
	void specialWordsAreUsedAndNeverExpanded() {
		AdLibSession session = new AdLibSession(WORDS, new Random(), code -> code.equals("player.nearest") ? "@noun;" : null, UnknownTags.KEEP);
		assertEquals("@noun;", session.resolve("@player.nearest;"));
		assertEquals("bob", session.resolve("@monster.nearest;"), "falls back to a name");
	}

	@Test
	void generatedCodes() {
		for (int i = 0; i < 200; i++) {
			AdLibSession session = new AdLibSession(WordLibrary.EMPTY, new Random(i), SpecialWords.NONE, UnknownTags.KEEP);
			assertTrue(session.resolve("@random.number;").matches("[1-9]"));
			assertTrue(session.resolve("@random.digit;").matches("[0-9]"));
			assertTrue(session.resolve("@random.letter;").matches("[a-z]"));
			assertTrue(session.resolve("@c.random.letter;").matches("[A-Z]"));
			assertTrue(session.resolve("@random.color;").matches("\u00a7[0-9a-f]"));
			assertTrue(session.resolve("@random.color.readable;").matches("\u00a7[0-9c-f]"));
			assertTrue(session.resolve("@random.format;").matches("\u00a7[k-o]"));
			assertTrue(session.resolve("@random.format.readable;").matches("\u00a7[l-o]"));
			assertTrue(session.resolve("@c.random;").matches("[A-Z][a-z]+"));
			assertFalse(session.resolve("@world;").isEmpty());
		}
	}

	@Test
	void customCodesAndCombinations() {
		WordLibrary library = json("""
				{ "words": { "noun.food": ["bread", { "text": "stew", "weight": 3 }] }, "combine": { "noun": ["noun.food"], "edible": ["noun.food"] } }""");
		assertEquals(Set.of("bread", "stew"), library.words("noun").keySet());
		assertEquals(Set.of("bread", "stew"), library.words("edible").keySet());
		int stew = 0;
		Random random = new Random(3);
		for (int i = 0; i < 4000; i++) {
			if (library.pick("noun.food", random).equals("stew")) {
				stew++;
			}
		}
		assertEquals(3000, stew, 150);
	}

	@Test
	void combinationsMayBeCircular() {
		WordLibrary library = json("{\"words\":{\"a\":[\"1\"],\"b\":[\"2\"]},\"combine\":{\"a\":[\"b\"],\"b\":[\"a\"]}}");
		assertEquals(Set.of("1", "2"), library.words("a").keySet());
		assertEquals(Set.of("1", "2"), library.words("b").keySet());
	}

	@Test
	void replacingWords() {
		WordLibrary.Builder builder = new WordLibrary.Builder();
		WordFiles.readJson(new StringReader("{\"x\":[\"old\"],\"y\":[\"old\"]}"), builder, problem -> fail(problem));
		WordFiles.readJson(new StringReader("{\"replace\":true,\"words\":{\"x\":[\"new\"]}}"), builder, problem -> fail(problem));
		assertEquals(Set.of("new"), builder.build().words("x").keySet());
		assertEquals(Set.of("old"), builder.build().words("y").keySet());
		WordFiles.readJson(new StringReader("{\"replace\":[\"y\"],\"words\":{}}"), builder, problem -> fail(problem));
		assertEquals(Set.of(), builder.build().words("y").keySet());
	}

	@Test
	void mistakesAreReportedAndSkipped() {
		List<String> problems = new ArrayList<>();
		WordLibrary library = json("""
				{ "good": ["yes"], "c.bad": ["no"], "with space": ["no"], "random": ["no"], "entity": ["no"], "mixed": ["ok", 5, null, {}, ""], "text": "no" }""", problems);
		assertEquals(Set.of("good", "mixed"), library.codes());
		assertEquals(Set.of("ok", "5"), library.words("mixed").keySet());
		assertEquals(8, problems.size(), problems::toString);
		problems.clear();
		assertEquals(Set.of(), json("{ not json", problems).codes());
		assertEquals(1, problems.size());
	}

	@Test
	void legacyWordFiles() {
		WordLibrary.Builder builder = new WordLibrary.Builder();
		List<String> problems = new ArrayList<>();
		WordFiles.readLegacy("# comment\r\nnoun.name\r\nJim\r\n#1 Bob\r\n\r\nverb.infinitive\r\nrun\r\n\r\nrandom\r\nno\r\nreally\r\n\r\nmy.code\nlast", builder, problems::add);
		WordLibrary library = builder.build();
		assertEquals(Set.of("Jim", "#1 Bob"), library.words("noun.name").keySet());
		assertEquals(Set.of("run"), library.words("verb").keySet());
		assertEquals(Set.of("run"), library.words("verb.infinitive").keySet());
		assertEquals(Set.of("last"), library.words("my.code").keySet());
		assertEquals(1, problems.size(), problems::toString);
	}

	@Test
	void librariesSurviveSynchronisation() throws IOException {
		WordLibrary library = json("{\"words\":{\"noun.food\":[\"caf\u00e9\",{\"text\":\"\u00a7cstew\",\"weight\":3}]},\"combine\":{\"noun\":[\"noun.food\"]}}");
		WordLibrary copy = WordFiles.unpack(WordFiles.pack(library));
		assertEquals(library.codes(), copy.codes());
		for (String code : library.codes()) {
			assertEquals(library.words(code), copy.words(code));
		}
		assertThrows(IOException.class, () -> WordFiles.unpack(new byte[] { 1, 2, 3 }));
	}

	@Test
	void everyWordIsReachable() {
		WordLibrary library = json("{\"x\":[\"a\",{\"text\":\"b\",\"weight\":2},\"c\"]}");
		Set<String> seen = new HashSet<>();
		Random random = new Random(5);
		for (int i = 0; i < 200; i++) {
			seen.add(library.pick("x", random));
		}
		assertEquals(Set.of("a", "b", "c"), seen);
	}
}
