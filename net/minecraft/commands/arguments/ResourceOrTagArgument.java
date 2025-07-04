package net.minecraft.commands.arguments;

import com.google.gson.JsonObject;
import com.mojang.brigadier.StringReader;
import com.mojang.brigadier.arguments.ArgumentType;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.exceptions.Dynamic2CommandExceptionType;
import com.mojang.brigadier.exceptions.Dynamic3CommandExceptionType;
import com.mojang.brigadier.suggestion.Suggestions;
import com.mojang.brigadier.suggestion.SuggestionsBuilder;
import com.mojang.datafixers.util.Either;
import java.util.Arrays;
import java.util.Collection;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;
import java.util.function.Predicate;
import net.minecraft.commands.CommandBuildContext;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.commands.synchronization.ArgumentTypeInfo;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.Registry;
import net.minecraft.core.Holder.Reference;
import net.minecraft.core.HolderSet.Named;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;

public class ResourceOrTagArgument<T> implements ArgumentType<ResourceOrTagArgument.Result<T>> {
	private static final Collection<String> EXAMPLES = Arrays.asList("foo", "foo:bar", "012", "#skeletons", "#minecraft:skeletons");
	private static final Dynamic2CommandExceptionType ERROR_UNKNOWN_TAG = new Dynamic2CommandExceptionType(
		(object, object2) -> Component.translatableEscape("argument.resource_tag.not_found", object, object2)
	);
	private static final Dynamic3CommandExceptionType ERROR_INVALID_TAG_TYPE = new Dynamic3CommandExceptionType(
		(object, object2, object3) -> Component.translatableEscape("argument.resource_tag.invalid_type", object, object2, object3)
	);
	private final HolderLookup<T> registryLookup;
	final ResourceKey<? extends Registry<T>> registryKey;

	public ResourceOrTagArgument(CommandBuildContext context, ResourceKey<? extends Registry<T>> registryKey) {
		this.registryKey = registryKey;
		this.registryLookup = context.lookupOrThrow(registryKey);
	}

	public static <T> ResourceOrTagArgument<T> resourceOrTag(CommandBuildContext context, ResourceKey<? extends Registry<T>> registryKey) {
		return new ResourceOrTagArgument<>(context, registryKey);
	}

	public static <T> ResourceOrTagArgument.Result<T> getResourceOrTag(
		CommandContext<CommandSourceStack> context, String argument, ResourceKey<Registry<T>> registryKey
	) throws CommandSyntaxException {
		ResourceOrTagArgument.Result<?> result = context.getArgument(argument, ResourceOrTagArgument.Result.class);
		Optional<ResourceOrTagArgument.Result<T>> optional = result.cast(registryKey);
		return (ResourceOrTagArgument.Result<T>)optional.orElseThrow(() -> result.unwrap().map(reference -> {
			ResourceKey<?> resourceKey2 = reference.key();
			return ResourceArgument.ERROR_INVALID_RESOURCE_TYPE.create(resourceKey2.location(), resourceKey2.registry(), registryKey.location());
		}, named -> {
			TagKey<?> tagKey = named.key();
			return ERROR_INVALID_TAG_TYPE.create(tagKey.location(), tagKey.registry(), registryKey.location());
		}));
	}

	public ResourceOrTagArgument.Result<T> parse(StringReader reader) throws CommandSyntaxException {
		if (reader.canRead() && reader.peek() == '#') {
			int i = reader.getCursor();

			try {
				reader.skip();
				ResourceLocation resourceLocation = ResourceLocation.read(reader);
				TagKey<T> tagKey = TagKey.create(this.registryKey, resourceLocation);
				Named<T> named = (Named<T>)this.registryLookup
					.get(tagKey)
					.orElseThrow(() -> ERROR_UNKNOWN_TAG.createWithContext(reader, resourceLocation, this.registryKey.location()));
				return new ResourceOrTagArgument.TagResult<>(named);
			} catch (CommandSyntaxException var6) {
				reader.setCursor(i);
				throw var6;
			}
		} else {
			ResourceLocation resourceLocation2 = ResourceLocation.read(reader);
			ResourceKey<T> resourceKey = ResourceKey.create(this.registryKey, resourceLocation2);
			Reference<T> reference = (Reference<T>)this.registryLookup
				.get(resourceKey)
				.orElseThrow(() -> ResourceArgument.ERROR_UNKNOWN_RESOURCE.createWithContext(reader, resourceLocation2, this.registryKey.location()));
			return new ResourceOrTagArgument.ResourceResult<>(reference);
		}
	}

