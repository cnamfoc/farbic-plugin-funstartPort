package moe.hinakusoft.funstart.util;

import moe.hinakusoft.funstart.FunstartMod;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.LevelData;
import net.minecraft.core.registries.Registries;

import java.util.Set;

public final class TeleportUtil {
	private TeleportUtil() {
	}

	public static boolean teleport(ServerPlayer player, ServerLevel level, double x, double y, double z,
								   float yaw, float pitch) {
		return player.teleportTo(level, x, y, z, Set.of(), yaw, pitch, false);
	}

	public static ServerLevel level(String dimensionKey) {
		MinecraftServer server = FunstartMod.getInstance().server();
		if (server == null) {
			return null;
		}
		Identifier id = Identifier.tryParse(dimensionKey);
		if (id == null) {
			return null;
		}
		return server.getLevel(ResourceKey.create(Registries.DIMENSION, id));
	}

	public static BlockPos safeFeet(ServerLevel level, BlockPos base) {
		for (int dy = 0; dy <= 4; dy++) {
			BlockPos candidate = base.above(dy);
			if (level.isEmptyBlock(candidate) && level.isEmptyBlock(candidate.above())) {
				return candidate;
			}
		}
		return base.above();
	}

	public static LevelData.RespawnData overworldSpawn(MinecraftServer server) {
		return server.overworld().getRespawnData();
	}
}
