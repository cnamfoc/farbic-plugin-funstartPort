package moe.hinakusoft.funstart.manager;

import moe.hinakusoft.funstart.model.PlayerData;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.List;

public final class DailyTaskManager {
	public static final List<TaskDef> TASKS = List.of(
		new TaskDef("\u6316\u6398\u65b9\u5757", "\u6316\u6398\u6307\u5b9a\u6570\u91cf\u7684\u65b9\u5757", 300, 30.0),
		new TaskDef("\u51fb\u6740\u751f\u7269", "\u51fb\u6740\u6307\u5b9a\u6570\u91cf\u7684\u751f\u7269", 15, 25.0),
		new TaskDef("\u5df2\u5f03\u7528", "Unknown", 0, 0.0)
	);

	private static final SimpleDateFormat DATE_FMT = new SimpleDateFormat("yyyy-MM-dd");
	private static String cachedDate = "";
	private static long lastDateCheck;

	private DailyTaskManager() {
	}

	public record TaskDef(String name, String description, int target, double reward) {
	}

	public static String getTodayDate() {
		long now = System.currentTimeMillis();
		if (now - lastDateCheck > 60_000L) {
			cachedDate = DATE_FMT.format(new Date());
			lastDateCheck = now;
		}
		return cachedDate;
	}

	public static void checkAndReset(PlayerData data) {
		String today = getTodayDate();
		if (!today.equals(data.getTaskDate())) {
			data.setTaskDate(today);
			data.setTaskProgress(new int[3]);
			data.setTaskCompleted(new boolean[3]);
		}
	}

	public static void incrementTask(PlayerData data, int index, int amount) {
		checkAndReset(data);
		if (index < 0 || index >= TASKS.size()) {
			return;
		}
		if (data.getTaskCompleted()[index]) {
			return;
		}
		int[] progress = data.getTaskProgress();
		progress[index] = Math.min(progress[index] + amount, TASKS.get(index).target());
		if (progress[index] >= TASKS.get(index).target()) {
			data.getTaskCompleted()[index] = true;
		}
	}

	public static boolean claimReward(PlayerData data, int index) {
		checkAndReset(data);
		if (index < 0 || index >= TASKS.size()) {
			return false;
		}
		if (!data.getTaskCompleted()[index]) {
			return false;
		}
		data.getTaskCompleted()[index] = false;
		data.getTaskProgress()[index] = 0;
		data.addPoints(TASKS.get(index).reward());
		return true;
	}
}
