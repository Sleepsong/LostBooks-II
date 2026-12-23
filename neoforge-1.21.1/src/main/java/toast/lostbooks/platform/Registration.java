package toast.lostbooks.platform;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.advancements.CriterionTrigger;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.loot.IGlobalLootModifier;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NeoForgeRegistries;
import toast.lostbooks.LostBooks;
import toast.lostbooks.library.BookInfo;

final class Registration {
	private static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(LostBooks.ID);
	private static final DeferredRegister.DataComponents DATA_COMPONENTS = DeferredRegister.createDataComponents(Registries.DATA_COMPONENT_TYPE, LostBooks.ID);
	private static final DeferredRegister<CriterionTrigger<?>> TRIGGERS = DeferredRegister.create(Registries.TRIGGER_TYPE, LostBooks.ID);
	private static final DeferredRegister<MapCodec<? extends IGlobalLootModifier>> LOOT_MODIFIERS = DeferredRegister.create(NeoForgeRegistries.Keys.GLOBAL_LOOT_MODIFIER_SERIALIZERS, LostBooks.ID);

	private static final Codec<BookInfo> INFO_CODEC = RecordCodecBuilder.create(instance -> instance.group(
			Codec.STRING.fieldOf("book").forGetter(BookInfo::path),
			Codec.BOOL.optionalFieldOf("fresh", false).forGetter(BookInfo::fresh),
			Codec.STRING.optionalFieldOf("advancement", "").forGetter(BookInfo::advancement)).apply(instance, BookInfo::new));
	private static final StreamCodec<RegistryFriendlyByteBuf, BookInfo> INFO_STREAM_CODEC = StreamCodec.composite(ByteBufCodecs.STRING_UTF8, BookInfo::path,
			ByteBufCodecs.BOOL, BookInfo::fresh, ByteBufCodecs.STRING_UTF8, BookInfo::advancement, BookInfo::new);

	static final DeferredItem<DustyBookItem> DUSTY_BOOK = ITEMS.register("random_book", DustyBookItem::new);
	static final DeferredHolder<DataComponentType<?>, DataComponentType<BookInfo>> BOOK_INFO = DATA_COMPONENTS.registerComponentType("book_info", builder -> builder.persistent(INFO_CODEC).networkSynchronized(INFO_STREAM_CODEC));
	static final DeferredHolder<CriterionTrigger<?>, ReadBookTrigger> READ_BOOK = TRIGGERS.register("read_book", ReadBookTrigger::new);

	static {
		LOOT_MODIFIERS.register("dusty_books", () -> LootModifiers.DustyBooks.CODEC);
		LOOT_MODIFIERS.register("ad_libs", () -> LootModifiers.AdLibs.CODEC);
	}

	private Registration() {}

	static void register(IEventBus modBus) {
		ITEMS.register(modBus);
		DATA_COMPONENTS.register(modBus);
		TRIGGERS.register(modBus);
		LOOT_MODIFIERS.register(modBus);
	}
}
