package toast.lostbooks.command;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.exceptions.DynamicCommandExceptionType;
import com.mojang.brigadier.exceptions.SimpleCommandExceptionType;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import toast.lostbooks.core.adlib.AdLibSession;
import toast.lostbooks.core.adlib.WordLibrary;
import toast.lostbooks.core.book.BookNode;
import toast.lostbooks.library.BookFinder;
import toast.lostbooks.library.Libraries;
import toast.lostbooks.platform.BookStacks;
import toast.lostbooks.platform.Platform;
import toast.lostbooks.text.AdLibText;
import toast.lostbooks.text.GameWords;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;

import static net.minecraft.commands.Commands.argument;
import static net.minecraft.commands.Commands.literal;

public final class LostBooksCommand {
	private static final DynamicCommandExceptionType UNKNOWN_BOOK = new DynamicCommandExceptionType(path -> Component.translatable("commands.lostbooks.unknown_book", path));
	private static final DynamicCommandExceptionType UNKNOWN_TAG = new DynamicCommandExceptionType(tag -> Component.translatable("commands.lostbooks.unknown_tag", tag));
	private static final SimpleCommandExceptionType NO_ITEM = new SimpleCommandExceptionType(Component.translatable("commands.lostbooks.no_item"));

	private LostBooksCommand() {}

	public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
		dispatcher.register(literal("lostbooks").requires(source -> source.hasPermission(Commands.LEVEL_GAMEMASTERS))
				.then(literal("give").then(argument("targets", EntityArgument.players())
						.then(argument("book", StringArgumentType.greedyString())
								.suggests((context, builder) -> SharedSuggestionProvider.suggest(bookPaths(), builder))
								.executes(context -> give(context.getSource(), EntityArgument.getPlayers(context, "targets"), StringArgumentType.getString(context, "book"))))))
				.then(literal("reset").executes(context -> reset(context.getSource(), List.of(context.getSource().getPlayerOrException())))
						.then(argument("targets", EntityArgument.players()).executes(context -> reset(context.getSource(), EntityArgument.getPlayers(context, "targets")))))
				.then(literal("data").executes(context -> data(context.getSource())))
				.then(literal("tags").executes(context -> listTags(context.getSource()))
						.then(argument("tag", StringArgumentType.greedyString())
								.suggests((context, builder) -> SharedSuggestionProvider.suggest(Libraries.words().codes(), builder))
								.executes(context -> listWords(context.getSource(), StringArgumentType.getString(context, "tag")))))
				.then(literal("test").then(argument("text", StringArgumentType.greedyString()).executes(LostBooksCommand::test))));

		// The commands of the previous versions.
		dispatcher.register(literal("lbreset").requires(source -> source.hasPermission(Commands.LEVEL_GAMEMASTERS))
				.executes(context -> reset(context.getSource(), List.of(context.getSource().getPlayerOrException())))
				.then(argument("targets", EntityArgument.players()).executes(context -> reset(context.getSource(), EntityArgument.getPlayers(context, "targets")))));
		dispatcher.register(literal("lbnbt").requires(source -> source.hasPermission(Commands.LEVEL_GAMEMASTERS)).executes(context -> data(context.getSource())));
	}

	private static List<String> bookPaths() {
		List<String> paths = new ArrayList<>();
		Libraries.books().values().forEach(folder -> collectPaths(folder, paths));
		return paths;
	}

	private static void collectPaths(BookNode node, List<String> paths) {
		if (node instanceof BookNode.Folder folder) {
			folder.children().forEach(child -> collectPaths(child, paths));
		}
		else {
			paths.add(node.path());
		}
	}

	private static int give(CommandSourceStack source, Collection<ServerPlayer> targets, String path) throws CommandSyntaxException {
		BookNode.Book book = BookFinder.byPath(path);
		if (book == null)
			throw UNKNOWN_BOOK.create(path);
		for (ServerPlayer player : targets) {
			ItemStack stack = BookFinder.create(book, player);
			BookStacks.setInfo(stack, BookStacks.info(stack).claimed());
			Component name = stack.getHoverName();
			if (!player.getInventory().add(stack)) {
				player.drop(stack, false);
			}
			source.sendSuccess(() -> Component.translatable("commands.lostbooks.give", name, player.getDisplayName()), true);
		}
		return targets.size();
	}

	private static int reset(CommandSourceStack source, Collection<ServerPlayer> targets) {
		for (ServerPlayer player : targets) {
			int count = Platform.records(source.getServer()).reset(player.getUUID());
			source.sendSuccess(() -> Component.translatable("commands.lostbooks.reset", player.getDisplayName(), count), true);
		}
		return targets.size();
	}

	private static int data(CommandSourceStack source) throws CommandSyntaxException {
		ItemStack stack = source.getPlayerOrException().getMainHandItem();
		if (stack.isEmpty())
			throw NO_ITEM.create();
		source.sendSuccess(() -> Component.translatable("commands.lostbooks.data", stack.getHoverName(), BookStacks.describe(stack, source.registryAccess())), false);
		return 1;
	}

	private static int listTags(CommandSourceStack source) {
		Collection<String> codes = Libraries.words().allCodes();
		source.sendSuccess(() -> Component.translatable("commands.lostbooks.tags", codes.size(), String.join(", ", codes)), false);
		return codes.size();
	}

	private static int listWords(CommandSourceStack source, String tag) throws CommandSyntaxException {
		WordLibrary library = Libraries.words();
		Collection<String> words = library.words(tag).keySet();
		if (words.isEmpty())
			throw UNKNOWN_TAG.create(tag);
		source.sendSuccess(() -> Component.translatable("commands.lostbooks.words", tag, words.size(), String.join(", ", words)), false);
		return words.size();
	}

	private static int test(CommandContext<CommandSourceStack> context) {
		CommandSourceStack source = context.getSource();
		AdLibSession session = AdLibText.session(new GameWords(source.getLevel(), source.getPosition(), source.getEntity(), true));
		String text = session.resolve(StringArgumentType.getString(context, "text"));
		source.sendSuccess(() -> Component.literal(text), false);
		return 1;
	}
}
