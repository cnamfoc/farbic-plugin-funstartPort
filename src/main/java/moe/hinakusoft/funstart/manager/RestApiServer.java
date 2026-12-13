package moe.hinakusoft.funstart.manager;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpHandler;
import com.sun.net.httpserver.HttpServer;
import moe.hinakusoft.funstart.FunstartMod;
import moe.hinakusoft.funstart.model.PlayerData;
import moe.hinakusoft.funstart.util.TickScheduler;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.stats.Stats;
import net.minecraft.world.level.block.Block;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.concurrent.Executors;

public class RestApiServer {
	private final FunstartMod mod;
	private final HttpServer server;
	private final byte[] webHtml;
	private final ArrayDeque<Double> tpsSamples = new ArrayDeque<>();

	public RestApiServer(FunstartMod mod, int port) throws IOException {
		this.mod = mod;
		server = HttpServer.create(new InetSocketAddress(port), 0);
		server.createContext("/", new WebHandler());
		server.createContext("/api/ranking", new RankingHandler());
		server.createContext("/api/players", new PlayersHandler());
		server.createContext("/api/status", new StatusHandler());
		server.setExecutor(Executors.newVirtualThreadPerTaskExecutor());

		byte[] html = null;
		try (InputStream input = getClass().getClassLoader().getResourceAsStream("web/index.html")) {
			if (input != null) {
				html = input.readAllBytes();
			}
		} catch (Exception ignored) {
		}
		webHtml = html;
		TickScheduler.runTimer(20L, this::sampleTps);
	}

	public void start() {
		server.start();
		mod.getLogger().info("REST API started on port {}", server.getAddress().getPort());
	}

	public void stop() {
		server.stop(0);
	}

	private void sampleTps() {
		MinecraftServer minecraftServer = mod.server();
		if (minecraftServer == null) {
			return;
		}
		double averageMs = minecraftServer.getAverageTickTimeNanos() / 1_000_000.0;
		double tps = Math.min(20.0, 1000.0 / Math.max(50.0, averageMs));
		synchronized (tpsSamples) {
			tpsSamples.addLast(tps);
			while (tpsSamples.size() > 900) {
				tpsSamples.removeFirst();
			}
		}
	}

	private double tpsWindow(int samples) {
		synchronized (tpsSamples) {
			if (tpsSamples.isEmpty()) {
				return 20.0;
			}
			int count = Math.min(samples, tpsSamples.size());
			double total = 0;
			int index = 0;
			int start = tpsSamples.size() - count;
			for (double value : tpsSamples) {
				if (index++ >= start) {
					total += value;
				}
			}
			return total / count;
		}
	}

	private void jsonResponse(HttpExchange exchange, String json) throws IOException {
		byte[] bytes = json.getBytes(StandardCharsets.UTF_8);
		exchange.getResponseHeaders().set("Content-Type", "application/json; charset=utf-8");
		exchange.getResponseHeaders().set("Access-Control-Allow-Origin", "*");
		exchange.sendResponseHeaders(200, bytes.length);
		try (OutputStream output = exchange.getResponseBody()) {
			output.write(bytes);
		}
	}

	private void errorResponse(HttpExchange exchange, int code, String message) throws IOException {
		String json = "{\"error\":\"" + escape(message) + "\"}";
		byte[] bytes = json.getBytes(StandardCharsets.UTF_8);
		exchange.getResponseHeaders().set("Content-Type", "application/json; charset=utf-8");
		exchange.sendResponseHeaders(code, bytes.length);
		try (OutputStream output = exchange.getResponseBody()) {
			output.write(bytes);
		}
	}

	private static String escape(String value) {
		return value.replace("\\", "\\\\").replace("\"", "\\\"")
			.replace("\n", "\\n").replace("\r", "\\r").replace("\t", "\\t");
	}

	private static String quote(String value) {
		return "\"" + escape(value == null ? "" : value) + "\"";
	}

	private final class WebHandler implements HttpHandler {
		@Override
		public void handle(HttpExchange exchange) throws IOException {
			String path = exchange.getRequestURI().getPath();
			if (!path.equals("/") && !path.equals("/index.html")) {
				byte[] notFound = "404 Not Found".getBytes(StandardCharsets.UTF_8);
				exchange.sendResponseHeaders(404, notFound.length);
				try (OutputStream output = exchange.getResponseBody()) {
					output.write(notFound);
				}
				return;
			}
			if (webHtml == null) {
				byte[] message = "Web UI not available".getBytes(StandardCharsets.UTF_8);
				exchange.sendResponseHeaders(503, message.length);
				try (OutputStream output = exchange.getResponseBody()) {
					output.write(message);
				}
				return;
			}
			exchange.getResponseHeaders().set("Content-Type", "text/html; charset=utf-8");
			exchange.sendResponseHeaders(200, webHtml.length);
			try (OutputStream output = exchange.getResponseBody()) {
				output.write(webHtml);
			}
		}
	}

