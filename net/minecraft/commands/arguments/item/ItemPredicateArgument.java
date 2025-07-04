package net.minecraft.commands.arguments.item;

import com.mojang.brigadier.ImmutableStringReader;
import com.mojang.brigadier.StringReader;
import com.mojang.brigadier.arguments.ArgumentType;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.exceptions.Dynamic2CommandExceptionType;
import com.mojang.brigadier.exceptions.DynamicCommandExceptionType;
import com.mojang.brigadier.suggestion.Suggestions;
import com.mojang.brigadier.suggestion.SuggestionsBuilder;
import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.Decoder;
import java.util.Arrays;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.CompletableFuture;
import java.util.function.Predicate;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import net.minecraft.Util;
import net.minecraft.advancements.critereon.ItemSubPredicate.Type;
import net.minecraft.advancements.critereon.MinMaxBounds.Ints;
import net.minecraft.commands.CommandBuildContext;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderSet;
import net.minecraft.core.Holder.Reference;
import net.minecraft.core.HolderLookup.Provider;
import net.minecraft.core.HolderLookup.RegistryLookup;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.NbtOps;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.RegistryOps;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.util.parsing.packrat.commands.Grammar;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

public class ItemPredicateArgument implements ArgumentType<ItemPredicateArgument.Result> {
	private static final Collection<String> EXAMPLES = Arrays.asList("stick", "minecraft:stick", "#stick", "#stick{foo:'bar'}");
	static final DynamicCommandExceptionType ERROR_UNKNOWN_ITEM = new DynamicCommandExceptionType(
		object -> Component.translatableEscape("argument.item.id.invalid", object)
	);
	static final DynamicCommandExceptionType ERROR_UNKNOWN_TAG = new DynamicCommandExceptionType(
		object -> Component.translatableEscape("arguments.item.tag.unknown", object)
	);
	static final DynamicCommandExceptionType ERROR_UNKNOWN_COMPONENT = new DynamicCommandExceptionType(
		object -> Component.translatableEscape("arguments.item.component.unknown", object)
	);
	static final Dynamic2CommandExceptionType ERROR_MALFORMED_COMPONENT = new Dynamic2CommandExceptionType(
		(object, object2) -> Component.translatableEscape("arguments.item.component.malformed", object, object2)
	);
	static final DynamicCommandExceptionType ERROR_UNKNOWN_PREDICATE = new DynamicCommandExceptionType(
		object -> Component.translatableEscape("arguments.item.predicate.unknown", object)
	);
	static final Dynamic2CommandExceptionType ERROR_MALFORMED_PREDICATE = new Dynamic2CommandExceptionType(
		(object, object2) -> Component.translatableEscape("arguments.item.predicate.malformed", object, object2)
	);
	private static final ResourceLocation COUNT_ID = ResourceLocation.withDefaultNamespace("count");
	static final Map<ResourceLocation, ItemPredicateArgument.ComponentWrapper> PSEUDO_COMPONENTS = (Map<ResourceLocation, ItemPredicateArgument.ComponentWrapper>)Stream.of(
			new ItemPredicateArgument.ComponentWrapper(COUNT_ID, itemStack -> true, Ints.CODEC.map(ints -> itemStack -> ints.matches(itemStack.getCount())))
		)
		.collect(Collectors.toUnmodifiableMap(ItemPredicateArgument.ComponentWrapper::id, componentWrapper -> componentWrapper));
	static final Map<ResourceLocation, ItemPredicateArgument.PredicateWrapper> PSEUDO_PREDICATES = (Map<ResourceLocation, ItemPredicateArgument.PredicateWrapper>)Stream.of(
			new ItemPredicateArgument.PredicateWrapper(COUNT_ID, Ints.CODEC.map(ints -> itemStack -> ints.matches(itemStack.getCount())))
		)
		.collect(Collectors.toUnmodifiableMap(ItemPredicateArgument.PredicateWrapper::id, predicateWrapper -> predicateWrapper));
	private final Grammar<List<Predicate<ItemStack>>> grammarWithContext;

	public ItemPredicateArgument(CommandBuildContext context) {
		ItemPredicateArgument.Context context2 = new ItemPredicateArgument.Context(context);
		this.grammarWithContext = ComponentPredicateParser.createGrammar(context2);
	}

