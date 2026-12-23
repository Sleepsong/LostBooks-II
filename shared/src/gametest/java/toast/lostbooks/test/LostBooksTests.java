package toast.lostbooks.test;

import io.netty.channel.embedded.EmbeddedChannel;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentUtils;
import net.minecraft.network.protocol.game.ClientboundSystemChatPacket;
import net.minecraft.network.protocol.game.ServerboundEditBookPacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.FilteredText;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.entity.npc.VillagerProfession;
import net.minecraft.world.entity.npc.VillagerTrades;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.trading.MerchantOffer;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BaseContainerBlockEntity;
import net.minecraft.world.level.block.entity.SignBlockEntity;
import net.minecraft.world.phys.AABB;
import toast.lostbooks.BookHooks;
import toast.lostbooks.api.AdLibs;
import toast.lostbooks.core.adlib.WordFiles;
import toast.lostbooks.core.book.BookCategory;
import toast.lostbooks.core.book.BookNode;
import toast.lostbooks.core.book.BookRules;
import toast.lostbooks.core.book.BookText;
import toast.lostbooks.data.WorldRecords;
import toast.lostbooks.library.BookFinder;
import toast.lostbooks.library.BookInfo;
import toast.lostbooks.library.Libraries;
import toast.lostbooks.platform.BookStacks;
import toast.lostbooks.platform.Platform;
import toast.lostbooks.text.TextHooks;

import java.io.IOException;
import java.util.List;
import java.util.Optional;

/** Run by the task runGameTestServer. */
public final class LostBooksTests {
	private static final String NAMESPACE = "lostbooks";
	private static final String TEMPLATE = "empty";
	private static final String UNIQUE_BOOK = "unique/higgins/1";

	@GameTest(templateNamespace = NAMESPACE, template = TEMPLATE)
	public static void librariesAreLoaded(GameTestHelper helper) throws IOException {
		helper.assertTrue(Libraries.words().words("noun.name").size() > 10, "The standard words are missing");
		helper.assertTrue(Libraries.words().knows("test.custom"), "The words of another data pack are missing");
		for (BookCategory category : List.of(BookCategory.UNIQUE, BookCategory.COMMON, BookCategory.AD_LIB)) {
			helper.assertTrue(!Libraries.books().get(category).children().isEmpty(), "There are no books of the category " + category);
		}
		helper.assertTrue(WordFiles.unpack(Libraries.packedWords()).codes().equals(Libraries.words().codes()), "The client would receive different words");
		helper.succeed();
	}

	@GameTest(templateNamespace = NAMESPACE, template = TEMPLATE)
	public static void entityNamesAreResolvedOnce(GameTestHelper helper) {
		Zombie zombie = helper.spawnWithNoFreeWill(EntityType.ZOMBIE, new BlockPos(2, 2, 2));
		zombie.setCustomName(Component.literal("@noun.name; the @test.custom;"));
		String name = zombie.getName().getString();
		helper.assertTrue(name.endsWith(" the works") && !name.contains("@"), "Wrong name: " + name);

		CompoundTag tag = zombie.saveWithoutId(new CompoundTag());
		Zombie copy = new Zombie(EntityType.ZOMBIE, helper.getLevel());
		copy.load(tag);
		helper.assertTrue(copy.getName().getString().equals(name), "The name was not saved: " + copy.getName().getString());

		zombie.setCustomName(Component.literal("mail@example.com; @unknown.tag;"));
		helper.assertTrue(zombie.getName().getString().equals("mail@example.com; @unknown.tag;"), "Unrelated text was changed: " + zombie.getName().getString());
		helper.succeed();
	}

	@GameTest(templateNamespace = NAMESPACE, template = TEMPLATE)
	public static void nameTagsKeepTheirTags(GameTestHelper helper) {
		ServerPlayer player = player(helper);
		ItemStack nameTag = Versioned.named(Items.NAME_TAG, Component.literal("@test.custom;"));
		player.getInventory().add(nameTag);
		Zombie zombie = helper.spawnWithNoFreeWill(EntityType.ZOMBIE, new BlockPos(2, 2, 2));
		helper.runAfterDelay(5, () -> {
			ItemStack stack = find(helper, player, Items.NAME_TAG);
			helper.assertTrue(stack.getHoverName().getString().equals("@test.custom;"), "The name tag was changed: " + stack.getHoverName().getString());
			stack.interactLivingEntity(player, zombie, InteractionHand.MAIN_HAND);
			helper.assertTrue(zombie.getName().getString().equals("works"), "Wrong name: " + zombie.getName().getString());
			finish(helper, player);
		});
	}

