package toast.lostbooks.platform;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.item.ItemStack;
import toast.lostbooks.LostBooks;
import toast.lostbooks.data.WorldRecords;

final class ForgeWorldRecords extends WorldRecords {
	static ForgeWorldRecords of(MinecraftServer server) {
		return server.overworld().getDataStorage().computeIfAbsent(ForgeWorldRecords::load, ForgeWorldRecords::new, LostBooks.ID);
	}

	private static ForgeWorldRecords load(CompoundTag tag) {
		ForgeWorldRecords records = new ForgeWorldRecords();
		records.read(tag, ItemStack::of);
		return records;
	}

	@Override
	public CompoundTag save(CompoundTag tag) {
		return this.write(tag, stack -> stack.save(new CompoundTag()));
	}
}
