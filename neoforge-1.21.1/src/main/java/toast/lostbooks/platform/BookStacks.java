package toast.lostbooks.platform;

import net.minecraft.ChatFormatting;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.network.chat.Component;
import net.minecraft.server.network.Filterable;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.ItemLore;
import net.minecraft.world.item.component.WrittenBookContent;
import toast.lostbooks.core.adlib.AdLibSession;
import toast.lostbooks.core.book.GeneratedBook;
import toast.lostbooks.library.BookInfo;
import toast.lostbooks.text.AdLibText;
import toast.lostbooks.text.BookPages;

import java.util.ArrayList;
import java.util.List;

/** Reads and writes the data of items. */
public final class BookStacks {
	private BookStacks() {}

	public static BookInfo info(ItemStack stack) {
		return stack.getOrDefault(Registration.BOOK_INFO.get(), BookInfo.NONE);
	}

	public static void setInfo(ItemStack stack, BookInfo info) {
		stack.set(Registration.BOOK_INFO.get(), info.equals(BookInfo.NONE) ? null : info);
	}

	/** Creates the item of a finished book, whose text is not going to be changed any more. */
	public static ItemStack create(GeneratedBook book, boolean markUnique) {
		ItemStack stack = new ItemStack(Items.WRITTEN_BOOK);
		stack.set(DataComponents.WRITTEN_BOOK_CONTENT, new WrittenBookContent(Filterable.passThrough(GeneratedBook.shortenTitle(book.title())), book.author(), 0,
				wrap(book.pages().stream().<Component>map(Component::literal).toList()), true));
		if (book.title().length() > GeneratedBook.MAX_TITLE_LENGTH) {
			stack.set(DataComponents.CUSTOM_NAME, Component.literal(book.title()).withStyle(style -> style.withItalic(false)));
		}
		if (book.unique() && markUnique) {
			stack.set(DataComponents.LORE, new ItemLore(List.of(Component.translatable("item.lostbooks.unique").withStyle(style -> style.withItalic(false).withColor(ChatFormatting.GOLD)))));
		}
		setInfo(stack, new BookInfo(book.path(), true, book.advancement()));
		return stack;
	}

	public static String title(ItemStack stack) {
		return stack.getOrDefault(DataComponents.WRITTEN_BOOK_CONTENT, WrittenBookContent.EMPTY).title().raw();
	}

	public static String author(ItemStack stack) {
		return stack.getOrDefault(DataComponents.WRITTEN_BOOK_CONTENT, WrittenBookContent.EMPTY).author();
	}

	/** @param signed whether the book has just been signed, which vanilla immediately marks as resolved */
	public static boolean mightContainTags(ItemStack stack, boolean signed) {
		Component customName = stack.get(DataComponents.CUSTOM_NAME);
		Component itemName = stack.get(DataComponents.ITEM_NAME);
		if (customName != null && AdLibText.mightContainTags(customName) || itemName != null && AdLibText.mightContainTags(itemName)
				|| stack.getOrDefault(DataComponents.LORE, ItemLore.EMPTY).lines().stream().anyMatch(AdLibText::mightContainTags))
			return true;
		WrittenBookContent book = stack.get(DataComponents.WRITTEN_BOOK_CONTENT);
		return book != null && (signed || !book.resolved()) && (AdLibSession.mightContainTags(book.title().raw()) || AdLibSession.mightContainTags(book.author())
				|| book.pages().stream().anyMatch(page -> AdLibText.mightContainTags(page.raw())));
	}

	/**
	 * Replaces all ad-lib tags of the item, which share their variables.
	 *
	 * @param signed whether the book has just been signed, which vanilla immediately marks as resolved
	 */
	public static void resolveText(ItemStack stack, AdLibSession session, boolean signed) {
		WrittenBookContent book = stack.get(DataComponents.WRITTEN_BOOK_CONTENT);
		// Books which have been opened before keep their text.
		if (book != null && (signed || !book.resolved())) {
			List<Component> before = new ArrayList<>();
			before.add(Component.literal(book.title().raw()));
			before.add(Component.literal(book.author()));
			book.pages().forEach(page -> before.add(page.raw()));
			List<Component> after = AdLibText.resolve(before, session);
			if (after != before) {
				stack.set(DataComponents.WRITTEN_BOOK_CONTENT, new WrittenBookContent(Filterable.passThrough(GeneratedBook.shortenTitle(after.get(0).getString())),
						after.get(1).getString(), book.generation(), wrap(BookPages.reflow(after.subList(2, after.size()))), book.resolved()));
			}
		}
		resolveName(stack, DataComponents.CUSTOM_NAME, session);
		resolveName(stack, DataComponents.ITEM_NAME, session);
		ItemLore lore = stack.get(DataComponents.LORE);
		if (lore != null) {
			List<Component> lines = AdLibText.resolve(lore.lines(), session);
			if (lines != lore.lines()) {
				stack.set(DataComponents.LORE, new ItemLore(lines));
			}
		}
	}

	private static void resolveName(ItemStack stack, DataComponentType<Component> type, AdLibSession session) {
		Component name = stack.get(type);
		if (name != null) {
			Component resolved = AdLibText.resolve(name, session);
			if (resolved != name) {
				stack.set(type, resolved);
			}
		}
	}

	private static List<Filterable<Component>> wrap(List<Component> pages) {
		return pages.stream().map(Filterable::passThrough).toList();
	}

	/** The data of the item in a readable format. */
	public static Component describe(ItemStack stack, RegistryAccess registries) {
		return NbtUtils.toPrettyComponent(stack.save(registries));
	}
}