	@GameTest(templateNamespace = NAMESPACE, template = TEMPLATE)
	public static void signsAreResolved(GameTestHelper helper) {
		ServerPlayer player = player(helper);
		BlockPos pos = new BlockPos(2, 2, 2);
		helper.setBlock(pos, Blocks.OAK_SIGN);
		SignBlockEntity sign = (SignBlockEntity) helper.getBlockEntity(pos);
		sign.setAllowedPlayerEditor(player.getUUID());
		sign.updateSignText(player, true, List.of(FilteredText.passThrough("It @test.custom;"), FilteredText.EMPTY, FilteredText.EMPTY, FilteredText.passThrough("a@b.c; ok")));
		assertLine(helper, sign, true, 0, "It works");
		assertLine(helper, sign, true, 3, "a@b.c; ok");
		sign.setAllowedPlayerEditor(player.getUUID());
		sign.updateSignText(player, false, List.of(FilteredText.passThrough("@test.long;"), FilteredText.EMPTY, FilteredText.EMPTY, FilteredText.EMPTY));
		assertLine(helper, sign, false, 0, "a rather long");
		// Placed by a command or structure
		helper.runAfterDelay(3, () -> {
			run(helper, "data merge block " + at(helper, pos) + " {front_text:{messages:['\"@test.custom;\"','\"\"','\"\"','\"\"']}}");
			helper.runAfterDelay(3, () -> {
				assertLine(helper, sign, true, 0, "works");
				finish(helper, player);
			});
		});
	}

	@GameTest(templateNamespace = NAMESPACE, template = TEMPLATE)
	public static void signedBooksAreResolved(GameTestHelper helper) {
		ServerPlayer player = player(helper);
		player.getInventory().selected = 0;
		player.getInventory().setItem(0, new ItemStack(Items.WRITABLE_BOOK));
		player.connection.handleEditBook(new ServerboundEditBookPacket(0, List.of("@hero=noun.name; and @hero;", "@hero;", "#a; @test.custom;"), Optional.empty()));
		helper.runAfterDelay(5, () -> {
			helper.assertTrue(player.getInventory().getItem(0).is(Items.WRITABLE_BOOK), "The draft is gone");
			helper.assertTrue(Versioned.draftPages(player.getInventory().getItem(0)).get(1).equals("@hero;"), "The draft was changed");
			player.connection.handleEditBook(new ServerboundEditBookPacket(0, List.of("@hero=noun.name; and @hero;", "@hero;", "#a; @test.custom;"), Optional.of("It @test.custom;")));
			helper.runAfterDelay(5, () -> {
				ItemStack book = player.getInventory().getItem(0);
				helper.assertTrue(BookStacks.title(book).equals("It works"), "Wrong title: " + BookStacks.title(book));
				helper.assertTrue(BookStacks.author(book).equals(player.getName().getString()), "Wrong author: " + BookStacks.author(book));
				List<String> pages = Versioned.pages(book);
				helper.assertTrue(pages.get(0).equals(pages.get(1) + " and " + pages.get(1)) && !pages.get(1).contains("@"), "The variable is inconsistent: " + pages);
				helper.assertTrue(pages.get(2).equals("a works"), "Wrong article: " + pages.get(2));
				finish(helper, player);
			});
		});
	}

