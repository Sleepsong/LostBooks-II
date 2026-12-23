package toast.lostbooks.test;

import com.mojang.authlib.GameProfile;
import io.netty.channel.embedded.EmbeddedChannel;
import net.minecraft.core.component.DataComponents;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.Connection;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.network.protocol.game.ClientboundSystemChatPacket;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.CommonListenerCookie;
import net.minecraft.server.network.Filterable;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.WrittenBookContent;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.RegisterGameTestsEvent;

import java.util.List;
import java.util.UUID;

@EventBusSubscriber(modid = "lostbooks")
public final class Versioned {
	@SubscribeEvent
	public static void registerTests(RegisterGameTestsEvent event) {
		event.register(LostBooksTests.class);
	}

	static ServerPlayer player(GameTestHelper helper) {
		MinecraftServer server = helper.getLevel().getServer();
		CommonListenerCookie cookie = CommonListenerCookie.createInitial(new GameProfile(UUID.randomUUID(), "test-player"), false);
		ServerPlayer player = new ServerPlayer(server, helper.getLevel(), cookie.gameProfile(), cookie.clientInformation());
		Connection connection = new Connection(PacketFlow.SERVERBOUND);
		new EmbeddedChannel(connection);
		server.getPlayerList().placeNewPlayer(connection, player, cookie);
		return player;
	}

	static Connection connection(ServerPlayer player) {
		return player.connection.getConnection();
	}

	static String text(ClientboundSystemChatPacket packet) {
		return packet.content().getString();
	}

	static ItemStack named(Item item, Component name) {
		ItemStack stack = new ItemStack(item);
		stack.set(DataComponents.CUSTOM_NAME, name);
		return stack;
	}

	static ItemStack book(String title, String author, List<String> pages) {
		ItemStack stack = new ItemStack(Items.WRITTEN_BOOK);
		stack.set(DataComponents.WRITTEN_BOOK_CONTENT, new WrittenBookContent(Filterable.passThrough(title), author, 0,
				pages.stream().map(page -> Filterable.passThrough((Component) Component.literal(page))).toList(), false));
		return stack;
	}

	static List<String> pages(ItemStack book) {
		return book.get(DataComponents.WRITTEN_BOOK_CONTENT).pages().stream().map(page -> page.raw().getString()).toList();
	}

	static List<String> draftPages(ItemStack book) {
		return book.get(DataComponents.WRITABLE_BOOK_CONTENT).pages().stream().map(Filterable::raw).toList();
	}

	static boolean hasAdvancement(ServerPlayer player, String id) {
		return player.getAdvancements().getOrStartProgress(player.server.getAdvancements().get(ResourceLocation.parse(id))).isDone();
	}
}
