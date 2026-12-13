package moe.hinakusoft.funstart.manager;

import com.google.gson.reflect.TypeToken;
import moe.hinakusoft.funstart.FunstartMod;
import moe.hinakusoft.funstart.model.PlayerRank;
import moe.hinakusoft.funstart.model.PlayerRank.RankType;
import moe.hinakusoft.funstart.util.JsonStore;
import moe.hinakusoft.funstart.util.PlayerNames;
import moe.hinakusoft.funstart.util.Text;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.scores.PlayerTeam;
import net.minecraft.server.ServerScoreboard;

import java.lang.reflect.Type;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public class RankManager {
	private static final Type MAP_TYPE = new TypeToken<Map<String, PlayerRank>>() {
	}.getType();

	private final Path file;
	private final Map<UUID, PlayerRank> ranks = new HashMap<>();

	public RankManager(Path directory) {
		file = directory.resolve("ranks.json");
		Map<String, PlayerRank> loaded = JsonStore.read(file, MAP_TYPE);
		if (loaded != null) {
			for (Map.Entry<String, PlayerRank> entry : loaded.entrySet()) {
				try {
					PlayerRank rank = entry.getValue();
					if (rank != null && rank.getTitle() != null && !rank.getTitle().isEmpty()) {
						ranks.put(UUID.fromString(entry.getKey()), rank);
					}
				} catch (IllegalArgumentException ignored) {
				}
			}
		}
	}

	public void saveAll() {
		Map<String, PlayerRank> out = new HashMap<>();
		for (Map.Entry<UUID, PlayerRank> entry : ranks.entrySet()) {
			out.put(entry.getKey().toString(), entry.getValue());
		}
		JsonStore.write(file, out);
	}

	public PlayerRank getRank(UUID uuid) {
		return ranks.get(uuid);
	}

	public RankType getRankType(UUID uuid) {
		PlayerRank rank = ranks.get(uuid);
		return rank == null ? RankType.DEFAULT : rank.getType();
	}

	public String getTitleDisplay(UUID uuid) {
		PlayerRank rank = ranks.get(uuid);
		return rank == null ? "" : rank.getFormatted();
	}

	public void setRank(UUID uuid, String title, RankType type) {
		if (title == null || title.isBlank()) {
			ranks.remove(uuid);
		} else {
			ranks.put(uuid, new PlayerRank(title.trim(), type));
		}
		saveAll();
		MinecraftServer server = FunstartMod.getInstance().server();
		if (server != null) {
			ServerPlayer player = server.getPlayerList().getPlayer(uuid);
			if (player != null) {
				updateTeam(player);
			}
		}
	}

	public boolean hasRank(UUID uuid) {
		return ranks.containsKey(uuid);
	}

	public int getOnlineCountByType(RankType type) {
		MinecraftServer server = FunstartMod.getInstance().server();
		if (server == null) {
			return 0;
		}
		int count = 0;
		for (ServerPlayer player : server.getPlayerList().getPlayers()) {
			if (getRankType(player.getUUID()) == type) {
				count++;
			}
		}
		return count;
	}

	public void updateTeam(ServerPlayer player) {
		MinecraftServer server = FunstartMod.getInstance().server();
		if (server == null) {
			return;
		}
		ServerScoreboard scoreboard = server.getScoreboard();
		String playerName = player.getScoreboardName();
		PlayerTeam current = scoreboard.getPlayersTeam(playerName);
		if (current != null) {
			scoreboard.removePlayerFromTeam(playerName, current);
			if (current.getName().startsWith("fsr_")) {
				scoreboard.removePlayerTeam(current);
			}
		}
		PlayerRank rank = ranks.get(player.getUUID());
		if (rank == null || rank.getTitle() == null || rank.getTitle().isEmpty()) {
			return;
		}
		String teamName = "fsr_" + player.getUUID().toString().replace("-", "").substring(0, 12);
		PlayerTeam team = scoreboard.getPlayerTeam(teamName);
		if (team == null) {
			team = scoreboard.addPlayerTeam(teamName);
		}
		team.setPlayerPrefix(Text.legacy(rank.getFormatted()));
		scoreboard.addPlayerToTeam(playerName, team);
	}

	@SuppressWarnings("unused")
	private String displayName(UUID uuid) {
		return PlayerNames.name(uuid);
	}
}