	@GameTest(templateNamespace = NAMESPACE, template = TEMPLATE)
	public static void obtainedItemsAreResolved(GameTestHelper helper) {
		ServerPlayer player = player(helper);
		player.getInventory().add(Versioned.named(Items.STICK, Component.literal("@noun.name;'s stick")));
		player.getInventory().add(Versioned.book("@test.custom;", "@c.test.custom;", List.of("@noun.name;")));
		helper.runAfterDelay(5, () -> {
			String name = find(helper, player, Items.STICK).getHoverName().getString();
			helper.assertTrue(name.endsWith("'s stick") && !name.contains("@"), "Wrong name: " + name);
			ItemStack book = find(helper, player, Items.WRITTEN_BOOK);
			helper.assertTrue(BookStacks.title(book).equals("works") && BookStacks.author(book).equals("Works"), "Wrong title or author: " + BookStacks.title(book) + ", " + BookStacks.author(book));
			String page = Versioned.pages(book).get(0);
			helper.assertTrue(!page.contains("@"), "Wrong page: " + page);
			helper.runAfterDelay(5, () -> {
				helper.assertTrue(find(helper, player, Items.STICK).getHoverName().getString().equals(name), "The name has changed again");
				helper.assertTrue(Versioned.pages(find(helper, player, Items.WRITTEN_BOOK)).get(0).equals(page), "The page has changed again");
				finish(helper, player);
			});
		});
	}

	@GameTest(templateNamespace = NAMESPACE, template = TEMPLATE)
	public static void messagesAreResolved(GameTestHelper helper) throws Exception {
		CommandSourceStack source = helper.getLevel().getServer().createCommandSourceStack();
		Component message = Component.empty().append(Component.literal("It ")).append(Component.translatable("chat.type.text", "@test.custom;", Component.literal("#a; @noun.name;")));
		// The same command sends its text to each player individually.
		String first = ComponentUtils.updateForEntity(source, message, null, 0).getString();
		String second = ComponentUtils.updateForEntity(source, message, null, 0).getString();
		helper.assertTrue(first.contains("works") && !first.contains("@") && !first.contains("#"), "Wrong text: " + first);
		helper.assertTrue(first.equals(second), "Players would see different texts: " + first + ", " + second);

		ServerPlayer player = player(helper);
		helper.assertTrue(TextHooks.chat(player, Component.literal("@test.custom;")).getString().equals("works"), "Chat messages are not resolved");
		helper.assertTrue(TextHooks.commandMessage(source, Component.literal("@test.custom;")).getString().equals("works"), "Command messages are not resolved");
		helper.assertTrue(AdLibs.resolve("@player.nearest;", player).equals(player.getName().getString()), "Wrong player: " + AdLibs.resolve("@player.nearest;", player));
		Component plain = Component.literal("nothing to do, me@home; 100%");
		helper.assertTrue(TextHooks.chat(player, plain) == plain, "Unrelated text was changed");
		finish(helper, player);
	}

	@GameTest(templateNamespace = NAMESPACE, template = TEMPLATE)
	public static void allPlayersReceiveTheSameText(GameTestHelper helper) {
		ServerPlayer first = player(helper);
		ServerPlayer second = player(helper);
		String filter = "{\"text\":\"" + first.getStringUUID() + " @noun.name; @random;\"}";
		run(helper, "tellraw @a " + filter);
		String text = lastMessage(first, first.getStringUUID());
		helper.assertTrue(text != null && !text.contains("@"), "Wrong message: " + text);
		helper.assertTrue(text.equals(lastMessage(second, first.getStringUUID())), "The players see different messages");

		Component broadcast = Component.literal(second.getStringUUID() + " @noun.name; @random;");
		helper.getLevel().getServer().getPlayerList().broadcastSystemMessage(broadcast, false);
		text = lastMessage(first, second.getStringUUID());
		helper.assertTrue(text != null && !text.contains("@"), "Wrong broadcast: " + text);
		helper.assertTrue(text.equals(lastMessage(second, second.getStringUUID())), "The players see different broadcasts");
		first.getServer().getPlayerList().remove(first);
		finish(helper, second);
	}

	/** Returns the last chat message sent to the player which contains the given text, or null. */
	private static String lastMessage(ServerPlayer player, String filter) {
		String found = null;
		for (Object packet : ((EmbeddedChannel) Versioned.connection(player).channel()).outboundMessages()) {
			if (packet instanceof ClientboundSystemChatPacket message && Versioned.text(message).contains(filter)) {
				found = Versioned.text(message);
			}
		}
		return found;
	}

