package net.minecraft.util.profiling.jfr.parse;

import com.google.common.collect.Lists;
import com.google.common.collect.Maps;
import com.mojang.datafixers.util.Pair;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Path;
import java.time.Duration;
import java.time.Instant;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.NoSuchElementException;
import java.util.Spliterators;
import java.util.stream.Stream;
import java.util.stream.StreamSupport;
import jdk.jfr.consumer.RecordedEvent;
import jdk.jfr.consumer.RecordingFile;
import net.minecraft.util.profiling.jfr.stats.ChunkGenStat;
import net.minecraft.util.profiling.jfr.stats.ChunkIdentification;
import net.minecraft.util.profiling.jfr.stats.CpuLoadStat;
import net.minecraft.util.profiling.jfr.stats.FileIOStat;
import net.minecraft.util.profiling.jfr.stats.GcHeapStat;
import net.minecraft.util.profiling.jfr.stats.IoSummary;
import net.minecraft.util.profiling.jfr.stats.PacketIdentification;
import net.minecraft.util.profiling.jfr.stats.StructureGenStat;
import net.minecraft.util.profiling.jfr.stats.ThreadAllocationStat;
import net.minecraft.util.profiling.jfr.stats.TickTimeStat;
import net.minecraft.util.profiling.jfr.stats.IoSummary.CountAndSize;
import org.jetbrains.annotations.Nullable;

public class JfrStatsParser {
	private Instant recordingStarted = Instant.EPOCH;
	private Instant recordingEnded = Instant.EPOCH;
	private final List<ChunkGenStat> chunkGenStats = Lists.<ChunkGenStat>newArrayList();
	private final List<StructureGenStat> structureGenStats = Lists.<StructureGenStat>newArrayList();
	private final List<CpuLoadStat> cpuLoadStat = Lists.<CpuLoadStat>newArrayList();
	private final Map<PacketIdentification, JfrStatsParser.MutableCountAndSize> receivedPackets = Maps.<PacketIdentification, JfrStatsParser.MutableCountAndSize>newHashMap();
	private final Map<PacketIdentification, JfrStatsParser.MutableCountAndSize> sentPackets = Maps.<PacketIdentification, JfrStatsParser.MutableCountAndSize>newHashMap();
	private final Map<ChunkIdentification, JfrStatsParser.MutableCountAndSize> readChunks = Maps.<ChunkIdentification, JfrStatsParser.MutableCountAndSize>newHashMap();
	private final Map<ChunkIdentification, JfrStatsParser.MutableCountAndSize> writtenChunks = Maps.<ChunkIdentification, JfrStatsParser.MutableCountAndSize>newHashMap();
	private final List<FileIOStat> fileWrites = Lists.<FileIOStat>newArrayList();
	private final List<FileIOStat> fileReads = Lists.<FileIOStat>newArrayList();
	private int garbageCollections;
	private Duration gcTotalDuration = Duration.ZERO;
	private final List<GcHeapStat> gcHeapStats = Lists.<GcHeapStat>newArrayList();
	private final List<ThreadAllocationStat> threadAllocationStats = Lists.<ThreadAllocationStat>newArrayList();
	private final List<TickTimeStat> tickTimes = Lists.<TickTimeStat>newArrayList();
	@Nullable
	private Duration worldCreationDuration = null;

	private JfrStatsParser(Stream<RecordedEvent> events) {
		this.capture(events);
	}

	public static JfrStatsResult parse(Path file) {
		try {
			final RecordingFile recordingFile = new RecordingFile(file);

			JfrStatsResult var4;
			try {
				Iterator<RecordedEvent> iterator = new Iterator<RecordedEvent>() {
					public boolean hasNext() {
						return recordingFile.hasMoreEvents();
					}

					public RecordedEvent next() {
						if (!this.hasNext()) {
							throw new NoSuchElementException();
						} else {
							try {
								return recordingFile.readEvent();
							} catch (IOException var2) {
								throw new UncheckedIOException(var2);
							}
						}
					}
				};
				Stream<RecordedEvent> stream = StreamSupport.stream(Spliterators.spliteratorUnknownSize(iterator, 1297), false);
				var4 = new JfrStatsParser(stream).results();
			} catch (Throwable var6) {
				try {
					recordingFile.close();
				} catch (Throwable var5) {
					var6.addSuppressed(var5);
				}

				throw var6;
			}

			recordingFile.close();
			return var4;
		} catch (IOException var7) {
			throw new UncheckedIOException(var7);
		}
	}

