package moe.hinakusoft.funstart.manager;

import moe.hinakusoft.funstart.FunstartMod;
import moe.hinakusoft.funstart.model.PlayerData;
import moe.hinakusoft.funstart.util.JsonStore;
import net.minecraft.server.level.ServerPlayer;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class PlayerDataManager {
	private final Path directory;
	private final Map<UUID, PlayerData> cache = new ConcurrentHashMap<>();
	private final ExecutorService saveExecutor = Executors.newSingleThreadExecutor(task -> {
		Thread thread = new Thread(task, "funstart-playerdata-save");
		thread.setDaemon(true);
		return thread;
	});

	public PlayerDataManager(Path baseDirectory) {
		directory = baseDirectory.resolve("players");
	}

	public PlayerData get(UUID uuid) {
		return cache.computeIfAbsent(uuid, this::load);
	}

	public PlayerData get(ServerPlayer player) {
		return get(player.getUUID());
	}

	public void save(UUID uuid) {
		PlayerData data = cache.get(uuid);
		if (data != null) {
			save(data);
		}
	}

	public void save(ServerPlayer player) {
		save(player.getUUID());
	}

	public void save(PlayerData data) {
		if (data.getUuid() == null) {
			return;
		}
		String json = JsonStore.GSON.toJson(data);
		Path file = directory.resolve(data.getUuid() + ".json");
		saveExecutor.submit(() -> write(file, json));
	}

	public void saveAll() {
		for (PlayerData data : cache.values()) {
			if (data.getUuid() == null) {
				continue;
			}
			write(directory.resolve(data.getUuid() + ".json"), JsonStore.GSON.toJson(data));
		}
	}

	public void cleanAcceptedShares(String warpId) {
		for (Map.Entry<UUID, PlayerData> entry : cache.entrySet()) {
			PlayerData data = entry.getValue();
			if (data.getAcceptedShares().remove(warpId)) {
				save(data);
			}
		}
	}

	private PlayerData load(UUID uuid) {
		PlayerData loaded = JsonStore.read(directory.resolve(uuid + ".json"), PlayerData.class);
		PlayerData data = loaded == null ? new PlayerData(uuid) : loaded;
		data.normalize(uuid);
		return data;
	}

	private void write(Path file, String json) {
		try {
			Files.createDirectories(directory);
			Files.writeString(file, json, StandardCharsets.UTF_8);
		} catch (IOException e) {
			FunstartMod.LOGGER.warn("Failed to save player data {}", file, e);
		}
	}

	public void shutdown() {
		saveAll();
		saveExecutor.shutdown();
	}
}
