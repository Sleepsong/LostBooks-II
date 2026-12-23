package toast.lostbooks.platform;

import com.mojang.serialization.Codec;
import net.minecraft.world.item.Item;
import net.minecraftforge.common.loot.IGlobalLootModifier;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;
import toast.lostbooks.LostBooks;

final class Registration {
	private static final DeferredRegister<Item> ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS, LostBooks.ID);
	private static final DeferredRegister<Codec<? extends IGlobalLootModifier>> LOOT_MODIFIERS = DeferredRegister.create(ForgeRegistries.Keys.GLOBAL_LOOT_MODIFIER_SERIALIZERS, LostBooks.ID);

	static final RegistryObject<Item> DUSTY_BOOK = ITEMS.register("random_book", DustyBookItem::new);
	static final ReadBookTrigger READ_BOOK = new ReadBookTrigger();

	static {
		LOOT_MODIFIERS.register("dusty_books", () -> LootModifiers.DustyBooks.CODEC);
		LOOT_MODIFIERS.register("ad_libs", () -> LootModifiers.AdLibs.CODEC);
	}

	private Registration() {}

	static void register(IEventBus modBus) {
		ITEMS.register(modBus);
		LOOT_MODIFIERS.register(modBus);
	}
}
