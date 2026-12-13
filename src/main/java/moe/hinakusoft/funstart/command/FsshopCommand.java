package moe.hinakusoft.funstart.command;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.DoubleArgumentType;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.LongArgumentType;
import moe.hinakusoft.funstart.FunstartMod;
import moe.hinakusoft.funstart.model.ItemStackData;
import moe.hinakusoft.funstart.model.MarketItem;
import moe.hinakusoft.funstart.util.ItemUtil;
import moe.hinakusoft.funstart.util.Text;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.server.permissions.Permissions;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;

public final class FsshopCommand {
	private FsshopCommand() {
	}

	public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
		dispatcher.register(Commands.literal("fsshop")
			.requires(source -> source.permissions().hasPermission(Permissions.COMMANDS_GAMEMASTER))
			.executes(context -> usage(context.getSource()))
			.then(Commands.literal("new")
				.then(Commands.argument("base", DoubleArgumentType.doubleArg(0.01))
					.then(Commands.argument("daily", IntegerArgumentType.integer(1))
						.then(Commands.argument("up", DoubleArgumentType.doubleArg(0))
							.then(Commands.argument("down", DoubleArgumentType.doubleArg(0))
								.then(Commands.argument("restore", LongArgumentType.longArg(1))
									.executes(context -> create(context.getSource(),
										DoubleArgumentType.getDouble(context, "base"),
										IntegerArgumentType.getInteger(context, "daily"),
										DoubleArgumentType.getDouble(context, "up"),
										DoubleArgumentType.getDouble(context, "down"),
										LongArgumentType.getLong(context, "restore"))))))))));
	}

	private static int usage(CommandSourceStack source) {
		source.sendSuccess(() -> Text.legacy("\u00a7c\u7528\u6cd5: /fsshop new <basevalue> <dailycount> <up%> <down%> <restoretime_h>"), false);
		return 0;
	}

	private static int create(CommandSourceStack source, double baseValue, int dailyCount,
							  double buyAllUp, double notBuyAllDown, long restoreHours) {
		ServerPlayer player;
		try {
			player = source.getPlayerOrException();
		} catch (Exception e) {
			source.sendFailure(Text.legacy("\u00a7c\u8be5\u547d\u4ee4\u53ea\u80fd\u7531\u73a9\u5bb6\u6267\u884c"));
			return 0;
		}
		ItemStack held = player.getMainHandItem();
		if (held.isEmpty()) {
			player.sendSystemMessage(Text.legacy("\u00a7c\u8bf7\u624b\u6301\u8981\u4e0a\u67b6\u7684\u5546\u54c1"));
			return 0;
		}
		MarketItem item = MarketItem.createOpShop(new ItemStackData(held.copy()),
			baseValue, dailyCount, buyAllUp, notBuyAllDown, restoreHours);
		FunstartMod.getInstance().getMarketManager().addItem(item);
		player.sendSystemMessage(Text.legacy("\u00a7a[\u5e02\u573a] OP\u5546\u5e97\u7269\u54c1\u4e0a\u67b6\u6210\u529f! \u00a7e" + ItemUtil.itemName(held)));
		player.sendSystemMessage(Text.legacy("\u00a77\u57fa\u7840\u4ef7: \u00a7e" + String.format("%.1f", baseValue)
			+ " \u00a77| \u65e5\u8865\u8d27: \u00a7e" + dailyCount
			+ " \u00a77| \u6da8: \u00a7e" + buyAllUp + "%"
			+ " \u00a77| \u964d: \u00a7e" + notBuyAllDown + "%"
			+ " \u00a77| \u5468\u671f: \u00a7e" + restoreHours + "h"));
		return 1;
	}
}
