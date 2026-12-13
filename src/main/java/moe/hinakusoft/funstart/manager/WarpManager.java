package moe.hinakusoft.funstart.manager;

import com.google.gson.reflect.TypeToken;
import moe.hinakusoft.funstart.FunstartMod;
import moe.hinakusoft.funstart.model.PlayerData;
import moe.hinakusoft.funstart.model.WarpPoint;
import moe.hinakusoft.funstart.util.JsonStore;
import moe.hinakusoft.funstart.util.TickScheduler;
import net.minecraft.server.level.ServerPlayer;

import java.lang.reflect.Type;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public class WarpManager {
	private static final Type MAP_TYPE = new TypeToken<Map<String, WarpPoint>>() {
	}.getType();
	private static final long SHARE_TTL = 120_000L;

	private final Path file;
	private final Map<String, WarpPoint> warps = new ConcurrentHashMap<>();
	private final Map<UUID, List<ShareRequest>> pendingShares = new ConcurrentHashMap<>();
	private boolean cleanupStarted;

	public WarpManager(Path dataDirectory) {
		file = dataDirectory.resolve("warps.json");
		Map<String, WarpPoint> loaded = JsonStore.read(file, MAP_TYPE);
		if (loaded != null) {
			warps.putAll(loaded);
		}
	}

	public void startCleanup() {
		if (cleanupStarted) {
			return;
		}
		cleanupStarted = true;
		TickScheduler.runTimer(600L, () -> {
			long now = System.currentTimeMillis();
			pendingShares.values().forEach(list -> list.removeIf(request -> now - request.timestamp() > SHARE_TTL));
			pendingShares.values().removeIf(List::isEmpty);
		});
	}

	public void save() {
		JsonStore.write(file, warps);
	}

	public boolean createWarp(String name, UUID owner, ServerPlayer player) {
		String id = name.toLowerCase() + "_" + owner;
		if (warps.containsKey(id)) {
			return false;
		}
		WarpPoint point = new WarpPoint(id, name, owner, player.level().dimension().identifier().toString(),
			player.getX(), player.getY(), player.getZ(), player.getYRot(), player.getXRot());
		warps.put(id, point);
		save();
		return true;
	}

	public WarpPoint getWarp(String id) {
		return warps.get(id);
	}

	public WarpPoint findWarpByName(String name, UUID owner) {
		WarpPoint own = warps.get(name.toLowerCase() + "_" + owner);
		if (own != null) {
			return own;
		}
		for (WarpPoint warp : warps.values()) {
			if (warp.getName().equalsIgnoreCase(name)) {
				return warp;
			}
		}
		return null;
	}

	public List<WarpPoint> getOwnWarps(UUID owner) {
		List<WarpPoint> result = new ArrayList<>();
		for (WarpPoint warp : warps.values()) {
			if (warp.getOwner().equals(owner)) {
				result.add(warp);
			}
		}
		return result;
	}

	public List<WarpPoint> getAvailableWarps(ServerPlayer player) {
		PlayerData data = FunstartMod.getInstance().getPlayerDataManager().get(player);
		List<WarpPoint> result = new ArrayList<>();
		for (WarpPoint warp : warps.values()) {
			if (warp.getOwner().equals(player.getUUID()) || data.getAcceptedShares().contains(warp.getId())) {
				result.add(warp);
			}
		}
		return result;
	}

	public boolean deleteWarp(String id, UUID owner) {
		WarpPoint warp = warps.get(id);
		if (warp == null || !warp.getOwner().equals(owner)) {
			return false;
		}
		warps.remove(id);
		save();
		return true;
	}

	public boolean warpExists(String name, UUID owner) {
		return warps.containsKey(name.toLowerCase() + "_" + owner);
	}

	public boolean sendShareRequest(UUID from, UUID to, String warpId) {
		if (from.equals(to)) {
			return false;
		}
		List<ShareRequest> list = pendingShares.computeIfAbsent(to, ignored -> new ArrayList<>());
		synchronized (list) {
			for (ShareRequest request : list) {
				if (request.from().equals(from) && request.warpId().equals(warpId)) {
					return true;
				}
			}
			list.add(new ShareRequest(from, warpId, System.currentTimeMillis()));
		}
		return true;
	}

	public List<ShareRequest> getPendingShares(UUID target) {
		return new ArrayList<>(pendingShares.getOrDefault(target, List.of()));
	}

	public ShareRequest acceptShare(UUID target, UUID fromPlayer) {
		List<ShareRequest> list = pendingShares.get(target);
		if (list == null) {
			return null;
		}
		synchronized (list) {
			Iterator<ShareRequest> iterator = list.iterator();
			while (iterator.hasNext()) {
				ShareRequest request = iterator.next();
				if (request.from().equals(fromPlayer)) {
					iterator.remove();
					if (list.isEmpty()) {
						pendingShares.remove(target);
					}
					return request;
				}
			}
		}
		return null;
	}

	public void denyShare(UUID target, UUID fromPlayer) {
		List<ShareRequest> list = pendingShares.get(target);
		if (list == null) {
			return;
		}
		synchronized (list) {
			list.removeIf(request -> request.from().equals(fromPlayer));
			if (list.isEmpty()) {
				pendingShares.remove(target);
			}
		}
	}

	public record ShareRequest(UUID from, String warpId, long timestamp) {
	}
}