	public static ItemPredicateArgument itemPredicate(CommandBuildContext context) {
		return new ItemPredicateArgument(context);
	}

	public ItemPredicateArgument.Result parse(StringReader reader) throws CommandSyntaxException {
		return Util.allOf(this.grammarWithContext.parseForCommands(reader))::test;
	}

	public static ItemPredicateArgument.Result getItemPredicate(CommandContext<CommandSourceStack> context, String name) {
		return context.getArgument(name, ItemPredicateArgument.Result.class);
	}

	@Override
	public <S> CompletableFuture<Suggestions> listSuggestions(CommandContext<S> commandContext, SuggestionsBuilder suggestionsBuilder) {
		return this.grammarWithContext.parseForSuggestions(suggestionsBuilder);
	}

	@Override
	public Collection<String> getExamples() {
		return EXAMPLES;
	}

	record ComponentWrapper(ResourceLocation id, Predicate<ItemStack> presenceChecker, Decoder<? extends Predicate<ItemStack>> valueChecker) {

		public static <T> ItemPredicateArgument.ComponentWrapper create(ImmutableStringReader reader, ResourceLocation id, DataComponentType<T> componentType) throws CommandSyntaxException {
			Codec<T> codec = componentType.codec();
			if (codec == null) {
				throw ItemPredicateArgument.ERROR_UNKNOWN_COMPONENT.createWithContext(reader, id);
			} else {
				return new ItemPredicateArgument.ComponentWrapper(id, itemStack -> itemStack.has(componentType), codec.map(object -> itemStack -> {
					T object2 = itemStack.get(componentType);
					return Objects.equals(object, object2);
				}));
			}
		}

		public Predicate<ItemStack> decode(ImmutableStringReader reader, RegistryOps<Tag> ops, Tag value) throws CommandSyntaxException {
			DataResult<? extends Predicate<ItemStack>> dataResult = this.valueChecker.parse(ops, value);
			return (Predicate<ItemStack>)dataResult.getOrThrow(
				string -> ItemPredicateArgument.ERROR_MALFORMED_COMPONENT.createWithContext(reader, this.id.toString(), string)
			);
		}
	}