	@Override
	public <S> CompletableFuture<Suggestions> listSuggestions(CommandContext<S> commandContext, SuggestionsBuilder suggestionsBuilder) {
		SharedSuggestionProvider.suggestResource(this.registryLookup.listTagIds().map(TagKey::location), suggestionsBuilder, "#");
		return SharedSuggestionProvider.suggestResource(this.registryLookup.listElementIds().map(ResourceKey::location), suggestionsBuilder);
	}

	@Override
	public Collection<String> getExamples() {
		return EXAMPLES;
	}

	public static class Info<T> implements ArgumentTypeInfo<ResourceOrTagArgument<T>, ResourceOrTagArgument.Info<T>.Template> {
		public void serializeToNetwork(ResourceOrTagArgument.Info<T>.Template template, FriendlyByteBuf friendlyByteBuf) {
			friendlyByteBuf.writeResourceKey(template.registryKey);
		}

		public ResourceOrTagArgument.Info<T>.Template deserializeFromNetwork(FriendlyByteBuf friendlyByteBuf) {
			return new net.minecraft.commands.arguments.ResourceOrTagArgument.Info.Template(this, friendlyByteBuf.readRegistryKey());
		}

		public void serializeToJson(ResourceOrTagArgument.Info<T>.Template template, JsonObject jsonObject) {
			jsonObject.addProperty("registry", template.registryKey.location().toString());
		}

		public ResourceOrTagArgument.Info<T>.Template unpack(ResourceOrTagArgument<T> resourceOrTagArgument) {
			return new net.minecraft.commands.arguments.ResourceOrTagArgument.Info.Template(this, resourceOrTagArgument.registryKey);
		}
	}

	record ResourceResult<T>(Reference<T> value) implements ResourceOrTagArgument.Result<T> {
		@Override
		public Either<Reference<T>, Named<T>> unwrap() {
			return Either.left(this.value);
		}

		@Override
		public <E> Optional<ResourceOrTagArgument.Result<E>> cast(ResourceKey<? extends Registry<E>> registryKey) {
			return this.value.key().isFor(registryKey) ? Optional.of(this) : Optional.empty();
		}

		public boolean test(Holder<T> holder) {
			return holder.equals(this.value);
		}

		@Override
		public String asPrintable() {
			return this.value.key().location().toString();
		}
	}

	public interface Result<T> extends Predicate<Holder<T>> {
		Either<Reference<T>, Named<T>> unwrap();

		<E> Optional<ResourceOrTagArgument.Result<E>> cast(ResourceKey<? extends Registry<E>> registryKey);

		String asPrintable();
	}

	record TagResult<T>(Named<T> tag) implements ResourceOrTagArgument.Result<T> {
		@Override
		public Either<Reference<T>, Named<T>> unwrap() {
			return Either.right(this.tag);
		}

		@Override
		public <E> Optional<ResourceOrTagArgument.Result<E>> cast(ResourceKey<? extends Registry<E>> registryKey) {
			return this.tag.key().isFor(registryKey) ? Optional.of(this) : Optional.empty();
		}

		public boolean test(Holder<T> holder) {
			return this.tag.contains(holder);
		}

		@Override
		public String asPrintable() {
			return "#" + this.tag.key().location();
		}
	}
}
