package moe.hinakusoft.funstart.listener;

import moe.hinakusoft.funstart.FunstartMod;
import moe.hinakusoft.funstart.model.PlayerData;
import moe.hinakusoft.funstart.util.Text;
import net.minecraft.server.level.ServerPlayer;

public final class PlayerListener {
	private PlayerListener() {
	}

	public static void onJoin(ServerPlayer player) {
		FunstartMod mod = FunstartMod.getInstance();
		PlayerData data = mod.getPlayerDataManager().get(player);
		mod.getRankManager().updateTeam(player);
		player.sendSystemMessage(Text.legacy("\u00a7e[Funstart] \u00a7a\u6b22\u8fce\u56de\u6765! \u4f60\u7684\u70b9\u6570: \u00a7b" + PlayerData.fmt(data.getPoints())));
		player.sendSystemMessage(Text.legacy("\u00a77\u53f3\u952e\u9762\u677f\u949f\u6253\u5f00\u529f\u80fd\u9762\u677f, \u8f93\u5165 \u00a7e/fstget \u00a77\u83b7\u53d6\u9762\u677f\u949f"));
	}

	public static void onDisconnect(ServerPlayer player) {
		FunstartMod.getInstance().getPlayerDataManager().save(player);
	}
}
