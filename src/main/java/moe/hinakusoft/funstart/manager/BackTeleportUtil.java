package moe.hinakusoft.funstart.manager;

import moe.hinakusoft.funstart.FunstartMod;
import moe.hinakusoft.funstart.model.PlayerData;
import moe.hinakusoft.funstart.util.TeleportUtil;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.storage.LevelData;

public final class BackTeleportUtil {
	private BackTeleportUtil() {
	}

	public static void backToDeath(ServerPlayer player) {
		FunstartMod mod = FunstartMod.getInstance();
		PlayerData data = mod.getPlayerDataManager().get(player);
		String value = data.getLastDeathLocation();
		if (value == null || value.isEmpty()) {
			player.sendSystemMessage(moe.hinakusoft.funstart.util.Text.legacy("\u00a7c\u6ca1\u6709\u8bb0\u5f55\u5230\u6b7b\u4ea1\u5730\u70b9"));
			return;
		}
		String[] parts = value.split(",");
		if (parts.length != 6) {
			player.sendSystemMessage(moe.hinakusoft.funstart.util.Text.legacy("\u00a7c\u6b7b\u4ea1\u5730\u70b9\u6570\u636e\u65e0\u6548"));
			return;
		}
		ServerLevel level = TeleportUtil.level(parts[0]);
		if (level == null) {
			player.sendSystemMessage(moe.hinakusoft.funstart.util.Text.legacy("\u00a7c\u6b7b\u4ea1\u5730\u70b9\u6240\u5728\u4e16\u754c\u4e0d\u53ef\u7528"));
			return;
		}
		double x;
		double y;
		double z;
		float yaw;
		float pitch;
		try {
			x = Double.parseDouble(parts[1]);
			y = Double.parseDouble(parts[2]);
			z = Double.parseDouble(parts[3]);
			yaw = Float.parseFloat(parts[4]);
			pitch = Float.parseFloat(parts[5]);
		} catch (NumberFormatException e) {
			player.sendSystemMessage(moe.hinakusoft.funstart.util.Text.legacy("\u00a7c\u6b7b\u4ea1\u5730\u70b9\u6570\u636e\u65e0\u6548"));
			return;
		}
		if (data.getPoints() < 5.0) {
			player.sendSystemMessage(moe.hinakusoft.funstart.util.Text.legacy("\u00a7c\u70b9\u6570\u4e0d\u8db3! \u9700\u8981 5 \u70b9"));
			return;
		}
		BlockPos feet = TeleportUtil.safeFeet(level, BlockPos.containing(x, y, z));
		if (!TeleportUtil.teleport(player, level, feet.getX() + 0.5, feet.getY(), feet.getZ() + 0.5, yaw, pitch)) {
			player.sendSystemMessage(moe.hinakusoft.funstart.util.Text.legacy("\u00a7c\u4f20\u9001\u5931\u8d25"));
			return;
		}
		data.deductPoints(5.0);
		mod.getPlayerDataManager().save(player);
		player.sendSystemMessage(moe.hinakusoft.funstart.util.Text.legacy("\u00a7e[Funstart] \u00a7a\u5df2\u4f20\u9001\u5230\u4e0a\u6b21\u6b7b\u4ea1\u5730\u70b9, \u6d88\u8017 5 \u70b9, \u5269\u4f59 \u00a7e" + PlayerData.fmt(data.getPoints()) + " \u00a7a\u70b9"));
	}

	public static void backToHome(ServerPlayer player) {
		FunstartMod mod = FunstartMod.getInstance();
		ServerPlayer.RespawnConfig config = player.getRespawnConfig();
		if (config == null) {
			player.sendSystemMessage(moe.hinakusoft.funstart.util.Text.legacy("\u00a7c\u4f60\u6ca1\u6709\u8bbe\u7f6e\u91cd\u751f\u70b9"));
			return;
		}
		LevelData.RespawnData respawn = config.respawnData();
		MinecraftServer server = mod.server();
		ServerLevel level = server == null ? null : server.getLevel(respawn.dimension());
		if (level == null) {
			player.sendSystemMessage(moe.hinakusoft.funstart.util.Text.legacy("\u00a7c\u91cd\u751f\u70b9\u6240\u5728\u4e16\u754c\u4e0d\u53ef\u7528"));
			return;
		}
		PlayerData data = mod.getPlayerDataManager().get(player);
		if (data.getPoints() < 3.0) {
			player.sendSystemMessage(moe.hinakusoft.funstart.util.Text.legacy("\u00a7c\u70b9\u6570\u4e0d\u8db3! \u9700\u8981 3 \u70b9"));
			return;
		}
		BlockPos feet = TeleportUtil.safeFeet(level, respawn.pos());
		if (!TeleportUtil.teleport(player, level, feet.getX() + 0.5, feet.getY(), feet.getZ() + 0.5, respawn.yaw(), respawn.pitch())) {
			player.sendSystemMessage(moe.hinakusoft.funstart.util.Text.legacy("\u00a7c\u4f20\u9001\u5931\u8d25"));
			return;
		}
		data.deductPoints(3.0);
		mod.getPlayerDataManager().save(player);
		player.sendSystemMessage(moe.hinakusoft.funstart.util.Text.legacy("\u00a7e[Funstart] \u00a7a\u5df2\u4f20\u9001\u5230\u91cd\u751f\u70b9, \u6d88\u8017 3 \u70b9, \u5269\u4f59 \u00a7e" + PlayerData.fmt(data.getPoints()) + " \u00a7a\u70b9"));
	}

	public static void backToWorld(ServerPlayer player) {
		FunstartMod mod = FunstartMod.getInstance();
		MinecraftServer server = mod.server();
		if (server == null) {
			return;
		}
		ServerLevel level = server.overworld();
		LevelData.RespawnData respawn = level.getRespawnData();
		PlayerData data = mod.getPlayerDataManager().get(player);
		if (data.getPoints() < 3.0) {
			player.sendSystemMessage(moe.hinakusoft.funstart.util.Text.legacy("\u00a7c\u70b9\u6570\u4e0d\u8db3! \u9700\u8981 3 \u70b9"));
			return;
		}
		BlockPos feet = TeleportUtil.safeFeet(level, respawn.pos());
		if (!TeleportUtil.teleport(player, level, feet.getX() + 0.5, feet.getY(), feet.getZ() + 0.5, respawn.yaw(), respawn.pitch())) {
			player.sendSystemMessage(moe.hinakusoft.funstart.util.Text.legacy("\u00a7c\u4f20\u9001\u5931\u8d25"));
			return;
		}
		data.deductPoints(3.0);
		mod.getPlayerDataManager().save(player);
		player.sendSystemMessage(moe.hinakusoft.funstart.util.Text.legacy("\u00a7e[Funstart] \u00a7a\u5df2\u4f20\u9001\u5230\u4e3b\u57ce, \u6d88\u8017 3 \u70b9, \u5269\u4f59 \u00a7e" + PlayerData.fmt(data.getPoints()) + " \u00a7a\u70b9"));
	}
}