	/** Otherwise nobody could look up which tags were used, for example in the dialogue of an NPC. */
	@GameTest(templateNamespace = NAMESPACE, template = TEMPLATE)
	public static void rawDataKeepsItsTags(GameTestHelper helper) {
		ServerPlayer player = player(helper);
		Component data = Component.translatable("commands.data.storage.query", "test:storage", "{text: \"#a; @test.custom;\"}");
		helper.assertTrue(TextHooks.systemMessage(player, data) == data, "The output of /data was changed");
		helper.getLevel().getServer().getCommands().performPrefixedCommand(player.createCommandSourceStack().withPermission(2), "lostbooks tags test.phrase");
		String words = lastMessage(player, "test.phrase");
		helper.assertTrue(words != null && words.contains("@noun"), "The words of a tag were changed: " + words);
		Component other = Component.translatable("commands.help.failed", "@test.custom;");
		helper.assertTrue(TextHooks.systemMessage(player, other) != other, "The arguments of other messages should be resolved");
		finish(helper, player);
	}

	@GameTest(templateNamespace = NAMESPACE, template = TEMPLATE)
	public static void chestsContainDustyBooks(GameTestHelper helper) {
		BlockPos pos = new BlockPos(2, 2, 2);
		helper.setBlock(pos, Blocks.CHEST);
		int books = 0;
		for (int i = 0; i < 60; i++) {
			run(helper, "loot insert " + at(helper, pos) + " loot minecraft:chests/simple_dungeon");
			BaseContainerBlockEntity chest = (BaseContainerBlockEntity) helper.getBlockEntity(pos);
			books += chest.countItem(Platform.dustyBook());
			chest.clearContent();
		}
		helper.assertTrue(books > 10 && books < 50, "Found " + books + " books in 60 chests");
		helper.succeed();
	}

	@GameTest(templateNamespace = NAMESPACE, template = TEMPLATE)
	public static void mobsDropBooks(GameTestHelper helper) {
		ServerPlayer player = player(helper);
		for (int i = 0; i < 500; i++) {
			Zombie zombie = helper.spawnWithNoFreeWill(EntityType.ZOMBIE, new BlockPos(2, 2, 2));
			zombie.hurt(helper.getLevel().damageSources().playerAttack(player), 1000.0F);
		}
		List<ItemEntity> drops = helper.getLevel().getEntitiesOfClass(ItemEntity.class, new AABB(helper.absolutePos(new BlockPos(2, 2, 2))).inflate(4.0), item -> item.getItem().is(Items.WRITTEN_BOOK));
		helper.assertTrue(!drops.isEmpty() && drops.size() < 60, "500 zombies have dropped " + drops.size() + " books");
		for (ItemEntity drop : drops) {
			helper.assertTrue(BookStacks.info(drop.getItem()).fresh() && !Versioned.pages(drop.getItem()).isEmpty(), "Not a proper book: " + drop.getItem());
			drop.discard();
		}
		finish(helper, player);
	}

	@GameTest(templateNamespace = NAMESPACE, template = TEMPLATE)
	public static void allBooksMayContainTags(GameTestHelper helper) {
		BookText text = BookText.parse("Diary of @hero=noun.name;\n@hero;\nIt @test.custom;, says @hero;. @unknown.tag;", false);
		ItemStack book = BookFinder.create(new BookNode.Book("common/test", 100, BookRules.DEFAULT, text, ""), null);
		String author = BookStacks.author(book);
		helper.assertTrue(!author.contains("@") && BookStacks.title(book).equals("Diary of " + author), "Wrong title or author: " + BookStacks.title(book) + ", " + author);
		String page = Versioned.pages(book).get(0);
		helper.assertTrue(page.equals("It works, says " + author + ". @unknown.tag;"), "Wrong text: " + page);

		BookNode.Book howTo = BookFinder.byPath("common/howTo/adLib");
		String pages = String.join("", Versioned.pages(BookFinder.create(howTo, null))).replace("\u200c", "");
		helper.assertTrue(pages.contains("@noun.plural;") && pages.contains("#a;"), "The examples of the instructions were replaced: " + pages);
		helper.succeed();
	}

