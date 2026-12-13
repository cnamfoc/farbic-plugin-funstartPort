package moe.hinakusoft.funstart.listener;

import moe.hinakusoft.funstart.FunstartMod;
import moe.hinakusoft.funstart.gui.GuiView;
import moe.hinakusoft.funstart.manager.DailyTaskManager;
import moe.hinakusoft.funstart.model.PlayerData;
import moe.hinakusoft.funstart.util.ItemUtil;
import moe.hinakusoft.funstart.util.Text;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;

import java.util.List;

public final class DailyTaskGui {
	private DailyTaskGui() {
	}

	public static void open(ServerPlayer player) {
		new TaskView(player).open();
	}

	private static final class TaskView extends GuiView {
		private final PlayerData data;

		private TaskView(ServerPlayer player) {
			super(player, 3);
			data = FunstartMod.getInstance().getPlayerDataManager().get(player);
			DailyTaskManager.checkAndReset(data);
		}

		@Override
		protected Component title() {
			return Text.legacy("\u00a76\u00a7l\u53ef\u91cd\u590d\u4efb\u52a1");
		}

		@Override
		protected void build() {
			for (int i = 0; i < 3; i++) {
				DailyTaskManager.TaskDef task = DailyTaskManager.TASKS.get(i);
				int progress = data.getTaskProgress()[i];
				boolean completed = data.getTaskCompleted()[i];
				int target = task.target();
				Item icon = switch (i) {
					case 0 -> Items.DIAMOND_PICKAXE;
					case 1 -> Items.ZOMBIE_HEAD;
					default -> Items.EXPERIENCE_BOTTLE;
				};
				double percent = (double) progress / target * 100;
				String bar = bar(percent, 20);
				set(i, ItemUtil.named(completed ? Items.SUNFLOWER : icon,
					(completed ? "\u00a7a\u00a7l\u2714 " : "\u00a76\u00a7l") + task.name(),
					List.of("\u00a77" + task.description(), "",
						"\u00a77\u8fdb\u5ea6: \u00a7e" + progress + "\u00a77/\u00a7e" + target,
						"\u00a77" + bar + " \u00a7f" + String.format("%.0f", percent) + "%", "",
						completed ? "\u00a7e\u70b9\u51fb\u9886\u53d6 \u00a76" + PlayerData.fmt(task.reward()) + " \u00a7e\u70b9" : "\u00a77\u8fdb\u884c\u4e2d...")));
			}
			set(26, ItemUtil.named(Items.CLOCK, "\u00a77\u4efb\u52a1\u65e5\u671f: \u00a7f" + DailyTaskManager.getTodayDate(),
				List.of("\u00a77\u5b8c\u6210\u540e\u53ef\u91cd\u590d\u9886\u53d6", "\u00a77\u5b8c\u6210\u6240\u6709\u4efb\u52a1\u53ef\u83b7\u5f97\u989d\u5916\u5956\u52b1!")));
			fillEmpty(button(" "));
		}

		@Override
		public void onClick(int slot, int button, ContainerInput input) {
			if (slot < 0 || slot >= 3) {
				return;
			}
			DailyTaskManager.checkAndReset(data);
			if (!data.getTaskCompleted()[slot]) {
				player.sendSystemMessage(Text.legacy("\u00a7c\u8be5\u4efb\u52a1\u5c1a\u672a\u5b8c\u6210"));
				return;
			}
			if (DailyTaskManager.claimReward(data, slot)) {
				FunstartMod.getInstance().getPlayerDataManager().save(player);
				DailyTaskManager.TaskDef task = DailyTaskManager.TASKS.get(slot);
				player.sendSystemMessage(Text.legacy("\u00a7e[Funstart] \u00a7a\u9886\u53d6\u4e86\u6bcf\u65e5\u4efb\u52a1\u5956\u52b1 \u00a76"
					+ PlayerData.fmt(task.reward()) + " \u00a7a\u70b9"));
				DailyTaskGui.open(player);
			}
		}

		private static String bar(double percent, int length) {
			int filled = (int) (percent / 100 * length);
			StringBuilder builder = new StringBuilder("\u00a7a");
			for (int i = 0; i < length; i++) {
				if (i == filled) {
					builder.append("\u00a77");
				}
				builder.append('\u25a0');
			}
			return builder.toString();
		}
	}
}
