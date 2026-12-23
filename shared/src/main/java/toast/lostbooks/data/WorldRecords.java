package toast.lostbooks.data;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.nbt.Tag;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.saveddata.SavedData;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import java.util.UUID;
import java.util.function.Function;
import java.util.random.RandomGenerator;

/** Remembers which players have found which unique books, as well as all books which got lost. */
public abstract class WorldRecords extends SavedData {
	/** Keeps the size of the save file reasonable, even if somebody automates losing books. */
	private static final int MAX_LOST_BOOKS = 500;

	private final Map<UUID, Set<String>> found = new HashMap<>();
	private final List<ItemStack> lost = new ArrayList<>();

	public boolean hasFound(UUID player, String path) {
		return this.found.getOrDefault(player, Set.of()).contains(path);
	}

	public void markAsFound(UUID player, String path) {
		if (this.found.computeIfAbsent(player, key -> new TreeSet<>()).add(path)) {
			this.setDirty();
		}
	}

	/** Forgets all books found by the player and returns how many there were. */
	public int reset(UUID player) {
		Set<String> books = this.found.remove(player);
		this.setDirty();
		return books == null ? 0 : books.size();
	}

	public boolean hasLostBooks() {
		return !this.lost.isEmpty();
	}

	/** Returns false if there are too many lost books already. */
	public boolean addLostBook(ItemStack book) {
		if (this.lost.size() >= MAX_LOST_BOOKS)
			return false;
		this.lost.add(book.copy());
		this.setDirty();
		return true;
	}

	/** Returns a lost book, which will not be found again afterwards. */
	public ItemStack takeLostBook(RandomGenerator random) {
		if (this.lost.isEmpty())
			return ItemStack.EMPTY;
		this.setDirty();
		return this.lost.remove(random.nextInt(this.lost.size()));
	}

	protected void read(CompoundTag tag, Function<CompoundTag, ItemStack> stackReader) {
		CompoundTag players = tag.getCompound("Found");
		for (String key : players.getAllKeys()) {
			try {
				Set<String> books = new TreeSet<>();
				ListTag list = players.getList(key, Tag.TAG_STRING);
				for (int i = 0; i < list.size(); i++) {
					books.add(list.getString(i));
				}
				this.found.put(UUID.fromString(key), books);
			}
			catch (IllegalArgumentException ex) {
				// Not a valid UUID, somebody must have edited the file.
			}
		}
		ListTag list = tag.getList("Lost", Tag.TAG_COMPOUND);
		for (int i = 0; i < list.size(); i++) {
			ItemStack stack = stackReader.apply(list.getCompound(i));
			if (!stack.isEmpty()) {
				this.lost.add(stack);
			}
		}
	}

	protected CompoundTag write(CompoundTag tag, Function<ItemStack, Tag> stackWriter) {
		CompoundTag players = new CompoundTag();
		this.found.forEach((player, books) -> {
			ListTag list = new ListTag();
			books.forEach(book -> list.add(StringTag.valueOf(book)));
			players.put(player.toString(), list);
		});
		tag.put("Found", players);
		ListTag list = new ListTag();
		this.lost.forEach(stack -> list.add(stackWriter.apply(stack)));
		tag.put("Lost", list);
		return tag;
	}
}
