package moe.hinakusoft.funstart.manager;

import com.google.gson.reflect.TypeToken;
import moe.hinakusoft.funstart.FunstartMod;
import moe.hinakusoft.funstart.model.ClaimRegion;
import moe.hinakusoft.funstart.model.PlayerData;
import moe.hinakusoft.funstart.util.JsonStore;
import moe.hinakusoft.funstart.util.TeleportUtil;
import moe.hinakusoft.funstart.util.Text;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.storage.LevelData;

import java.lang.reflect.Type;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

public class ClaimManager {
	private static final long FREE_VOLUME = 80L * 100 * 80;
	private static final double COST_PER_100 = 2.5;
	private static final long SESSION_TIMEOUT = 600_000L;
	private static final Type LIST_TYPE = new TypeToken<List<ClaimRegion>>() {
	}.getType();

	private final Path file;
	private final List<ClaimRegion> claims = new ArrayList<>();
	private final Map<UUID, ClaimSessionData> sessions = new HashMap<>();
	private final Map<UUID, UUID> reclaimTargets = new HashMap<>();

	public ClaimManager(Path dataDirectory) {
		file = dataDirectory.resolve("claims.json");
		List<ClaimRegion> loaded = JsonStore.read(file, LIST_TYPE);
		if (loaded != null) {
			for (ClaimRegion claim : loaded) {
				claim.normalize();
				claims.add(claim);
			}
		}
	}

	public void save() {
		JsonStore.write(file, claims);
	}

	public boolean isInSpawnProtection(ServerLevel level, BlockPos pos) {
		MinecraftServer server = FunstartMod.getInstance().server();
		if (server == null) {
			return false;
		}
		ServerLevel overworld = server.overworld();
		if (level != overworld) {
			return false;
		}
		LevelData.RespawnData spawn = overworld.getRespawnData();
		ServerSettings settings = FunstartMod.getInstance().getServerSettings();
		int dx = Math.abs(pos.getX() - spawn.pos().getX());
		int dz = Math.abs(pos.getZ() - spawn.pos().getZ());
		return dx <= settings.getSpawnRadiusX() && dz <= settings.getSpawnRadiusZ();
	}

	public ClaimRegion getClaimAt(ServerLevel level, BlockPos pos) {
		return getClaimAt(level.dimension().identifier().toString(), pos.getX(), pos.getY(), pos.getZ());
	}

	public ClaimRegion getClaimAt(String dimension, int x, int y, int z) {
		for (ClaimRegion claim : claims) {
			if (claim.contains(dimension, x, y, z)) {
				return claim;
			}
		}
		return null;
	}

	public ClaimRegion getClaimByOwner(UUID owner) {
		for (ClaimRegion claim : claims) {
			if (claim.getOwner().equals(owner)) {
				return claim;
			}
		}
		return null;
	}

	public List<ClaimRegion> getAllClaims() {
		return new ArrayList<>(claims);
	}

	public boolean canBuild(ServerPlayer player, ServerLevel level, BlockPos pos) {
		if (isOp(player)) {
			return true;
		}
		if (isInSpawnProtection(level, pos)) {
			return false;
		}
		ClaimRegion claim = getClaimAt(level, pos);
		if (claim == null) {
			return true;
		}
		return claim.getOwner().equals(player.getUUID()) || claim.getTrustedPlayers().contains(player.getUUID());
	}

