package toast.lostbooks.config;

import toast.lostbooks.core.book.BookCategory;

import java.util.EnumMap;
import java.util.Map;
import java.util.function.BooleanSupplier;
import java.util.function.DoubleSupplier;
import java.util.function.IntSupplier;
import java.util.function.Supplier;

public final class LostBooksConfig {
	// General
	public static BooleanSupplier unpackDefaultBooks;
	public static DoubleSupplier dropRate;
	public static BooleanSupplier chestLoot;
	public static BooleanSupplier markUnique;
	public static BooleanSupplier uniqueBlackouts;
	public static BooleanSupplier hardUniqueBlackouts;
	public static BooleanSupplier adaptiveDrops;
	public static DoubleSupplier lostBookCaptureRate;
	private static final Map<BookCategory, IntSupplier> CATEGORY_WEIGHTS = new EnumMap<>(BookCategory.class);

	// Lost books
	public static Supplier<String> lostBookWhitelist;
	public static Supplier<String> lostBookBlacklist;
	public static Supplier<String> lostBookBiomes;

	// Trading
	public static DoubleSupplier tradeChance;
	public static IntSupplier minBookCost;
	public static IntSupplier maxBookCost;
	public static BooleanSupplier sellLost;
	public static BooleanSupplier sellUnique;
	public static BooleanSupplier sellDustyBook;

	// Ad-libs
	public static BooleanSupplier adLibChat;
	public static BooleanSupplier adLibSystemMessages;
	public static BooleanSupplier adLibItems;
	public static BooleanSupplier adLibEntityNames;
	public static BooleanSupplier adLibSigns;

	// Client
	public static BooleanSupplier openToPreviousPage;
	public static BooleanSupplier pauseWhileReading;
	public static BooleanSupplier adLibDialogue;

	private LostBooksConfig() {}

	public static void defineCommon(ConfigBuilder config) {
		config.push("general", "General and/or miscellaneous options.");
		unpackDefaultBooks = config.bool("generateDefaultBookPackAtStart", true, "If true, the default books are unpacked into config/LostBooks when a new version of them is available. Existing files are never overwritten, and files you have deleted stay deleted until the default books are updated.");
		dropRate = config.chance("dropRate", 0.03, "The chance (from 0 to 1) for a book to be dropped by a mob killed by a player.");
		chestLoot = config.bool("addChestLoot", true, "If true, dusty books will generate as chest loot. The chances are defined by the loot modifier lostbooks:dusty_books, which can be overridden by a data pack.");
		markUnique = config.bool("markUnique", true, "If true, unique books say \"Unique\" in their tooltip, so people know which books they can not get again.");
		uniqueBlackouts = config.bool("uniqueBlackouts", true, "If true, unique books will not drop if every player on the server has picked one up.");
		hardUniqueBlackouts = config.bool("hardUniqueBlackouts", true, "If true, unique books can not be picked up by any player more than once. This only applies to newly found books, not to those given away by other players.");
		adaptiveDrops = config.bool("adaptiveDrops", true, "If true, non-unique books will drop more often to fill the place of blacked-out unique books.");
		lostBookCaptureRate = config.chance("lostBookCaptureRate", 1.0, "The chance (from 0 to 1) for written books which despawn to be saved to the list of \"lost\" books, to be found again later.");
		for (BookCategory category : BookCategory.values()) {
			CATEGORY_WEIGHTS.put(category, config.integer(category.id() + "BookWeight", category == BookCategory.UNIQUE ? 2 : 1, 0, 10_000, "The weighted chance that a found book belongs to the category \"" + category.folder + "\". 0 disables the category."));
		}
		config.pop();

		config.push("lostBookProperties", "Equivalent to a book properties file. Applies to all \"lost\" books.");
		lostBookWhitelist = config.string("whitelist", "", "Comma separated list of entities that lost books will drop from, e.g. minecraft:skeleton,#minecraft:raiders,Player. If left empty, they drop from hostile mobs, NPCs and merchants.");
		lostBookBlacklist = config.string("blacklist", "", "Comma separated list of entities that lost books will NOT drop from.");
		lostBookBiomes = config.string("biomes", "", "Comma separated list of biomes or biome tags that lost books will drop in, e.g. minecraft:desert,#minecraft:is_nether. If left empty, lost books will drop in all biomes.");
		config.pop();

		config.push("trading", "Options for trades with librarian villagers. They only affect villagers which have not decided on their trades yet.");
		tradeChance = config.chance("tradeChance", 0.8, "The chance (from 0 to 1) for a generated book to be considered as a possible trade option. (Not the direct chance for a librarian to be selling a book.)");
		minBookCost = config.integer("minBookCost", 2, 1, 64, "The minimum emerald cost a villager will charge for a book.");
		maxBookCost = config.integer("maxBookCost", 4, 1, 64, "The maximum emerald cost a villager will charge for a book.");
		sellLost = config.bool("sellLost", true, "If true, librarians will be able to find and sell lost books.");
		sellUnique = config.bool("sellUnique", false, "If true, librarians will be able to sell unique books. Trades ignore all unique blackout restrictions!");
		sellDustyBook = config.bool("sellDustyBook", true, "If true, librarians will be able to sell dusty books.");
		config.pop();

		config.push("adLib", "Where ad-lib tags such as @noun; are replaced. Ad-lib books always work, regardless of these options.");
		adLibChat = config.bool("chat", true, "Messages written by players, including commands like /say and /msg.");
		adLibSystemMessages = config.bool("systemMessages", true, "Everything else sent to the chat, action bar or as a title, for example by commands or other mods.");
		adLibItems = config.bool("items", true, "Written books, item names and item lore. The text is replaced permanently when a book is signed, or when the item is generated or obtained.");
		adLibEntityNames = config.bool("entityNames", true, "Names of mobs. The name is replaced permanently when it is given to the mob. Name tags keep their tags, so every mob gets another name.");
		adLibSigns = config.bool("signs", true, "Signs. The text is replaced permanently when the player has finished writing.");
		config.pop();
	}

	public static void defineClient(ConfigBuilder config) {
		config.push("utilities", "Various options relating to the book screen.");
		openToPreviousPage = config.bool("openToPreviousPage", true, "If true, books will reopen to the last page they were open to.");
		pauseWhileReading = config.bool("pauseWhileReading", false, "If true, having a book open will pause the game in singleplayer, as it does in vanilla.");
		config.pop();

		config.push("adLib", "Where ad-lib tags such as @noun; are replaced by the client.");
		adLibDialogue = config.bool("dialogue", true, "Dialogue of NPCs (MCA Reborn, Easy NPC) and chat messages defined by language files. New words are chosen every time the text is shown.");
		config.pop();
	}

	public static int weight(BookCategory category) {
		return CATEGORY_WEIGHTS.get(category).getAsInt();
	}
}
