package toast.lostbooks.platform;

import net.minecraft.advancements.Advancement;
import net.minecraft.network.chat.ComponentContents;
import net.minecraft.network.chat.contents.LiteralContents;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.trading.MerchantOffer;
import toast.lostbooks.data.WorldRecords;

/** Everything which differs between the supported versions of Minecraft and is needed by the shared code. */
public final class Platform {
	private Platform() {}

	/** Returns the text of a literal component, or null for any other type. */
	public static String literalText(ComponentContents contents) {
		if (contents == ComponentContents.EMPTY)
			return "";
		return contents instanceof LiteralContents literal ? literal.text() : null;
	}

	public static WorldRecords records(MinecraftServer server) {
		return ForgeWorldRecords.of(server);
	}

	public static Item dustyBook() {
		return Registration.DUSTY_BOOK.get();
	}

	public static MerchantOffer createOffer(int emeralds, ItemStack result, int maxUses, int experience) {
		return new MerchantOffer(new ItemStack(Items.EMERALD, emeralds), ItemStack.EMPTY, result, maxUses, experience, 0.05F);
	}

	public static void triggerReadBook(ServerPlayer player, ItemStack book, String path) {
		Registration.READ_BOOK.trigger(player, book, path);
	}

	/** Returns false if there is no such advancement. */
	public static boolean grantAdvancement(ServerPlayer player, String id) {
		ResourceLocation location = ResourceLocation.tryParse(id);
		Advancement advancement = location == null ? null : player.server.getAdvancements().getAdvancement(location);
		if (advancement == null)
			return false;
		for (String criterion : player.getAdvancements().getOrStartProgress(advancement).getRemainingCriteria()) {
			player.getAdvancements().award(advancement, criterion);
		}
		return true;
	}
}
