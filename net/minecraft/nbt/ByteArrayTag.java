package net.minecraft.nbt;

import java.io.DataInput;
import java.io.DataOutput;
import java.io.IOException;
import java.util.Arrays;
import java.util.List;
import net.minecraft.nbt.StreamTagVisitor.ValueResult;
import net.minecraft.nbt.TagType.VariableSize;
import org.apache.commons.lang3.ArrayUtils;

public class ByteArrayTag extends CollectionTag<ByteTag> {
	private static final int SELF_SIZE_IN_BYTES = 24;
	public static final TagType<ByteArrayTag> TYPE = new VariableSize<ByteArrayTag>() {
		public ByteArrayTag load(DataInput dataInput, NbtAccounter nbtAccounter) throws IOException {
			return new ByteArrayTag(readAccounted(dataInput, nbtAccounter));
		}

		@Override
		public ValueResult parse(DataInput input, StreamTagVisitor visitor, NbtAccounter accounter) throws IOException {
			return visitor.visit(readAccounted(input, accounter));
		}

		private static byte[] readAccounted(DataInput input, NbtAccounter accounter) throws IOException {
			accounter.accountBytes(24L);
			int i = input.readInt();
			accounter.accountBytes(1L, i);
			byte[] bs = new byte[i];
			input.readFully(bs);
			return bs;
		}

		@Override
		public void skip(DataInput input, NbtAccounter accounter) throws IOException {
			input.skipBytes(input.readInt() * 1);
		}

		@Override
		public String getName() {
			return "BYTE[]";
		}

		@Override
		public String getPrettyName() {
			return "TAG_Byte_Array";
		}
	};
	private byte[] data;

	public ByteArrayTag(byte[] data) {
		this.data = data;
	}

	public ByteArrayTag(List<Byte> dataList) {
		this(toArray(dataList));
	}

	private static byte[] toArray(List<Byte> dataList) {
		byte[] bs = new byte[dataList.size()];

		for (int i = 0; i < dataList.size(); i++) {
			Byte byte_ = (Byte)dataList.get(i);
			bs[i] = byte_ == null ? 0 : byte_;
		}

		return bs;
	}

	@Override
	public void write(DataOutput output) throws IOException {
		output.writeInt(this.data.length);
		output.write(this.data);
	}

	@Override
	public int sizeInBytes() {
		return 24 + 1 * this.data.length;
	}

	@Override
	public byte getId() {
		return 7;
	}

	@Override
	public TagType<ByteArrayTag> getType() {
		return TYPE;
	}

	@Override
	public String toString() {
		return this.getAsString();
	}

	@Override
	public Tag copy() {
		byte[] bs = new byte[this.data.length];
		System.arraycopy(this.data, 0, bs, 0, this.data.length);
		return new ByteArrayTag(bs);
	}

	public boolean equals(Object object) {
		return this == object ? true : object instanceof ByteArrayTag && Arrays.equals(this.data, ((ByteArrayTag)object).data);
	}

	public int hashCode() {
		return Arrays.hashCode(this.data);
	}

	@Override
	public void accept(TagVisitor visitor) {
		visitor.visitByteArray(this);
	}

	public byte[] getAsByteArray() {
		return this.data;
	}

	public int size() {
		return this.data.length;
	}

	public ByteTag get(int index) {
		return ByteTag.valueOf(this.data[index]);
	}

	public ByteTag set(int i, ByteTag byteTag) {
		byte b = this.data[i];
		this.data[i] = byteTag.getAsByte();
		return ByteTag.valueOf(b);
	}

	public void add(int i, ByteTag byteTag) {
		this.data = ArrayUtils.add(this.data, i, byteTag.getAsByte());
	}

	@Override
	public boolean setTag(int index, Tag tag) {
		if (tag instanceof NumericTag) {
			this.data[index] = ((NumericTag)tag).getAsByte();
			return true;
		} else {
			return false;
		}
	}

	@Override
	public boolean addTag(int index, Tag tag) {
		if (tag instanceof NumericTag) {
			this.data = ArrayUtils.add(this.data, index, ((NumericTag)tag).getAsByte());
			return true;
		} else {
			return false;
		}
	}

	public ByteTag remove(int i) {
		byte b = this.data[i];
		this.data = ArrayUtils.remove(this.data, i);
		return ByteTag.valueOf(b);
	}

	@Override
	public byte getElementType() {
		return 1;
	}

	public void clear() {
		this.data = new byte[0];
	}

	@Override
	public ValueResult accept(StreamTagVisitor visitor) {
		return visitor.visit(this.data);
	}
}
