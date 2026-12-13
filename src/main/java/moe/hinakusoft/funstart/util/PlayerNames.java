package moe.hinakusoft.funstart.util;

import moe.hinakusoft.funstart.FunstartMod;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;

import java.util.UUID;

public final class PlayerNames {
	private PlayerNames() {
	}

	public static String name(UUID uuid) {
		if (uuid == null) {
			return "\u672a\u77e5";
		}
		MinecraftServer server = FunstartMod.getInstance().server();
		if (server == null) {
			return uuid.toString().substring(0, 8);
		}
		ServerPlayer online = server.getPlayerList().getPlayer(uuid);
		if (online != null) {
			return online.getGameProfile().name();
		}
		return server.services().nameToIdCache().get(uuid)
			.map(nameAndId -> nameAndId.name())
			.orElse(uuid.toString().substring(0, 8));
	}

	public static UUID uuid(String name) {
		MinecraftServer server = FunstartMod.getInstance().server();
		if (server == null) {
			return null;
		}
		ServerPlayer online = server.getPlayerList().getPlayerByName(name);
		if (online != null) {
			return online.getUUID();
		}
		return server.services().nameToIdCache().get(name)
			.map(nameAndId -> nameAndId.id())
			.orElse(null);
	}
}