	private JfrStatsResult results() {
		Duration duration = Duration.between(this.recordingStarted, this.recordingEnded);
		return new JfrStatsResult(
			this.recordingStarted,
			this.recordingEnded,
			duration,
			this.worldCreationDuration,
			this.tickTimes,
			this.cpuLoadStat,
			GcHeapStat.summary(duration, this.gcHeapStats, this.gcTotalDuration, this.garbageCollections),
			ThreadAllocationStat.summary(this.threadAllocationStats),
			collectIoStats(duration, this.receivedPackets),
			collectIoStats(duration, this.sentPackets),
			collectIoStats(duration, this.writtenChunks),
			collectIoStats(duration, this.readChunks),
			FileIOStat.summary(duration, this.fileWrites),
			FileIOStat.summary(duration, this.fileReads),
			this.chunkGenStats,
			this.structureGenStats
		);
	}

	private void capture(Stream<RecordedEvent> events) {
		events.forEach(recordedEvent -> {
			if (recordedEvent.getEndTime().isAfter(this.recordingEnded) || this.recordingEnded.equals(Instant.EPOCH)) {
				this.recordingEnded = recordedEvent.getEndTime();
			}

			if (recordedEvent.getStartTime().isBefore(this.recordingStarted) || this.recordingStarted.equals(Instant.EPOCH)) {
				this.recordingStarted = recordedEvent.getStartTime();
			}

			String var2 = recordedEvent.getEventType().getName();
			switch (var2) {
				case "minecraft.ChunkGeneration":
					this.chunkGenStats.add(ChunkGenStat.from(recordedEvent));
					break;
				case "minecraft.StructureGeneration":
					this.structureGenStats.add(StructureGenStat.from(recordedEvent));
					break;
				case "minecraft.LoadWorld":
					this.worldCreationDuration = recordedEvent.getDuration();
					break;
				case "minecraft.ServerTickTime":
					this.tickTimes.add(TickTimeStat.from(recordedEvent));
					break;
				case "minecraft.PacketReceived":
					this.incrementPacket(recordedEvent, recordedEvent.getInt("bytes"), this.receivedPackets);
					break;
				case "minecraft.PacketSent":
					this.incrementPacket(recordedEvent, recordedEvent.getInt("bytes"), this.sentPackets);
					break;
				case "minecraft.ChunkRegionRead":
					this.incrementChunk(recordedEvent, recordedEvent.getInt("bytes"), this.readChunks);
					break;
				case "minecraft.ChunkRegionWrite":
					this.incrementChunk(recordedEvent, recordedEvent.getInt("bytes"), this.writtenChunks);
					break;
				case "jdk.ThreadAllocationStatistics":
					this.threadAllocationStats.add(ThreadAllocationStat.from(recordedEvent));
					break;
				case "jdk.GCHeapSummary":
					this.gcHeapStats.add(GcHeapStat.from(recordedEvent));
					break;
				case "jdk.CPULoad":
					this.cpuLoadStat.add(CpuLoadStat.from(recordedEvent));
					break;
				case "jdk.FileWrite":
					this.appendFileIO(recordedEvent, this.fileWrites, "bytesWritten");
					break;
				case "jdk.FileRead":
					this.appendFileIO(recordedEvent, this.fileReads, "bytesRead");
					break;
				case "jdk.GarbageCollection":
					this.garbageCollections++;
					this.gcTotalDuration = this.gcTotalDuration.plus(recordedEvent.getDuration());
			}
		});
	}

	private void incrementPacket(RecordedEvent event, int increment, Map<PacketIdentification, JfrStatsParser.MutableCountAndSize> packets) {
		((JfrStatsParser.MutableCountAndSize)packets.computeIfAbsent(
				PacketIdentification.from(event), packetIdentification -> new JfrStatsParser.MutableCountAndSize()
			))
			.increment(increment);
	}

	private void incrementChunk(RecordedEvent event, int increment, Map<ChunkIdentification, JfrStatsParser.MutableCountAndSize> chunks) {
		((JfrStatsParser.MutableCountAndSize)chunks.computeIfAbsent(ChunkIdentification.from(event), chunkIdentification -> new JfrStatsParser.MutableCountAndSize()))
			.increment(increment);
	}

	private void appendFileIO(RecordedEvent event, List<FileIOStat> stats, String id) {
		stats.add(new FileIOStat(event.getDuration(), event.getString("path"), event.getLong(id)));
	}

	private static <T> IoSummary<T> collectIoStats(Duration recordingDuration, Map<T, JfrStatsParser.MutableCountAndSize> entries) {
		List<Pair<T, CountAndSize>> list = entries.entrySet()
			.stream()
			.map(entry -> Pair.of(entry.getKey(), ((JfrStatsParser.MutableCountAndSize)entry.getValue()).toCountAndSize()))
			.toList();
		return new IoSummary<>(recordingDuration, list);
	}

	public static final class MutableCountAndSize {
		private long count;
		private long totalSize;

		public void increment(int increment) {
			this.totalSize += increment;
			this.count++;
		}

		public CountAndSize toCountAndSize() {
			return new CountAndSize(this.count, this.totalSize);
		}
	}
}