	private final class RankingHandler implements HttpHandler {
		@Override
		public void handle(HttpExchange exchange) throws IOException {
			if (!"GET".equalsIgnoreCase(exchange.getRequestMethod())) {
				errorResponse(exchange, 405, "Method not allowed");
				return;
			}
			MinecraftServer minecraftServer = mod.server();
			if (minecraftServer == null) {
				errorResponse(exchange, 503, "Server not ready");
				return;
			}
			List<PlayerData> all = new ArrayList<>();
			for (ServerPlayer player : minecraftServer.getPlayerList().getPlayers()) {
				all.add(mod.getPlayerDataManager().get(player));
			}
			all.sort(Comparator.comparingDouble(PlayerData::getTotalPointsEarned).reversed());
			StringBuilder json = new StringBuilder("[");
			for (int i = 0; i < Math.min(all.size(), 50); i++) {
				PlayerData data = all.get(i);
				ServerPlayer player = minecraftServer.getPlayerList().getPlayer(data.getUuid());
				if (i > 0) {
					json.append(',');
				}
				json.append('{')
					.append("\"rank\":").append(i + 1).append(',')
					.append("\"uuid\":").append(quote(String.valueOf(data.getUuid()))).append(',')
					.append("\"name\":").append(quote(player == null ? "\u672a\u77e5" : player.getGameProfile().name())).append(',')
					.append("\"totalPointsEarned\":").append(String.format(java.util.Locale.ROOT, "%.2f", data.getTotalPointsEarned())).append(',')
					.append("\"totalDamageDealt\":").append(String.format(java.util.Locale.ROOT, "%.1f", data.getTotalDamageDealt())).append(',')
					.append("\"health\":").append(player != null ? String.format(java.util.Locale.ROOT, "%.1f", player.getHealth()) : "0").append(',')
					.append("\"level\":").append(player != null ? player.experienceLevel : 0).append(',')
					.append("\"playTime\":").append(player != null ? player.getStats().getValue(Stats.CUSTOM, Stats.PLAY_TIME) / 20 : 0)
					.append('}');
			}
			json.append(']');
			jsonResponse(exchange, json.toString());
		}
	}

	private final class PlayersHandler implements HttpHandler {
		@Override
		public void handle(HttpExchange exchange) throws IOException {
			if (!"GET".equalsIgnoreCase(exchange.getRequestMethod())) {
				errorResponse(exchange, 405, "Method not allowed");
				return;
			}
			MinecraftServer minecraftServer = mod.server();
			if (minecraftServer == null) {
				errorResponse(exchange, 503, "Server not ready");
				return;
			}
			String query = exchange.getRequestURI().getQuery();
			String name = null;
			if (query != null) {
				for (String part : query.split("&")) {
					String[] pieces = part.split("=", 2);
					if (pieces.length == 2 && "name".equalsIgnoreCase(pieces[0])) {
						name = pieces[1];
					}
				}
			}
			if (name != null && !name.isEmpty()) {
				ServerPlayer player = minecraftServer.getPlayerList().getPlayerByName(name);
				if (player == null) {
					errorResponse(exchange, 404, "Player not found");
					return;
				}
				jsonResponse(exchange, playerJson(player));
				return;
			}
			StringBuilder json = new StringBuilder("[");
			boolean first = true;
			for (ServerPlayer player : minecraftServer.getPlayerList().getPlayers()) {
				if (!first) {
					json.append(',');
				}
				first = false;
				json.append(playerJson(player));
			}
			json.append(']');
			jsonResponse(exchange, json.toString());
		}

