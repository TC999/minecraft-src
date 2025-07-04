package net.minecraft.network.protocol.game;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.MessageSignature.Packed;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.PacketType;

public record ClientboundDeleteChatPacket(Packed messageSignature) implements Packet<ClientGamePacketListener> {
	public static final StreamCodec<FriendlyByteBuf, ClientboundDeleteChatPacket> STREAM_CODEC = Packet.codec(
		ClientboundDeleteChatPacket::write, ClientboundDeleteChatPacket::new
	);

	private ClientboundDeleteChatPacket(FriendlyByteBuf buffer) {
		this(Packed.read(buffer));
	}

	private void write(FriendlyByteBuf buffer) {
		Packed.write(buffer, this.messageSignature);
	}

	@Override
	public PacketType<ClientboundDeleteChatPacket> type() {
		return GamePacketTypes.CLIENTBOUND_DELETE_CHAT;
	}

	public void handle(ClientGamePacketListener clientGamePacketListener) {
		clientGamePacketListener.handleDeleteChat(this);
	}
}