	public String createClaim(ServerPlayer player, ServerLevel level, BlockPos first, ServerLevel secondLevel, BlockPos second) {
		if (level != secondLevel) {
			return "\u00a7c\u4e24\u4e2a\u89d2\u70b9\u5fc5\u987b\u5728\u540c\u4e00\u4e16\u754c";
		}
		String dimension = level.dimension().identifier().toString();
		int x1 = Math.min(first.getX(), second.getX());
		int y1 = Math.min(first.getY(), second.getY());
		int z1 = Math.min(first.getZ(), second.getZ());
		int x2 = Math.max(first.getX(), second.getX());
		int y2 = Math.max(first.getY(), second.getY());
		int z2 = Math.max(first.getZ(), second.getZ());
		UUID owner = reclaimTargets.getOrDefault(player.getUUID(), player.getUUID());

		if (isInSpawnProtection(level, new BlockPos(x1, y1, z1)) || isInSpawnProtection(level, new BlockPos(x2, y2, z2))) {
			return "\u00a7c\u5708\u5730\u533a\u57df\u4e0e\u51fa\u751f\u70b9\u4fdd\u62a4\u533a\u91cd\u53e0";
		}

		ClaimRegion candidate = new ClaimRegion(owner, dimension, x1, y1, z1, x2, y2, z2);
		for (ClaimRegion claim : claims) {
			if (!owner.equals(player.getUUID()) && claim.getOwner().equals(owner)) {
				continue;
			}
			if (claim.getOwner().equals(owner)) {
				return "\u00a7c\u4f60\u5df2\u7ecf\u6709\u4e00\u4e2a\u5708\u5730\u4e86, \u6700\u591a\u53ea\u80fd\u6709\u4e00\u4e2a";
			}
			if (claim.overlaps(candidate)) {
				return "\u00a7c\u5708\u5730\u533a\u57df\u4e0e\u5176\u4ed6\u73a9\u5bb6\u9886\u5730\u91cd\u53e0";
			}
		}

		long volume = candidate.getVolume();
		if (volume < 2) {
			return "\u00a7c\u5708\u5730\u9762\u79ef\u592a\u5c0f (\u81f3\u5c112\u4e2a\u65b9\u5757)";
		}
		long extra = Math.max(0, volume - FREE_VOLUME);
		double cost = (extra / 100.0) * COST_PER_100;
		if (cost > 0) {
			PlayerData data = FunstartMod.getInstance().getPlayerDataManager().get(player);
			if (data.getPoints() < cost) {
				return "\u00a7c\u70b9\u6570\u4e0d\u8db3! \u5708\u5730\u989d\u5916\u4f53\u79ef " + extra + " \u9700\u8981 "
					+ String.format("%.1f", cost) + " \u70b9, \u4f60\u53ea\u6709 " + String.format("%.1f", data.getPoints()) + " \u70b9";
			}
			data.deductPoints(cost);
			FunstartMod.getInstance().getPlayerDataManager().save(player);
		}

		if (!owner.equals(player.getUUID())) {
			claims.removeIf(claim -> claim.getOwner().equals(owner));
		}
		claims.add(candidate);
		save();
		return null;
	}

	public void deleteClaim(UUID owner) {
		claims.removeIf(claim -> claim.getOwner().equals(owner));
		save();
	}

	public boolean addTrusted(UUID owner, UUID trusted) {
		ClaimRegion claim = getClaimByOwner(owner);
		if (claim == null || claim.getTrustedPlayers().contains(trusted)) {
			return false;
		}
		claim.getTrustedPlayers().add(trusted);
		save();
		return true;
	}

	public boolean removeTrusted(UUID owner, UUID trusted) {
		ClaimRegion claim = getClaimByOwner(owner);
		if (claim == null || !claim.getTrustedPlayers().remove(trusted)) {
			return false;
		}
		save();
		return true;
	}

	public ClaimSessionData getSession(UUID uuid) {
		return sessions.get(uuid);
	}

	public boolean hasActiveSession(UUID uuid) {
		return sessions.containsKey(uuid);
	}

	public void startClaimSession(ServerPlayer player) {
		UUID uuid = player.getUUID();
		FunstartMod.getInstance().getPendingWarps().remove(uuid);
		FunstartMod.getInstance().removePendingChatAction(uuid);
		sessions.put(uuid, new ClaimSessionData());
		FunstartMod.getInstance().addPendingChatAction(uuid, FunstartMod.PendingChatType.CLAIM_POSITION, null, 12000L);
		player.sendSystemMessage(Text.legacy("\u00a76[\u5708\u5730] \u8bf7\u7834\u574f\u7b2c\u4e00\u4e2a\u89d2\u65b9\u5757, \u7136\u540e\u5728\u804a\u5929\u6846\u8f93\u5165 \u00a7e1 \u00a76\u786e\u8ba4"));
		player.sendSystemMessage(Text.legacy("\u00a77(\u53ea\u7834\u574f\u4e0d\u8f93\u5165\u6570\u5b57, \u5750\u6807\u4e0d\u4f1a\u63d0\u4ea4)"));
	}

	public void setPendingBreak(ServerPlayer player, ServerLevel level, BlockPos pos) {
		ClaimSessionData session = sessions.get(player.getUUID());
		if (session == null) {
			return;
		}
		session.breakDimension = level.dimension().identifier().toString();
		session.lastActivity = System.currentTimeMillis();
		if (!session.firstSet) {
			session.firstDimension = session.breakDimension;
			session.x1 = pos.getX();
			session.y1 = pos.getY();
			session.z1 = pos.getZ();
		} else {
			session.x2 = pos.getX();
			session.y2 = pos.getY();
			session.z2 = pos.getZ();
			session.secondCornerSet = true;
		}
	}

