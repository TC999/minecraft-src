package net.minecraft.nbt;

import java.io.DataInput;
import java.io.DataOutput;
import java.io.IOException;
import net.minecraft.nbt.StreamTagVisitor.ValueResult;
import net.minecraft.nbt.TagType.StaticSize;

public class ShortTag extends NumericTag {
	private static final int SELF_SIZE_IN_BYTES = 10;
	public static final TagType<ShortTag> TYPE = new StaticSize<ShortTag>() {
		public ShortTag load(DataInput dataInput, NbtAccounter nbtAccounter) throws IOException {
			return ShortTag.valueOf(readAccounted(dataInput, nbtAccounter));
		}

		@Override
		public ValueResult parse(DataInput input, StreamTagVisitor visitor, NbtAccounter accounter) throws IOException {
			return visitor.visit(readAccounted(input, accounter));
		}

		private static short readAccounted(DataInput input, NbtAccounter accounter) throws IOException {
			accounter.accountBytes(10L);
			return input.readShort();
		}

		@Override
		public int size() {
			return 2;
		}

		@Override
		public String getName() {
			return "SHORT";
		}

		@Override
		public String getPrettyName() {
			return "TAG_Short";
		}

		@Override
		public boolean isValue() {
			return true;
		}
	};
	private final short data;

	ShortTag(short data) {
		this.data = data;
	}

	public static ShortTag valueOf(short data) {
		return data >= -128 && data <= 1024 ? ShortTag.Cache.cache[data - -128] : new ShortTag(data);
	}

	@Override
	public void write(DataOutput output) throws IOException {
		output.writeShort(this.data);
	}

	@Override
	public int sizeInBytes() {
		return 10;
	}

	@Override
	public byte getId() {
		return 2;
	}

	@Override
	public TagType<ShortTag> getType() {
		return TYPE;
	}

	public ShortTag copy() {
		return this;
	}

	public boolean equals(Object object) {
		return this == object ? true : object instanceof ShortTag && this.data == ((ShortTag)object).data;
	}

	public int hashCode() {
		return this.data;
	}

	@Override
	public void accept(TagVisitor visitor) {
		visitor.visitShort(this);
	}

	@Override
	public long getAsLong() {
		return this.data;
	}

	@Override
	public int getAsInt() {
		return this.data;
	}

	@Override
	public short getAsShort() {
		return this.data;
	}

	@Override
	public byte getAsByte() {
		return (byte)(this.data & 255);
	}

	@Override
	public double getAsDouble() {
		return this.data;
	}

	@Override
	public float getAsFloat() {
		return this.data;
	}

	@Override
	public Number getAsNumber() {
		return this.data;
	}

	@Override
	public ValueResult accept(StreamTagVisitor visitor) {
		return visitor.visit(this.data);
	}

	static class Cache {
		private static final int HIGH = 1024;
		private static final int LOW = -128;
		static final ShortTag[] cache = new ShortTag[1153];

		private Cache() {
		}

		static {
			for (int i = 0; i < cache.length; i++) {
				cache[i] = new ShortTag((short)(-128 + i));
			}
		}
	}
}
