package moe.hinakusoft.funstart.util;

import moe.hinakusoft.funstart.FunstartMod;
import net.minecraft.server.MinecraftServer;

import java.util.PriorityQueue;
import java.util.concurrent.atomic.AtomicInteger;

public final class TickScheduler {
	private record Task(int id, long dueTick, long interval, Runnable action) {
	}

	private static final PriorityQueue<Task> TASKS = new PriorityQueue<>((a, b) -> {
		int byTick = Long.compare(a.dueTick, b.dueTick);
		return byTick != 0 ? byTick : Integer.compare(a.id, b.id);
	});
	private static final AtomicInteger IDS = new AtomicInteger(1);
	private static long currentTick;
	private static MinecraftServer server;

	private TickScheduler() {
	}

	public static void bind(MinecraftServer minecraftServer) {
		server = minecraftServer;
		currentTick = 0L;
		TASKS.clear();
	}

	public static void shutdown() {
		server = null;
		TASKS.clear();
	}

	public static boolean isBound() {
		return server != null;
	}

	public static int runLater(long delayTicks, Runnable action) {
		int id = IDS.getAndIncrement();
		TASKS.add(new Task(id, currentTick + Math.max(0L, delayTicks), -1L, action));
		return id;
	}

	public static int runTimer(long intervalTicks, Runnable action) {
		long interval = Math.max(1L, intervalTicks);
		int id = IDS.getAndIncrement();
		TASKS.add(new Task(id, currentTick + interval, interval, action));
		return id;
	}

	public static void cancel(int id) {
		TASKS.removeIf(task -> task.id() == id);
	}

	public static void tick(MinecraftServer minecraftServer) {
		if (server != minecraftServer) {
			return;
		}
		currentTick++;
		while (!TASKS.isEmpty() && TASKS.peek().dueTick() <= currentTick) {
			Task task = TASKS.poll();
			try {
				task.action().run();
			} catch (Exception e) {
				FunstartMod.LOGGER.error("Scheduled task failed", e);
			}
			if (task.interval() > 0L && TASKS.size() < 100_000) {
				TASKS.add(new Task(task.id(), currentTick + task.interval(), task.interval(), task.action()));
			}
		}
	}
}

