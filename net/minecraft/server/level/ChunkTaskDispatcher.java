package net.minecraft.server.level;

import com.mojang.logging.LogUtils;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.Executor;
import java.util.function.IntConsumer;
import java.util.function.IntSupplier;
import net.minecraft.server.level.ChunkHolder.LevelChangeListener;
import net.minecraft.server.level.ChunkTaskPriorityQueue.TasksForChunk;
import net.minecraft.util.Unit;
import net.minecraft.util.thread.PriorityConsecutiveExecutor;
import net.minecraft.util.thread.StrictQueue;
import net.minecraft.util.thread.TaskScheduler;
import net.minecraft.world.level.ChunkPos;
import org.jetbrains.annotations.Nullable;
import org.slf4j.Logger;

public class ChunkTaskDispatcher implements LevelChangeListener, AutoCloseable {
	public static final int DISPATCHER_PRIORITY_COUNT = 4;
	private static final Logger LOGGER = LogUtils.getLogger();
	private final ChunkTaskPriorityQueue queue;
	private final TaskScheduler<Runnable> executor;
	private final PriorityConsecutiveExecutor dispatcher;
	protected boolean sleeping;

	public ChunkTaskDispatcher(TaskScheduler<Runnable> executor, Executor dispatcher) {
		this.queue = new ChunkTaskPriorityQueue(executor.name() + "_queue");
		this.executor = executor;
		this.dispatcher = new PriorityConsecutiveExecutor(4, dispatcher, "dispatcher");
		this.sleeping = true;
	}

	public boolean hasWork() {
		return this.dispatcher.hasWork() || this.queue.hasWork();
	}

	@Override
	public void onLevelChange(ChunkPos chunkPos, IntSupplier intSupplier, int i, IntConsumer intConsumer) {
		this.dispatcher.schedule(new StrictQueue.RunnableWithPriority(0, () -> {
			int j = intSupplier.getAsInt();
			this.queue.resortChunkTasks(j, chunkPos, i);
			intConsumer.accept(i);
		}));
	}

	public void release(long chunkPos, Runnable afterRelease, boolean fullClear) {
		this.dispatcher.schedule(new StrictQueue.RunnableWithPriority(1, () -> {
			this.queue.release(chunkPos, fullClear);
			this.onRelease(chunkPos);
			if (this.sleeping) {
				this.sleeping = false;
				this.pollTask();
			}

			afterRelease.run();
		}));
	}

	public void submit(Runnable task, long chunkPos, IntSupplier queueLevelSupplier) {
		this.dispatcher.schedule(new StrictQueue.RunnableWithPriority(2, () -> {
			int i = queueLevelSupplier.getAsInt();
			this.queue.submit(task, chunkPos, i);
			if (this.sleeping) {
				this.sleeping = false;
				this.pollTask();
			}
		}));
	}

	protected void pollTask() {
		this.dispatcher.schedule(new StrictQueue.RunnableWithPriority(3, () -> {
			TasksForChunk tasksForChunk = this.popTasks();
			if (tasksForChunk == null) {
				this.sleeping = true;
			} else {
				this.scheduleForExecution(tasksForChunk);
			}
		}));
	}

	protected void scheduleForExecution(TasksForChunk tasks) {
		CompletableFuture.allOf((CompletableFuture[])tasks.tasks().stream().map(runnable -> this.executor.scheduleWithResult(completableFuture -> {
			runnable.run();
			completableFuture.complete(Unit.INSTANCE);
		})).toArray(CompletableFuture[]::new)).thenAccept(void_ -> this.pollTask());
	}

	protected void onRelease(long chunkPos) {
	}

	@Nullable
	protected TasksForChunk popTasks() {
		return this.queue.pop();
	}

	public void close() {
		this.executor.close();
	}
}
