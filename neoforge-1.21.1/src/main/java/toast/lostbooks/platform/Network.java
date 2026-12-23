package toast.lostbooks.platform;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import toast.lostbooks.LostBooks;
import toast.lostbooks.library.Libraries;

/** Sends the word library to the clients, as they are the only ones to know the text of language files. */
final class Network {
	private static final String VERSION = "1";

	private record Words(byte[] packed) implements CustomPacketPayload {
		static final Type<Words> TYPE = new Type<>(LostBooks.id("words"));
		static final StreamCodec<RegistryFriendlyByteBuf, Words> CODEC = StreamCodec.composite(ByteBufCodecs.BYTE_ARRAY, Words::packed, Words::new);

		@Override
		public Type<Words> type() {
			return TYPE;
		}
	}

	private Network() {}

	static void register(RegisterPayloadHandlersEvent event) {
		event.registrar(VERSION).optional().playToClient(Words.TYPE, Words.CODEC, (message, context) -> Libraries.receiveWords(message.packed));
	}

	static void sendWords(ServerPlayer player) {
		byte[] packed = Libraries.packedWords();
		if (packed.length <= Libraries.MAX_PACKED_SIZE && player.connection.hasChannel(Words.TYPE)) {
			PacketDistributor.sendToPlayer(player, new Words(packed));
		}
	}
}
