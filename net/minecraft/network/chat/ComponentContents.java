package net.minecraft.network.chat;

import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.serialization.MapCodec;
import java.util.Optional;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.network.chat.FormattedText.ContentConsumer;
import net.minecraft.network.chat.FormattedText.StyledContentConsumer;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.entity.Entity;
import org.jetbrains.annotations.Nullable;

public interface ComponentContents {
	default <T> Optional<T> visit(StyledContentConsumer<T> styledContentConsumer, Style style) {
		return Optional.empty();
	}

	default <T> Optional<T> visit(ContentConsumer<T> contentConsumer) {
		return Optional.empty();
	}

	default MutableComponent resolve(@Nullable CommandSourceStack nbtPathPattern, @Nullable Entity entity, int recursionDepth) throws CommandSyntaxException {
		return MutableComponent.create(this);
	}

	ComponentContents.Type<?> type();

	public record Type<T extends ComponentContents>(MapCodec<T> codec, String id) implements StringRepresentable {
		@Override
		public String getSerializedName() {
			return this.id;
		}
	}
}
