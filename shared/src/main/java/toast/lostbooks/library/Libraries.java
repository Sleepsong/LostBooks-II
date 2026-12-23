package toast.lostbooks.library;

import com.google.gson.JsonParseException;
import net.minecraft.resources.FileToIdConverter;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.Resource;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.SimplePreparableReloadListener;
import net.minecraft.util.profiling.ProfilerFiller;
import toast.lostbooks.LostBooks;
import toast.lostbooks.core.adlib.WordFiles;
import toast.lostbooks.core.adlib.WordLibrary;
import toast.lostbooks.core.book.BookCategory;
import toast.lostbooks.core.book.BookLoader;
import toast.lostbooks.core.book.BookNode;
import toast.lostbooks.core.book.BookText;

import java.io.IOException;
import java.io.Reader;
import java.io.StringReader;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;
import java.util.stream.Stream;

/** The words and books currently in use. They are (re)loaded together with the data packs. */
public final class Libraries {
	/** Word libraries of data packs are located at {@code data/<namespace>/lostbooks/adlib/<name>.json}. */
	private static final FileToIdConverter WORD_FILES = FileToIdConverter.json("lostbooks/adlib");

	/** Packets sent to the client can not be larger than 1 MiB. */
	public static final int MAX_PACKED_SIZE = 1_000_000;

	private static volatile Loaded server = new Loaded(WordLibrary.EMPTY, Map.of());
	private static volatile byte[] packedWords;
	private static volatile WordLibrary client = WordLibrary.EMPTY;

	public record Loaded(WordLibrary words, Map<BookCategory, BookNode.Folder> books) {}

	private Libraries() {}

	public static WordLibrary words() {
		return server.words;
	}

	public static Map<BookCategory, BookNode.Folder> books() {
		return server.books;
	}

	/** The words received from the server, required for texts which only exist on the client. */
	public static WordLibrary clientWords() {
		return client;
	}

	public static void receiveWords(byte[] packed) {
		try {
			client = WordFiles.unpack(packed);
		}
		catch (IOException ex) {
			LostBooks.LOG.error("Received an invalid word library from the server", ex);
		}
	}

	/** The words in the format expected by {@link #receiveWords}. */
	public static byte[] packedWords() {
		byte[] packed = packedWords;
		if (packed == null) {
			packed = WordFiles.pack(server.words);
			if (packed.length > MAX_PACKED_SIZE) {
				LostBooks.LOG.warn("There are too many ad-lib words to send them to the players, so the dialogue of NPCs will not support them");
			}
			packedWords = packed;
		}
		return packed;
	}

	static Loaded load(ResourceManager resources, Path folder) {
		WordLibrary.Builder words = new WordLibrary.Builder();
		loadDataPackWords(resources, words);
		loadConfigWords(folder.resolve("adLib").resolve("words"), words); // Used by older versions
		loadConfigWords(folder.resolve("words"), words);

		Map<BookCategory, BookNode.Folder> books = new EnumMap<>(BookCategory.class);
		for (BookCategory category : BookCategory.values()) {
			if (category != BookCategory.LOST) {
				books.put(category, BookLoader.load(folder, category, problem -> LostBooks.LOG.warn("Problem with book {}", problem)));
			}
		}
		return new Loaded(words.build(), books);
	}

	private static void loadDataPackWords(ResourceManager resources, WordLibrary.Builder words) {
		// The words of this mod come first, so that all data packs are able to replace them.
		List<Map.Entry<ResourceLocation, Resource>> files = WORD_FILES.listMatchingResources(resources).entrySet().stream()
				.sorted(Comparator.comparing((Map.Entry<ResourceLocation, Resource> entry) -> !entry.getKey().getNamespace().equals(LostBooks.ID))
						.thenComparing(entry -> entry.getKey().toString()))
				.toList();
		for (Map.Entry<ResourceLocation, Resource> file : files) {
			try (Reader reader = file.getValue().openAsReader()) {
				WordFiles.readJson(reader, words, problems(file.getKey() + " in data pack " + file.getValue().sourcePackId()));
			}
			catch (IOException | JsonParseException ex) {
				LostBooks.LOG.error("Can not read word library {}", file.getKey(), ex);
			}
		}
	}

	private static void loadConfigWords(Path folder, WordLibrary.Builder words) {
		if (!Files.isDirectory(folder))
			return;
		List<Path> files;
		try (Stream<Path> stream = Files.walk(folder)) {
			files = stream.filter(Files::isRegularFile).sorted().toList();
		}
		catch (IOException ex) {
			LostBooks.LOG.error("Can not read word libraries in {}", folder, ex);
			return;
		}
		for (Path file : files) {
			String name = file.getFileName().toString();
			try {
				if (name.endsWith(".json")) {
					WordFiles.readJson(new StringReader(BookText.decode(Files.readAllBytes(file))), words, problems(file.toString()));
				}
				else if (name.endsWith(".words")) {
					WordFiles.readLegacy(BookText.decode(Files.readAllBytes(file)), words, problems(file.toString()));
				}
			}
			catch (IOException ex) {
				LostBooks.LOG.error("Can not read word library {}", file, ex);
			}
		}
	}

	private static Consumer<String> problems(String file) {
		return problem -> LostBooks.LOG.warn("Problem with word library {}: {}", file, problem);
	}

	/** Reloads everything whenever the data packs are reloaded, e.g. by /reload. */
	public static final class ReloadListener extends SimplePreparableReloadListener<Loaded> {
		private final Path folder;

		/** @param folder the folder containing the customisable books and words */
		public ReloadListener(Path folder) {
			this.folder = folder;
		}

		@Override
		protected Loaded prepare(ResourceManager resources, ProfilerFiller profiler) {
			return load(resources, this.folder);
		}

		@Override
		protected void apply(Loaded loaded, ResourceManager resources, ProfilerFiller profiler) {
			server = loaded;
			packedWords = null;
			int wordCount = loaded.words.codes().stream().mapToInt(code -> loaded.words.words(code).size()).sum();
			LostBooks.LOG.info("Loaded {} unique, {} common and {} ad-lib books, and {} words for {} ad-lib tags", count(loaded, BookCategory.UNIQUE),
					count(loaded, BookCategory.COMMON), count(loaded, BookCategory.AD_LIB), wordCount, loaded.words.codes().size());
		}

		private static int count(Loaded loaded, BookCategory category) {
			return count(loaded.books.get(category));
		}

		private static int count(BookNode node) {
			return node instanceof BookNode.Folder folder ? folder.children().stream().mapToInt(ReloadListener::count).sum() : 1;
		}
	}
}
