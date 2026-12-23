package toast.lostbooks.platform;

import com.google.gson.JsonObject;
import net.minecraft.advancements.critereon.AbstractCriterionTriggerInstance;
import net.minecraft.advancements.critereon.ContextAwarePredicate;
import net.minecraft.advancements.critereon.DeserializationContext;
import net.minecraft.advancements.critereon.ItemPredicate;
import net.minecraft.advancements.critereon.SerializationContext;
import net.minecraft.advancements.critereon.SimpleCriterionTrigger;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.GsonHelper;
import net.minecraft.world.item.ItemStack;
import toast.lostbooks.LostBooks;
import toast.lostbooks.library.ReadBookFilter;

/** Triggered when a player opens a written book. */
public final class ReadBookTrigger extends SimpleCriterionTrigger<ReadBookTrigger.Instance> {
	static final ResourceLocation ID = LostBooks.id("read_book");

	@Override
	public ResourceLocation getId() {
		return ID;
	}

	@Override
	protected Instance createInstance(JsonObject json, ContextAwarePredicate player, DeserializationContext context) {
		ReadBookFilter filter = new ReadBookFilter(GsonHelper.getAsString(json, "book", ""), GsonHelper.getAsString(json, "title", ""), GsonHelper.getAsString(json, "author", ""));
		return new Instance(player, filter, ItemPredicate.fromJson(json.get("item")));
	}

	void trigger(ServerPlayer player, ItemStack book, String path) {
		String title = BookStacks.title(book);
		String author = BookStacks.author(book);
		this.trigger(player, instance -> instance.filter.matches(path, title, author) && instance.item.matches(book));
	}

	public static final class Instance extends AbstractCriterionTriggerInstance {
		private final ReadBookFilter filter;
		private final ItemPredicate item;

		Instance(ContextAwarePredicate player, ReadBookFilter filter, ItemPredicate item) {
			super(ID, player);
			this.filter = filter;
			this.item = item;
		}

		@Override
		public JsonObject serializeToJson(SerializationContext context) {
			JsonObject json = super.serializeToJson(context);
			json.addProperty("book", this.filter.book());
			json.addProperty("title", this.filter.title());
			json.addProperty("author", this.filter.author());
			json.add("item", this.item.serializeToJson());
			return json;
		}
	}
}