	@GameTest(templateNamespace = NAMESPACE, template = TEMPLATE)
	public static void uniqueBooksAreFoundOnce(GameTestHelper helper) {
		ServerPlayer player = player(helper);
		WorldRecords records = Platform.records(helper.getLevel().getServer());
		BookNode.Book node = BookFinder.byPath(UNIQUE_BOOK);
		helper.assertTrue(node != null, "There is no book " + UNIQUE_BOOK);
		player.getInventory().add(BookFinder.create(node, player));
		helper.assertTrue(!records.hasFound(player.getUUID(), UNIQUE_BOOK), "Found too early");
		helper.runAfterDelay(5, () -> {
			helper.assertTrue(records.hasFound(player.getUUID(), UNIQUE_BOOK), "The book was not marked as found");
			ItemStack book = find(helper, player, Items.WRITTEN_BOOK);
			helper.assertTrue(!BookStacks.info(book).fresh() && !BookHooks.isPickupDenied(player, book), "The book still counts as new");
			helper.assertTrue(BookHooks.isPickupDenied(player, BookFinder.create(node, player)), "The book can be found again");
			helper.assertTrue(records.reset(player.getUUID()) == 1 && !BookHooks.isPickupDenied(player, BookFinder.create(node, player)), "Resetting has no effect");
			finish(helper, player);
		});
	}

	@GameTest(templateNamespace = NAMESPACE, template = TEMPLATE)
	public static void dustyBooksBecomeBooks(GameTestHelper helper) {
		ServerPlayer player = player(helper);
		player.getInventory().selected = 0;
		for (int i = 0; i < 30; i++) {
			player.getInventory().clearContent();
			ItemStack stack = new ItemStack(Platform.dustyBook());
			player.getInventory().setItem(0, stack);
			player.getCooldowns().removeCooldown(Platform.dustyBook());
			player.gameMode.useItem(player, helper.getLevel(), stack, InteractionHand.MAIN_HAND);
			ItemStack book = find(helper, player, Items.WRITTEN_BOOK);
			helper.assertTrue(!Versioned.pages(book).isEmpty() && !BookStacks.info(book).fresh(), "Not a proper book: " + book);
		}
		finish(helper, player);
	}

	/** Some mods call these without a villager or world, see issue 4 of the original project. */
	@GameTest(templateNamespace = NAMESPACE, template = TEMPLATE)
	public static void librariansSellBooks(GameTestHelper helper) {
		int written = 0;
		int dusty = 0;
		for (int i = 0; i < 50; i++) {
			for (VillagerTrades.ItemListing listing : VillagerTrades.TRADES.get(VillagerProfession.LIBRARIAN).get(1)) {
				if (!listing.getClass().getName().contains("lostbooks"))
					continue;
				MerchantOffer offer = listing.getOffer(null, helper.getLevel().random);
				if (offer != null && offer.getResult().is(Items.WRITTEN_BOOK)) {
					written++;
					BookInfo info = BookStacks.info(offer.getResult());
					helper.assertTrue(!info.isUnique() && !info.fresh(), "This book must not be sold: " + info);
				}
				else if (offer != null) {
					helper.assertTrue(offer.getResult().is(Platform.dustyBook()), "Unexpected offer: " + offer.getResult());
					dusty++;
				}
			}
		}
		helper.assertTrue(written > 20 && dusty == 50, "Librarians sell " + written + " written and " + dusty + " dusty books");
		helper.succeed();
	}

	/** In a batch of its own, because the mobs and dusty books of other tests might bring back the lost book first. */
	@GameTest(templateNamespace = NAMESPACE, template = TEMPLATE, batch = "lostBooks")
	public static void despawnedBooksAreFoundAgain(GameTestHelper helper) {
		WorldRecords records = Platform.records(helper.getLevel().getServer());
		BlockPos pos = helper.absolutePos(new BlockPos(2, 2, 2));
		ItemStack book = Versioned.book("Diary", "Somebody", List.of("Dear diary"));
		ItemEntity item = new ItemEntity(helper.getLevel(), pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5, book.copy());
		item.lifespan = 3;
		helper.getLevel().addFreshEntity(item);
		helper.runAfterDelay(10, () -> {
			helper.assertTrue(item.isRemoved(), "The book did not despawn");
			helper.assertTrue(records.hasLostBooks(), "The book was not remembered");
			ItemStack found = records.takeLostBook(new java.util.Random());
			helper.assertTrue(ItemStack.matches(found, book), "The book has changed: " + found);
			helper.assertTrue(!records.hasLostBooks(), "The book can be found twice");
			helper.succeed();
		});
	}