	public void handleClaimChat(ServerPlayer player, String message) {
		UUID uuid = player.getUUID();
		ClaimSessionData session = sessions.get(uuid);
		if (session == null) {
			return;
		}
		if (System.currentTimeMillis() - session.lastActivity > SESSION_TIMEOUT) {
			sessions.remove(uuid);
			clearReclaimTarget(uuid);
			FunstartMod.getInstance().removePendingChatAction(uuid);
			player.sendSystemMessage(Text.legacy("\u00a7c\u5708\u5730\u64cd\u4f5c\u5df2\u8d85\u65f6"));
			return;
		}
		if (message.equals("1") && !session.firstSet) {
			if (session.breakDimension == null) {
				player.sendSystemMessage(Text.legacy("\u00a7c\u8bf7\u5148\u7834\u574f\u4e00\u4e2a\u65b9\u5757\u540e\u518d\u8f93\u5165 1"));
				return;
			}
			session.firstSet = true;
			player.sendSystemMessage(Text.legacy("\u00a76[\u5708\u5730] \u89d2\u70b91\u5df2\u786e\u8ba4: \u00a7e" + session.x1 + ", " + session.y1 + ", " + session.z1));
			player.sendSystemMessage(Text.legacy("\u00a76\u8bf7\u7834\u574f\u7b2c\u4e8c\u4e2a\u89d2\u65b9\u5757, \u7136\u540e\u5728\u804a\u5929\u6846\u8f93\u5165 \u00a7e2 \u00a76\u786e\u8ba4"));
			session.breakDimension = null;
			session.lastActivity = System.currentTimeMillis();
			return;
		}
		if (message.equals("2")) {
			if (!session.firstSet) {
				player.sendSystemMessage(Text.legacy("\u00a7c\u8bf7\u5148\u786e\u8ba4\u89d2\u70b91 (\u8f93\u5165 1)"));
				return;
			}
			if (session.breakDimension == null) {
				player.sendSystemMessage(Text.legacy("\u00a7c\u8bf7\u5148\u7834\u574f\u4e00\u4e2a\u65b9\u5757\u540e\u518d\u8f93\u5165 2"));
				return;
			}
			MinecraftServer server = FunstartMod.getInstance().server();
			if (server == null) {
				return;
			}
			ServerLevel firstLevel = TeleportUtil.level(session.firstDimension);
			ServerLevel secondLevel = TeleportUtil.level(session.breakDimension);
			if (firstLevel == null || secondLevel == null) {
				player.sendSystemMessage(Text.legacy("\u00a7c\u5708\u5730\u4e16\u754c\u4e0d\u53ef\u7528"));
				return;
			}
			String result = createClaim(player,
				firstLevel, new BlockPos(session.x1, session.y1, session.z1),
				secondLevel, new BlockPos(session.x2, session.y2, session.z2));
			if (result == null) {
				player.sendSystemMessage(Text.legacy("\u00a7e[Funstart] \u00a7a\u9886\u5730\u521b\u5efa\u6210\u529f!"));
			} else {
				player.sendSystemMessage(Text.legacy(result));
			}
			sessions.remove(uuid);
			clearReclaimTarget(uuid);
			FunstartMod.getInstance().removePendingChatAction(uuid);
		}
	}

	public void setReclaimTarget(UUID admin, UUID targetOwner) {
		if (targetOwner == null) {
			reclaimTargets.remove(admin);
		} else {
			reclaimTargets.put(admin, targetOwner);
		}
	}

	public UUID getReclaimTarget(UUID admin) {
		return reclaimTargets.get(admin);
	}

	public void clearReclaimTarget(UUID admin) {
		reclaimTargets.remove(admin);
	}

	public String spawnRadiusText() {
		ServerSettings settings = FunstartMod.getInstance().getServerSettings();
		return Math.max(settings.getSpawnRadiusX(), settings.getSpawnRadiusZ()) + "";
	}

	public static boolean isOp(ServerPlayer player) {
		MinecraftServer server = FunstartMod.getInstance().server();
		return server != null && server.getPlayerList().isOp(new net.minecraft.server.players.NameAndId(player.getGameProfile()));
	}

	public static class ClaimSessionData {
		public boolean firstSet;
		public boolean secondCornerSet;
		public String breakDimension;
		public String firstDimension;
		public int x1;
		public int y1;
		public int z1;
		public int x2;
		public int y2;
		public int z2;
		public long lastActivity = System.currentTimeMillis();
	}

	private static final class TeleportUtil {
		private static ServerLevel level(String dimensionKey) {
			return moe.hinakusoft.funstart.util.TeleportUtil.level(dimensionKey);
		}
	}
}
