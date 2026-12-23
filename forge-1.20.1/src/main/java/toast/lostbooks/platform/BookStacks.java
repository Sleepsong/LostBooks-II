package toast.lostbooks.platform;

import net.minecraft.ChatFormatting;
import net.minecraft.core.RegistryAccess;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.nbt.StringTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.WrittenBookItem;
import toast.lostbooks.core.adlib.AdLibSession;
import toast.lostbooks.core.book.GeneratedBook;
import toast.lostbooks.library.BookInfo;
import toast.lostbooks.text.AdLibText;
import toast.lostbooks.text.BookPages;

import java.util.ArrayList;
import java.util.List;

/** Reads and writes the data of items. */
public final class BookStacks {
	private static final String INFO = "LostBooks";
	private static final String FRESH = "Fresh";
	private static final String PATH = "Book";
	private static final String ADVANCEMENT = "Advancement";

	private BookStacks() {}

	public static BookInfo info(ItemStack stack) {
		CompoundTag tag = stack.getTagElement(INFO);
		return tag == null ? BookInfo.NONE : new BookInfo(tag.getString(PATH), tag.getBoolean(FRESH), tag.getString(ADVANCEMENT));
	}

	public static void setInfo(ItemStack stack, BookInfo info) {
		if (info.equals(BookInfo.NONE)) {
			stack.removeTagKey(INFO);
			return;
		}
		CompoundTag tag = new CompoundTag();
		tag.putString(PATH, info.path());
		if (info.fresh()) {
			tag.putBoolean(FRESH, true);
		}
		if (!info.advancement().isEmpty()) {
			tag.putString(ADVANCEMENT, info.advancement());
		}
		stack.addTagElement(INFO, tag);
	}

	/** Creates the item of a finished book, whose text is not going to be changed any more. */
	public static ItemStack create(GeneratedBook book, boolean markUnique) {
		ItemStack stack = new ItemStack(Items.WRITTEN_BOOK);
		CompoundTag tag = stack.getOrCreateTag();
		tag.putString(WrittenBookItem.TAG_TITLE, GeneratedBook.shortenTitle(book.title()));
		tag.putString(WrittenBookItem.TAG_AUTHOR, book.author());
		tag.putBoolean(WrittenBookItem.TAG_RESOLVED, true);
		tag.put(WrittenBookItem.TAG_PAGES, writeComponents(book.pages().stream().<Component>map(Component::literal).toList()));
		if (book.title().length() > GeneratedBook.MAX_TITLE_LENGTH) {
			stack.setHoverName(Component.literal(book.title()).withStyle(style -> style.withItalic(false)));
		}
		if (book.unique() && markUnique) {
			stack.getOrCreateTagElement(ItemStack.TAG_DISPLAY).put(ItemStack.TAG_LORE,
					writeComponents(List.of(Component.translatable("item.lostbooks.unique").withStyle(style -> style.withItalic(false).withColor(ChatFormatting.GOLD)))));
		}
		setInfo(stack, new BookInfo(book.path(), true, book.advancement()));
		return stack;
	}

	public static String title(ItemStack stack) {
		return stack.getTag() == null ? "" : stack.getTag().getString(WrittenBookItem.TAG_TITLE);
	}

	public static String author(ItemStack stack) {
		return stack.getTag() == null ? "" : stack.getTag().getString(WrittenBookItem.TAG_AUTHOR);
	}

	/** @param signed whether the book has just been signed, so its text is new in any case */
	public static boolean mightContainTags(ItemStack stack, boolean signed) {
		CompoundTag tag = stack.getTag();
		if (tag == null)
			return false;
		CompoundTag display = tag.getCompound(ItemStack.TAG_DISPLAY);
		// Components are stored as JSON, where neither of the relevant characters is escaped.
		if (AdLibSession.mightContainTags(display.getString(ItemStack.TAG_DISPLAY_NAME)) || mightContainTags(display.getList(ItemStack.TAG_LORE, Tag.TAG_STRING)))
			return true;
		return (signed || hasUnresolvedPages(stack)) && (AdLibSession.mightContainTags(title(stack)) || AdLibSession.mightContainTags(author(stack))
				|| mightContainTags(tag.getList(WrittenBookItem.TAG_PAGES, Tag.TAG_STRING)));
	}

	private static boolean mightContainTags(ListTag list) {
		for (int i = 0; i < list.size(); i++) {
			if (AdLibSession.mightContainTags(list.getString(i)))
				return true;
		}
		return false;
	}

	/** Books which have been opened before keep their text. */
	private static boolean hasUnresolvedPages(ItemStack stack) {
		return stack.is(Items.WRITTEN_BOOK) && stack.getTag() != null && !stack.getTag().getBoolean(WrittenBookItem.TAG_RESOLVED);
	}

	/**
	 * Replaces all ad-lib tags of the item, which share their variables.
	 *
	 * @param signed whether the book has just been signed, so its text is new in any case
	 */
	public static void resolveText(ItemStack stack, AdLibSession session, boolean signed) {
		CompoundTag tag = stack.getTag();
		if (tag == null)
			return;
		if (signed || hasUnresolvedPages(stack)) {
			List<Component> before = new ArrayList<>();
			before.add(Component.literal(title(stack)));
			before.add(Component.literal(author(stack)));
			before.addAll(readComponents(tag.getList(WrittenBookItem.TAG_PAGES, Tag.TAG_STRING)));
			List<Component> after = AdLibText.resolve(before, session);
			if (after != before) {
				tag.putString(WrittenBookItem.TAG_TITLE, GeneratedBook.shortenTitle(after.get(0).getString()));
				tag.putString(WrittenBookItem.TAG_AUTHOR, after.get(1).getString());
				tag.put(WrittenBookItem.TAG_PAGES, writeComponents(BookPages.reflow(after.subList(2, after.size()))));
				tag.remove(WrittenBookItem.TAG_FILTERED_TITLE);
				tag.remove(WrittenBookItem.TAG_FILTERED_PAGES);
			}
		}
		if (stack.hasCustomHoverName()) {
			Component name = stack.getHoverName();
			Component resolved = AdLibText.resolve(name, session);
			if (resolved != name) {
				stack.setHoverName(resolved);
			}
		}
		CompoundTag display = stack.getTagElement(ItemStack.TAG_DISPLAY);
		if (display != null && display.contains(ItemStack.TAG_LORE, Tag.TAG_LIST)) {
			List<Component> lore = readComponents(display.getList(ItemStack.TAG_LORE, Tag.TAG_STRING));
			List<Component> resolved = AdLibText.resolve(lore, session);
			if (resolved != lore) {
				display.put(ItemStack.TAG_LORE, writeComponents(resolved));
			}
		}
	}

	private static List<Component> readComponents(ListTag list) {
		List<Component> components = new ArrayList<>(list.size());
		for (int i = 0; i < list.size(); i++) {
			Component component = null;
			try {
				component = Component.Serializer.fromJson(list.getString(i));
			}
			catch (RuntimeException ex) {
				// Not valid, which makes it plain text.
			}
			components.add(component == null ? Component.literal(list.getString(i)) : component);
		}
		return components;
	}

	private static ListTag writeComponents(List<Component> components) {
		ListTag list = new ListTag();
		components.forEach(component -> list.add(StringTag.valueOf(Component.Serializer.toJson(component))));
		return list;
	}

	/** The data of the item in a readable format. */
	public static Component describe(ItemStack stack, RegistryAccess registries) {
		return NbtUtils.toPrettyComponent(stack.save(new CompoundTag()));
	}
}
