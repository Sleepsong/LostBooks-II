package toast.lostbooks.platform;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkDirection;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.network.simple.SimpleChannel;
import toast.lostbooks.LostBooks;
import toast.lostbooks.library.Libraries;

import java.util.Optional;

/** Sends the word library to the clients, as they are the only ones to know the text of language files. */
final class Network {
	private static final String VERSION = "1";
	private static final SimpleChannel CHANNEL = NetworkRegistry.newSimpleChannel(LostBooks.id("main"), () -> VERSION,
			NetworkRegistry.acceptMissingOr(VERSION), NetworkRegistry.acceptMissingOr(VERSION));

	private record Words(byte[] packed) {}

	private Network() {}

	static void register() {
		CHANNEL.registerMessage(0, Words.class, (message, buffer) -> buffer.writeByteArray(message.packed), (FriendlyByteBuf buffer) -> new Words(buffer.readByteArray()), (message, context) -> {
			context.get().enqueueWork(() -> Libraries.receiveWords(message.packed));
			context.get().setPacketHandled(true);
		}, Optional.of(NetworkDirection.PLAY_TO_CLIENT));
	}

	static void sendWords(ServerPlayer player) {
		byte[] packed = Libraries.packedWords();
		if (packed.length <= Libraries.MAX_PACKED_SIZE) {
			CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), new Words(packed));
		}
	}
}
