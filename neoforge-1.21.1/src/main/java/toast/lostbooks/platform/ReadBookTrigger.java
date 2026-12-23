package toast.lostbooks.platform;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.advancements.critereon.ContextAwarePredicate;
import net.minecraft.advancements.critereon.EntityPredicate;
import net.minecraft.advancements.critereon.ItemPredicate;
import net.minecraft.advancements.critereon.SimpleCriterionTrigger;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import toast.lostbooks.library.ReadBookFilter;

import java.util.Optional;

/** Triggered when a player opens a written book. */
public final class ReadBookTrigger extends SimpleCriterionTrigger<ReadBookTrigger.Instance> {
	@Override
	public Codec<Instance> codec() {
		return Instance.CODEC;
	}

	void trigger(ServerPlayer player, ItemStack book, String path) {
		String title = BookStacks.title(book);
		String author = BookStacks.author(book);
		this.trigger(player, instance -> new ReadBookFilter(instance.book, instance.title, instance.author).matches(path, title, author)
				&& (instance.item.isEmpty() || instance.item.get().test(book)));
	}

	public record Instance(Optional<ContextAwarePredicate> player, String book, String title, String author, Optional<ItemPredicate> item) implements SimpleCriterionTrigger.SimpleInstance {
		static final Codec<Instance> CODEC = RecordCodecBuilder.create(instance -> instance.group(
				EntityPredicate.ADVANCEMENT_CODEC.optionalFieldOf("player").forGetter(Instance::player),
				Codec.STRING.optionalFieldOf("book", "").forGetter(Instance::book),
				Codec.STRING.optionalFieldOf("title", "").forGetter(Instance::title),
				Codec.STRING.optionalFieldOf("author", "").forGetter(Instance::author),
				ItemPredicate.CODEC.optionalFieldOf("item").forGetter(Instance::item)).apply(instance, Instance::new));
	}
}