	@GameTest(templateNamespace = NAMESPACE, template = TEMPLATE)
	public static void readingGrantsAdvancements(GameTestHelper helper) {
		ServerPlayer player = player(helper);
		helper.assertTrue(!Versioned.hasAdvancement(player, "lostbookstest:read_unique") && !Versioned.hasAdvancement(player, "lostbookstest:granted"), "Granted too early");
		BookHooks.bookOpened(player, BookFinder.create(BookFinder.byPath("common/sonnet"), player));
		helper.assertTrue(!Versioned.hasAdvancement(player, "lostbookstest:read_unique"), "The conditions are ignored");
		ItemStack book = BookFinder.create(BookFinder.byPath(UNIQUE_BOOK), player);
		BookStacks.setInfo(book, new BookInfo(UNIQUE_BOOK, false, "lostbookstest:granted"));
		player.getInventory().selected = 0;
		player.getInventory().setItem(0, book);
		player.gameMode.useItem(player, helper.getLevel(), player.getMainHandItem(), InteractionHand.MAIN_HAND);
		helper.assertTrue(Versioned.hasAdvancement(player, "lostbookstest:read_unique"), "The criterion was not triggered");
		helper.assertTrue(Versioned.hasAdvancement(player, "lostbookstest:granted"), "The advancement of the book was not granted");
		finish(helper, player);
	}

	@GameTest(templateNamespace = NAMESPACE, template = TEMPLATE)
	public static void commandsWork(GameTestHelper helper) {
		ServerPlayer player = player(helper);
		run(helper, "execute as " + player.getStringUUID() + " run lostbooks give @s " + UNIQUE_BOOK);
		helper.assertTrue(BookStacks.info(find(helper, player, Items.WRITTEN_BOOK)).path().equals(UNIQUE_BOOK), "The wrong book was given");
		player.getInventory().clearContent();
		for (BookNode.Folder folder : Libraries.books().values()) {
			createAll(folder, player);
		}
		finish(helper, player);
	}

	private static void createAll(BookNode node, ServerPlayer player) {
		if (node instanceof BookNode.Folder folder) {
			folder.children().forEach(child -> createAll(child, player));
		}
		else if (Versioned.pages(BookFinder.create((BookNode.Book) node, player)).isEmpty())
			throw new IllegalStateException("The book " + node.path() + " is empty");
	}

	private static ServerPlayer player(GameTestHelper helper) {
		ServerPlayer player = Versioned.player(helper);
		BlockPos pos = helper.absolutePos(new BlockPos(1, 2, 1));
		player.moveTo(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5);
		player.getAbilities().instabuild = false;
		return player;
	}

	private static void finish(GameTestHelper helper, ServerPlayer player) {
		player.getServer().getPlayerList().remove(player);
		helper.succeed();
	}

	private static ItemStack find(GameTestHelper helper, ServerPlayer player, net.minecraft.world.item.Item item) {
		Inventory inventory = player.getInventory();
		for (int i = 0; i < inventory.getContainerSize(); i++) {
			if (inventory.getItem(i).is(item))
				return inventory.getItem(i);
		}
		helper.fail("The player does not have " + item);
		return ItemStack.EMPTY;
	}

	private static void assertLine(GameTestHelper helper, SignBlockEntity sign, boolean front, int line, String expected) {
		String text = sign.getText(front).getMessage(line, false).getString();
		helper.assertTrue(text.equals(expected), "Line " + line + " should be '" + expected + "' and not '" + text + "'");
	}

	private static String at(GameTestHelper helper, BlockPos pos) {
		BlockPos absolute = helper.absolutePos(pos);
		return absolute.getX() + " " + absolute.getY() + " " + absolute.getZ();
	}

	private static void run(GameTestHelper helper, String command) {
		helper.getLevel().getServer().getCommands().performPrefixedCommand(helper.getLevel().getServer().createCommandSourceStack().withSuppressedOutput(), command);
	}
}
