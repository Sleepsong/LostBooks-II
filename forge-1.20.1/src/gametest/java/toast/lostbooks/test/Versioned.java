package toast.lostbooks.test;

import com.mojang.authlib.GameProfile;
import io.netty.channel.embedded.EmbeddedChannel;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.Connection;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.network.protocol.game.ClientboundSystemChatPacket;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraftforge.event.RegisterGameTestsEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.List;
import java.util.UUID;

@Mod.EventBusSubscriber(modid = "lostbooks", bus = Mod.EventBusSubscriber.Bus.MOD)
public final class Versioned {
	@SubscribeEvent
	public static void registerTests(RegisterGameTestsEvent event) {
		event.register(LostBooksTests.class);
	}

	/** The player provided by the game has no usable connection. */
	static ServerPlayer player(GameTestHelper helper) {
		MinecraftServer server = helper.getLevel().getServer();
		ServerPlayer player = new ServerPlayer(server, helper.getLevel(), new GameProfile(UUID.randomUUID(), "test-player"));
		Connection connection = new Connection(PacketFlow.SERVERBOUND);
		new EmbeddedChannel(connection);
		server.getPlayerList().placeNewPlayer(connection, player);
		return player;
	}

	static Connection connection(ServerPlayer player) {
		return player.connection.connection;
	}

	static String text(ClientboundSystemChatPacket packet) {
		return packet.content().getString();
	}

	static ItemStack named(Item item, Component name) {
		return new ItemStack(item).setHoverName(name);
	}

	static ItemStack book(String title, String author, List<String> pages) {
		ItemStack stack = new ItemStack(Items.WRITTEN_BOOK);
		stack.addTagElement("title", StringTag.valueOf(title));
		stack.addTagElement("author", StringTag.valueOf(author));
		ListTag list = new ListTag();
		pages.forEach(page -> list.add(StringTag.valueOf(Component.Serializer.toJson(Component.literal(page)))));
		stack.addTagElement("pages", list);
		return stack;
	}

	static List<String> pages(ItemStack book) {
		return book.getOrCreateTag().getList("pages", Tag.TAG_STRING).stream().map(page -> Component.Serializer.fromJson(page.getAsString()).getString()).toList();
	}

	static List<String> draftPages(ItemStack book) {
		return book.getOrCreateTag().getList("pages", Tag.TAG_STRING).stream().map(Tag::getAsString).toList();
	}

	static boolean hasAdvancement(ServerPlayer player, String id) {
		return player.getAdvancements().getOrStartProgress(player.server.getAdvancements().getAdvancement(new ResourceLocation(id))).isDone();
	}
}
