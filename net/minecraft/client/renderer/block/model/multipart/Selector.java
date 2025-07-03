package net.minecraft.client.renderer.block.model.multipart;

import com.google.common.annotations.VisibleForTesting;
import com.google.common.collect.Streams;
import com.google.gson.JsonDeserializationContext;
import com.google.gson.JsonDeserializer;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;
import java.lang.reflect.Type;
import java.util.List;
import java.util.Set;
import java.util.Map.Entry;
import java.util.function.Predicate;
import java.util.stream.Collectors;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.renderer.block.model.MultiVariant;
import net.minecraft.util.GsonHelper;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;

@Environment(EnvType.CLIENT)
public class Selector {
	private final Condition condition;
	private final MultiVariant variant;

	public Selector(Condition condition, MultiVariant variant) {
		if (condition == null) {
			throw new IllegalArgumentException("Missing condition for selector");
		} else if (variant == null) {
			throw new IllegalArgumentException("Missing variant for selector");
		} else {
			this.condition = condition;
			this.variant = variant;
		}
	}

	public MultiVariant getVariant() {
		return this.variant;
	}

	public Predicate<BlockState> getPredicate(StateDefinition<Block, BlockState> definition) {
		return this.condition.getPredicate(definition);
	}

	public boolean equals(Object object) {
		return this == object;
	}

	public int hashCode() {
		return System.identityHashCode(this);
	}

	@Environment(EnvType.CLIENT)
	public static class Deserializer implements JsonDeserializer<Selector> {
		public Selector deserialize(JsonElement json, Type type, JsonDeserializationContext context) throws JsonParseException {
			JsonObject jsonObject = json.getAsJsonObject();
			return new Selector(this.getSelector(jsonObject), context.deserialize(jsonObject.get("apply"), MultiVariant.class));
		}

		private Condition getSelector(JsonObject json) {
			return json.has("when") ? getCondition(GsonHelper.getAsJsonObject(json, "when")) : Condition.TRUE;
		}

		@VisibleForTesting
		static Condition getCondition(JsonObject json) {
			Set<Entry<String, JsonElement>> set = json.entrySet();
			if (set.isEmpty()) {
				throw new JsonParseException("No elements found in selector");
			} else if (set.size() == 1) {
				if (json.has("OR")) {
					List<Condition> list = (List<Condition>)Streams.stream(GsonHelper.getAsJsonArray(json, "OR"))
						.map(jsonElement -> getCondition(jsonElement.getAsJsonObject()))
						.collect(Collectors.toList());
					return new OrCondition(list);
				} else if (json.has("AND")) {
					List<Condition> list = (List<Condition>)Streams.stream(GsonHelper.getAsJsonArray(json, "AND"))
						.map(jsonElement -> getCondition(jsonElement.getAsJsonObject()))
						.collect(Collectors.toList());
					return new AndCondition(list);
				} else {
					return getKeyValueCondition((Entry<String, JsonElement>)set.iterator().next());
				}
			} else {
				return new AndCondition((Iterable<? extends Condition>)set.stream().map(Selector.Deserializer::getKeyValueCondition).collect(Collectors.toList()));
			}
		}

		private static Condition getKeyValueCondition(Entry<String, JsonElement> entry) {
			return new KeyValueCondition((String)entry.getKey(), ((JsonElement)entry.getValue()).getAsString());
		}
	}
}