		private String playerJson(ServerPlayer player) {
			PlayerData data = mod.getPlayerDataManager().get(player);
			ServerLevel level = player.level();
			long blocks = 0;
			for (Block block : BuiltInRegistries.BLOCK) {
				blocks += player.getStats().getValue(Stats.BLOCK_MINED, block);
			}
			String biome = level.getBiome(player.blockPosition()).unwrapKey()
				.map(key -> key.identifier().toString()).orElse("unknown");
			StringBuilder json = new StringBuilder("{");
			json.append("\"uuid\":").append(quote(player.getUUID().toString())).append(',')
				.append("\"name\":").append(quote(player.getGameProfile().name())).append(',')
				.append("\"displayName\":").append(quote(player.getDisplayName().getString())).append(',')
				.append("\"health\":").append(String.format(java.util.Locale.ROOT, "%.1f", player.getHealth())).append(',')
				.append("\"maxHealth\":").append(String.format(java.util.Locale.ROOT, "%.1f", player.getMaxHealth())).append(',')
				.append("\"foodLevel\":").append(player.getFoodData().getFoodLevel()).append(',')
				.append("\"saturation\":").append(String.format(java.util.Locale.ROOT, "%.1f", player.getFoodData().getSaturationLevel())).append(',')
				.append("\"level\":").append(player.experienceLevel).append(',')
				.append("\"expProgress\":").append(String.format(java.util.Locale.ROOT, "%.2f", player.experienceProgress)).append(',')
				.append("\"gameMode\":").append(quote(player.gameMode().getName())).append(',')
				.append("\"world\":").append(quote(level.dimension().identifier().toString())).append(',')
				.append("\"ping\":").append(player.connection.latency()).append(',')
				.append("\"x\":").append(String.format(java.util.Locale.ROOT, "%.1f", player.getX())).append(',')
				.append("\"y\":").append(String.format(java.util.Locale.ROOT, "%.1f", player.getY())).append(',')
				.append("\"z\":").append(String.format(java.util.Locale.ROOT, "%.1f", player.getZ())).append(',')
				.append("\"biome\":").append(quote(biome)).append(',')
				.append("\"totalPointsEarned\":").append(String.format(java.util.Locale.ROOT, "%.2f", data.getTotalPointsEarned())).append(',')
				.append("\"totalDamageDealt\":").append(String.format(java.util.Locale.ROOT, "%.1f", data.getTotalDamageDealt())).append(',')
				.append("\"autoHeal\":").append(data.isAutoHeal()).append(',')
				.append("\"autoFix\":").append(data.isAutoFix()).append(',')
				.append("\"chainEnabled\":").append(data.isChainEnabled()).append(',')
				.append("\"harvestEnabled\":").append(data.isHarvestEnabled()).append(',')
				.append("\"maxChainBlocks\":").append(data.getMaxChainBlocks()).append(',')
				.append("\"playTime\":").append(player.getStats().getValue(Stats.CUSTOM, Stats.PLAY_TIME) / 20).append(',')
				.append("\"walkDistance\":").append(String.format(java.util.Locale.ROOT, "%.1f", player.getStats().getValue(Stats.CUSTOM, Stats.WALK_ONE_CM) / 100.0)).append(',')
				.append("\"jumps\":").append(player.getStats().getValue(Stats.CUSTOM, Stats.JUMP)).append(',')
				.append("\"mobKills\":").append(player.getStats().getValue(Stats.CUSTOM, Stats.MOB_KILLS)).append(',')
				.append("\"deaths\":").append(player.getStats().getValue(Stats.CUSTOM, Stats.DEATHS)).append(',')
				.append("\"playerKills\":").append(player.getStats().getValue(Stats.CUSTOM, Stats.PLAYER_KILLS)).append(',')
				.append("\"blocksBroken\":").append(blocks);
			json.append('}');
			return json.toString();
		}
	}

	private final class StatusHandler implements HttpHandler {
		@Override
		public void handle(HttpExchange exchange) throws IOException {
			if (!"GET".equalsIgnoreCase(exchange.getRequestMethod())) {
				errorResponse(exchange, 405, "Method not allowed");
				return;
			}
			MinecraftServer minecraftServer = mod.server();
			if (minecraftServer == null) {
				errorResponse(exchange, 503, "Server not ready");
				return;
			}
			Runtime runtime = Runtime.getRuntime();
			long usedMemory = (runtime.totalMemory() - runtime.freeMemory()) / (1024 * 1024);
			long totalMemory = runtime.totalMemory() / (1024 * 1024);
			int worlds = 0;
			for (ServerLevel ignored : minecraftServer.getAllLevels()) {
				worlds++;
			}
			StringBuilder json = new StringBuilder("{");
			json.append("\"server\":").append(quote("Funstart")).append(',')
				.append("\"version\":").append(quote(minecraftServer.getServerVersion())).append(',')
				.append("\"bukkitVersion\":").append(quote("Fabric 26.3")).append(',')
				.append("\"onlinePlayers\":").append(minecraftServer.getPlayerList().getPlayers().size()).append(',')
				.append("\"maxPlayers\":").append(minecraftServer.getPlayerList().getMaxPlayers()).append(',')
				.append("\"motd\":").append(quote(minecraftServer.getMotd())).append(',')
				.append("\"tps1m\":").append(String.format(java.util.Locale.ROOT, "%.2f", tpsWindow(60))).append(',')
				.append("\"tps5m\":").append(String.format(java.util.Locale.ROOT, "%.2f", tpsWindow(300))).append(',')
				.append("\"tps15m\":").append(String.format(java.util.Locale.ROOT, "%.2f", tpsWindow(900))).append(',')
				.append("\"usedMemory\":").append(usedMemory).append(',')
				.append("\"totalMemory\":").append(totalMemory).append(',')
				.append("\"worlds\":").append(worlds).append(',')
				.append("\"gameVersion\":").append(quote(minecraftServer.getServerVersion()));
			json.append('}');
			jsonResponse(exchange, json.toString());
		}
	}
}
