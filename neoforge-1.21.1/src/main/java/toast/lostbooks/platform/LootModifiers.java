package toast.lostbooks.platform;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.storage.loot.LootContext;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.level.storage.loot.predicates.LootItemCondition;
import net.neoforged.neoforge.common.loot.IGlobalLootModifier;
import net.neoforged.neoforge.common.loot.LootModifier;
import toast.lostbooks.BookHooks;
import toast.lostbooks.config.LostBooksConfig;

import java.util.Map;

final class LootModifiers {
	private LootModifiers() {}

	/** Adds dusty books to the listed loot tables. */
	static final class DustyBooks extends LootModifier {
		static final MapCodec<DustyBooks> CODEC = RecordCodecBuilder.mapCodec(instance -> codecStart(instance)
				.and(Codec.unboundedMap(ResourceLocation.CODEC, Codec.floatRange(0.0F, 1.0F)).fieldOf("chances").forGetter(modifier -> modifier.chances))
				.apply(instance, DustyBooks::new));

		private final Map<ResourceLocation, Float> chances;

		private DustyBooks(LootItemCondition[] conditions, Map<ResourceLocation, Float> chances) {
			super(conditions);
			this.chances = chances;
		}

		@Override
		protected ObjectArrayList<ItemStack> doApply(ObjectArrayList<ItemStack> loot, LootContext context) {
			if (LostBooksConfig.chestLoot.getAsBoolean() && context.getRandom().nextFloat() < this.chances.getOrDefault(context.getQueriedLootTableId(), 0.0F)) {
				loot.add(new ItemStack(Platform.dustyBook()));
			}
			return loot;
		}

		@Override
		public MapCodec<? extends IGlobalLootModifier> codec() {
			return CODEC;
		}
	}

	/** Replaces ad-lib tags in names, lore and books, so that the finished text is already visible in the chest. */
	static final class AdLibs extends LootModifier {
		static final MapCodec<AdLibs> CODEC = RecordCodecBuilder.mapCodec(instance -> codecStart(instance).apply(instance, AdLibs::new));

		private AdLibs(LootItemCondition[] conditions) {
			super(conditions);
		}

		@Override
		protected ObjectArrayList<ItemStack> doApply(ObjectArrayList<ItemStack> loot, LootContext context) {
			Entity finder = context.getParamOrNull(LootContextParams.THIS_ENTITY);
			loot.forEach(stack -> BookHooks.resolveText(stack, finder));
			return loot;
		}

		@Override
		public MapCodec<? extends IGlobalLootModifier> codec() {
			return CODEC;
		}
	}
}
