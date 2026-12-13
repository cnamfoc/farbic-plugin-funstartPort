package moe.hinakusoft.funstart.command;

import com.mojang.brigadier.CommandDispatcher;
import moe.hinakusoft.funstart.listener.PanelGui;
import moe.hinakusoft.funstart.util.Text;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.server.level.ServerPlayer;

public final class FstGetCommand {
	private FstGetCommand() {
	}

	public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
		dispatcher.register(Commands.literal("fstget").executes(context -> give(context.getSource())));
	}

	private static int give(CommandSourceStack source) {
		ServerPlayer player;
		try {
			player = source.getPlayerOrException();
		} catch (Exception e) {
			source.sendFailure(Text.legacy("\u00a7c\u8be5\u6307\u4ee4\u4ec5\u9650\u73a9\u5bb6\u4f7f\u7528"));
			return 0;
		}
		var inventory = player.getInventory();
		boolean hasSlot = false;
		for (int i = 0; i < 36; i++) {
			if (inventory.getItem(i).isEmpty()) {
				hasSlot = true;
				break;
			}
		}
		if (!hasSlot) {
			player.sendSystemMessage(Text.legacy("\u00a7c\u80cc\u5305\u5df2\u6ee1, \u8bf7\u6e05\u7406\u51fa\u7a7a\u683c\u540e\u518d\u8bd5"));
			return 0;
		}
		inventory.add(PanelGui.createPanelClock());
		player.sendSystemMessage(Text.legacy("\u00a7e[Funstart] \u00a7a\u5df2\u83b7\u5f97\u9762\u677f\u949f, \u53f3\u952e\u6253\u5f00\u529f\u80fd\u9762\u677f"));
		return 1;
	}
}
