package toast.lostbooks.client;

import com.google.gson.Gson;
import com.google.gson.JsonParseException;
import com.google.gson.reflect.TypeToken;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.BookEditScreen;
import net.minecraft.client.gui.screens.inventory.BookViewScreen;
import toast.lostbooks.LostBooks;
import toast.lostbooks.config.LostBooksConfig;
import toast.lostbooks.mixin.client.BookEditScreenAccessor;
import toast.lostbooks.mixin.client.BookViewScreenAccessor;

import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;

/** Remembers the last opened page of each book. Books are identified by their content, so items are not modified. */
public final class Bookmarks {
	private static final int MAX_BOOKMARKS = 1000;

	private static Path file;
	private static Map<String, Integer> pages;

	private Bookmarks() {}

	public static void init(Path configFolder) {
		file = configFolder.resolve("lostbooks-bookmarks.json");
	}

	/** Called before a screen is initialised. Lecterns and books of other mods are left alone. */
	public static void screenOpened(Screen screen) {
		if (!LostBooksConfig.openToPreviousPage.getAsBoolean())
			return;
		if (screen.getClass() == BookViewScreen.class) {
			BookViewScreenAccessor book = (BookViewScreenAccessor) screen;
			int page = pages().getOrDefault(key(book), 0);
			if (page > 0 && page < book.lostbooks$getBookAccess().getPageCount()) {
				book.lostbooks$setCurrentPage(page);
			}
		}
		else if (screen.getClass() == BookEditScreen.class) {
			BookEditScreenAccessor book = (BookEditScreenAccessor) screen;
			int page = pages().getOrDefault(key(book), 0);
			if (page > 0 && page < book.lostbooks$getPages().size()) {
				book.lostbooks$setCurrentPage(page);
			}
		}
	}

	public static void screenClosed(Screen screen) {
		if (!LostBooksConfig.openToPreviousPage.getAsBoolean())
			return;
		if (screen.getClass() == BookViewScreen.class) {
			BookViewScreenAccessor book = (BookViewScreenAccessor) screen;
			remember(key(book), book.lostbooks$getCurrentPage());
		}
		else if (screen.getClass() == BookEditScreen.class) {
			BookEditScreenAccessor book = (BookEditScreenAccessor) screen;
			remember(key(book), book.lostbooks$getCurrentPage());
		}
	}

	private static String key(BookViewScreenAccessor screen) {
		BookViewScreen.BookAccess book = screen.lostbooks$getBookAccess();
		StringBuilder text = new StringBuilder("view");
		for (int i = 0; i < book.getPageCount(); i++) {
			text.append('\f').append(book.getPage(i).getString());
		}
		return hash(text.toString());
	}

	private static String key(BookEditScreenAccessor screen) {
		return hash("edit\f" + String.join("\f", screen.lostbooks$getPages()));
	}

	private static String hash(String text) {
		return UUID.nameUUIDFromBytes(text.getBytes(StandardCharsets.UTF_8)).toString();
	}

	private static void remember(String key, int page) {
		Map<String, Integer> pages = pages();
		Integer previous = pages.remove(key);
		if (page > 0) {
			pages.put(key, page); // Moves it to the end, so that the oldest one is always the first.
			if (pages.size() > MAX_BOOKMARKS) {
				pages.remove(pages.keySet().iterator().next());
			}
		}
		if (page != (previous == null ? 0 : previous)) {
			save();
		}
	}

	private static Map<String, Integer> pages() {
		if (pages == null) {
			pages = new LinkedHashMap<>();
			if (file != null && Files.isRegularFile(file)) {
				try (Reader reader = Files.newBufferedReader(file)) {
					Map<String, Integer> saved = new Gson().fromJson(reader, new TypeToken<LinkedHashMap<String, Integer>>() {}.getType());
					if (saved != null) {
						pages.putAll(saved);
					}
				}
				catch (IOException | JsonParseException ex) {
					LostBooks.LOG.warn("Can not read bookmarks", ex);
				}
			}
		}
		return pages;
	}

	private static void save() {
		if (file == null)
			return;
		try (Writer writer = Files.newBufferedWriter(file)) {
			new Gson().toJson(pages, writer);
		}
		catch (IOException ex) {
			LostBooks.LOG.warn("Can not save bookmarks", ex);
		}
	}
}
