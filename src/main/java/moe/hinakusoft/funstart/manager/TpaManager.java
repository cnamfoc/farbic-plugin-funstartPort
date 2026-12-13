package moe.hinakusoft.funstart.manager;

import net.minecraft.server.level.ServerPlayer;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public class TpaManager {
	private static final long REQUEST_TTL = 60_000L;

	private final Map<UUID, TpaRequest> requests = new ConcurrentHashMap<>();

	public void createRequest(UUID requester, UUID target, TpaType type) {
		requests.put(requester, new TpaRequest(requester, target, type, System.currentTimeMillis() + REQUEST_TTL));
	}

	public TpaRequest getRequestByRequester(UUID requester) {
		TpaRequest request = requests.get(requester);
		if (request != null && request.isExpired()) {
			requests.remove(requester);
			return null;
		}
		return request;
	}

	public TpaRequest getRequestByTarget(UUID target) {
		for (TpaRequest request : requests.values()) {
			if (request.isExpired()) {
				requests.remove(request.getRequester());
				continue;
			}
			if (request.getTarget().equals(target)) {
				return request;
			}
		}
		return null;
	}

	public TpaRequest removeRequest(UUID requester) {
		return requests.remove(requester);
	}

	public List<TpaRequest> getRequestsByTarget(UUID target) {
		List<TpaRequest> result = new ArrayList<>();
		for (TpaRequest request : requests.values()) {
			if (request.isExpired()) {
				requests.remove(request.getRequester());
				continue;
			}
			if (request.getTarget().equals(target)) {
				result.add(request);
			}
		}
		return result;
	}

	public boolean hasPendingRequest(UUID requester) {
		return getRequestByRequester(requester) != null;
	}

	public List<TpaRequest> removeAllRequestsByPlayer(UUID playerUuid) {
		List<TpaRequest> removed = new ArrayList<>();
		requests.values().removeIf(request -> {
			if (request.getRequester().equals(playerUuid) || request.getTarget().equals(playerUuid)) {
				removed.add(request);
				return true;
			}
			return false;
		});
		return removed;
	}

	public List<TpaRequest> onQuit(ServerPlayer player) {
		return removeAllRequestsByPlayer(player.getUUID());
	}

	public static final class TpaRequest {
		private final UUID requester;
		private final UUID target;
		private final TpaType type;
		private final long expireTime;

		public TpaRequest(UUID requester, UUID target, TpaType type, long expireTime) {
			this.requester = requester;
			this.target = target;
			this.type = type;
			this.expireTime = expireTime;
		}

		public UUID getRequester() {
			return requester;
		}

		public UUID getTarget() {
			return target;
		}

		public TpaType getType() {
			return type;
		}

		public boolean isExpired() {
			return System.currentTimeMillis() >= expireTime;
		}
	}

	public enum TpaType {
		TPA,
		TPAH
	}
}