	static class Context
		implements ComponentPredicateParser.Context<Predicate<ItemStack>, ItemPredicateArgument.ComponentWrapper, ItemPredicateArgument.PredicateWrapper> {
		private final RegistryLookup<Item> items;
		private final RegistryLookup<DataComponentType<?>> components;
		private final RegistryLookup<Type<?>> predicates;
		private final RegistryOps<Tag> registryOps;

		Context(Provider registries) {
			this.items = registries.lookupOrThrow(Registries.ITEM);
			this.components = registries.lookupOrThrow(Registries.DATA_COMPONENT_TYPE);
			this.predicates = registries.lookupOrThrow(Registries.ITEM_SUB_PREDICATE_TYPE);
			this.registryOps = registries.createSerializationContext(NbtOps.INSTANCE);
		}

		public Predicate<ItemStack> forElementType(ImmutableStringReader immutableStringReader, ResourceLocation resourceLocation) throws CommandSyntaxException {
			Reference<Item> reference = (Reference<Item>)this.items
				.get(ResourceKey.create(Registries.ITEM, resourceLocation))
				.orElseThrow(() -> ItemPredicateArgument.ERROR_UNKNOWN_ITEM.createWithContext(immutableStringReader, resourceLocation));
			return itemStack -> itemStack.is(reference);
		}

		public Predicate<ItemStack> forTagType(ImmutableStringReader immutableStringReader, ResourceLocation resourceLocation) throws CommandSyntaxException {
			HolderSet<Item> holderSet = (HolderSet<Item>)this.items
				.get(TagKey.create(Registries.ITEM, resourceLocation))
				.orElseThrow(() -> ItemPredicateArgument.ERROR_UNKNOWN_TAG.createWithContext(immutableStringReader, resourceLocation));
			return itemStack -> itemStack.is(holderSet);
		}

		public ItemPredicateArgument.ComponentWrapper lookupComponentType(ImmutableStringReader immutableStringReader, ResourceLocation resourceLocation) throws CommandSyntaxException {
			ItemPredicateArgument.ComponentWrapper componentWrapper = (ItemPredicateArgument.ComponentWrapper)ItemPredicateArgument.PSEUDO_COMPONENTS
				.get(resourceLocation);
			if (componentWrapper != null) {
				return componentWrapper;
			} else {
				DataComponentType<?> dataComponentType = (DataComponentType<?>)this.components
					.get(ResourceKey.create(Registries.DATA_COMPONENT_TYPE, resourceLocation))
					.map(Holder::value)
					.orElseThrow(() -> ItemPredicateArgument.ERROR_UNKNOWN_COMPONENT.createWithContext(immutableStringReader, resourceLocation));
				return ItemPredicateArgument.ComponentWrapper.create(immutableStringReader, resourceLocation, dataComponentType);
			}
		}

		public Predicate<ItemStack> createComponentTest(ImmutableStringReader immutableStringReader, ItemPredicateArgument.ComponentWrapper componentWrapper, Tag tag) throws CommandSyntaxException {
			return componentWrapper.decode(immutableStringReader, this.registryOps, tag);
		}

		public Predicate<ItemStack> createComponentTest(ImmutableStringReader immutableStringReader, ItemPredicateArgument.ComponentWrapper componentWrapper) {
			return componentWrapper.presenceChecker;
		}

		public ItemPredicateArgument.PredicateWrapper lookupPredicateType(ImmutableStringReader immutableStringReader, ResourceLocation resourceLocation) throws CommandSyntaxException {
			ItemPredicateArgument.PredicateWrapper predicateWrapper = (ItemPredicateArgument.PredicateWrapper)ItemPredicateArgument.PSEUDO_PREDICATES
				.get(resourceLocation);
			return predicateWrapper != null
				? predicateWrapper
				: (ItemPredicateArgument.PredicateWrapper)this.predicates
					.get(ResourceKey.create(Registries.ITEM_SUB_PREDICATE_TYPE, resourceLocation))
					.map(ItemPredicateArgument.PredicateWrapper::new)
					.orElseThrow(() -> ItemPredicateArgument.ERROR_UNKNOWN_PREDICATE.createWithContext(immutableStringReader, resourceLocation));
		}

		public Predicate<ItemStack> createPredicateTest(ImmutableStringReader immutableStringReader, ItemPredicateArgument.PredicateWrapper predicateWrapper, Tag tag) throws CommandSyntaxException {
			return predicateWrapper.decode(immutableStringReader, this.registryOps, tag);
		}

		@Override
		public Stream<ResourceLocation> listElementTypes() {
			return this.items.listElementIds().map(ResourceKey::location);
		}

		@Override
		public Stream<ResourceLocation> listTagTypes() {
			return this.items.listTagIds().map(TagKey::location);
		}

		@Override
		public Stream<ResourceLocation> listComponentTypes() {
			return Stream.concat(
				ItemPredicateArgument.PSEUDO_COMPONENTS.keySet().stream(),
				this.components.listElements().filter(reference -> !((DataComponentType)reference.value()).isTransient()).map(reference -> reference.key().location())
			);
		}

		@Override
		public Stream<ResourceLocation> listPredicateTypes() {
			return Stream.concat(ItemPredicateArgument.PSEUDO_PREDICATES.keySet().stream(), this.predicates.listElementIds().map(ResourceKey::location));
		}

		public Predicate<ItemStack> negate(Predicate<ItemStack> predicate) {
			return predicate.negate();
		}

		public Predicate<ItemStack> anyOf(List<Predicate<ItemStack>> list) {
			return Util.anyOf(list);
		}
	}

	record PredicateWrapper(ResourceLocation id, Decoder<? extends Predicate<ItemStack>> type) {
		public PredicateWrapper(Reference<Type<?>> predicate) {
			this(predicate.key().location(), predicate.value().codec().map(itemSubPredicate -> itemSubPredicate::matches));
		}

		public Predicate<ItemStack> decode(ImmutableStringReader reader, RegistryOps<Tag> ops, Tag value) throws CommandSyntaxException {
			DataResult<? extends Predicate<ItemStack>> dataResult = this.type.parse(ops, value);
			return (Predicate<ItemStack>)dataResult.getOrThrow(
				string -> ItemPredicateArgument.ERROR_MALFORMED_PREDICATE.createWithContext(reader, this.id.toString(), string)
			);
		}
	}

	public interface Result extends Predicate<ItemStack> {
	}
}
