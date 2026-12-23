package toast.lostbooks.platform;

import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.saveddata.SavedData;
import toast.lostbooks.LostBooks;
import toast.lostbooks.data.WorldRecords;

final class NeoForgeWorldRecords extends WorldRecords {
	private static final SavedData.Factory<NeoForgeWorldRecords> FACTORY = new SavedData.Factory<>(NeoForgeWorldRecords::new, NeoForgeWorldRecords::load);

	static NeoForgeWorldRecords of(MinecraftServer server) {
		return server.overworld().getDataStorage().computeIfAbsent(FACTORY, LostBooks.ID);
	}

	private static NeoForgeWorldRecords load(CompoundTag tag, HolderLookup.Provider registries) {
		NeoForgeWorldRecords records = new NeoForgeWorldRecords();
		records.read(tag, stack -> ItemStack.parseOptional(registries, stack));
		return records;
	}

	@Override
	public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
		return this.write(tag, stack -> stack.save(registries));
	}
}
