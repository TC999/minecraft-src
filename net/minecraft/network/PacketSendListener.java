package net.minecraft.network;

import java.util.function.Supplier;
import net.minecraft.network.protocol.Packet;
import org.jetbrains.annotations.Nullable;

public interface PacketSendListener {
	static PacketSendListener thenRun(Runnable onSuccessOrFailure) {
		return new PacketSendListener() {
			@Override
			public void onSuccess() {
				onSuccessOrFailure.run();
			}

			@Nullable
			@Override
			public Packet<?> onFailure() {
				onSuccessOrFailure.run();
				return null;
			}
		};
	}

	static PacketSendListener exceptionallySend(Supplier<Packet<?>> exceptionalPacketSupplier) {
		return new PacketSendListener() {
			@Nullable
			@Override
			public Packet<?> onFailure() {
				return (Packet<?>)exceptionalPacketSupplier.get();
			}
		};
	}

	default void onSuccess() {
	}

	@Nullable
	default Packet<?> onFailure() {
		return null;
	}
}
