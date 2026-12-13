package moe.hinakusoft.funstart.command;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.StringArgumentType;
import moe.hinakusoft.funstart.FunstartMod;
import moe.hinakusoft.funstart.model.PlayerRank.RankType;
import moe.hinakusoft.funstart.util.PlayerNames;
import moe.hinakusoft.funstart.util.Text;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.server.permissions.Permissions;

import java.util.UUID;

public final class FsrankCommand {
	private FsrankCommand() {
	}

	public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
		dispatcher.register(Commands.literal("fsrank")
			.requires(source -> source.permissions().hasPermission(Permissions.COMMANDS_GAMEMASTER))
			.then(Commands.argument("player", StringArgumentType.word())
				.then(Commands.argument("title", StringArgumentType.string())
					.executes(context -> setRank(context.getSource(),
						StringArgumentType.getString(context, "player"),
						StringArgumentType.getString(context, "title"),
						"default"))
					.then(Commands.argument("type", StringArgumentType.word())
						.executes(context -> setRank(context.getSource(),
							StringArgumentType.getString(context, "player"),
							StringArgumentType.getString(context, "title"),
							StringArgumentType.getString(context, "type")))))));
	}

	private static int setRank(CommandSourceStack source, String name, String title, String typeKey) {
		UUID uuid = PlayerNames.uuid(name);
		if (uuid == null) {
			source.sendFailure(Text.legacy("\u00a7c\u672a\u627e\u5230\u73a9\u5bb6: " + name));
			return 0;
		}
		RankType type = RankType.fromKey(typeKey);
		if (title.equalsIgnoreCase("null")) {
			FunstartMod.getInstance().getRankManager().setRank(uuid, null, type);
			source.sendSuccess(() -> Text.legacy("\u00a7e[Funstart] \u00a7a\u5df2\u5220\u9664 \u00a7b" + name + " \u00a7a\u7684\u5934\u8854"), false);
		} else {
			FunstartMod.getInstance().getRankManager().setRank(uuid, title, type);
			source.sendSuccess(() -> Text.legacy("\u00a7e[Funstart] \u00a7a\u5df2\u8bbe\u7f6e \u00a7b" + name
				+ " \u00a7a\u7684\u5934\u8854\u4e3a: " + type.getColor() + title), false);
		}
		return 1;
	}
}
