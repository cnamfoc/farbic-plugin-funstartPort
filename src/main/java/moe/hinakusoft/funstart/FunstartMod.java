package moe.hinakusoft.funstart;

import moe.hinakusoft.funstart.listener.PlayerListener;
import moe.hinakusoft.funstart.manager.FSTActionBar;
import moe.hinakusoft.funstart.manager.FeatureConfig;
import moe.hinakusoft.funstart.manager.PlayerDataManager;
import moe.hinakusoft.funstart.manager.RankManager;
import moe.hinakusoft.funstart.manager.ServerSettings;
import moe.hinakusoft.funstart.manager.ShikiMessages;
import moe.hinakusoft.funstart.util.TickScheduler;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.server.MinecraftServer;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

public class FunstartMod implements ModInitializer {
	public static final String MOD_ID = "funstart";
	public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

	private static FunstartMod instance;

	private Path baseDirectory;
	private MinecraftServer server;
	private FeatureConfig featureConfig;
	private ServerSettings serverSettings;
	private ShikiMessages shikiMessages;
	private PlayerDataManager playerDataManager;
	private RankManager rankManager;
	private FSTActionBar actionBar;

	public static FunstartMod getInstance() {
		return instance;
	}

	@Override
	public void onInitialize() {
		instance = this;
		baseDirectory = FabricLoader.getInstance().getConfigDir().resolve(MOD_ID);
		try {
			Files.createDirectories(baseDirectory);
		} catch (IOException e) {
			LOGGER.error("Failed to create data directory {}", baseDirectory, e);
		}

		featureConfig = new FeatureConfig(baseDirectory);
		serverSettings = new ServerSettings(baseDirectory);
		shikiMessages = new ShikiMessages(baseDirectory);
		playerDataManager = new PlayerDataManager(baseDirectory);
		rankManager = new RankManager(baseDirectory);
		actionBar = new FSTActionBar();

		ServerLifecycleEvents.SERVER_STARTING.register(this::onServerStarting);
		ServerLifecycleEvents.SERVER_STOPPING.register(this::onServerStopping);
		ServerTickEvents.END_SERVER_TICK.register(TickScheduler::tick);
		ServerPlayConnectionEvents.JOIN.register((handler, sender, srv) -> PlayerListener.onJoin(handler.getPlayer()));
		ServerPlayConnectionEvents.DISCONNECT.register((handler, srv) -> PlayerListener.onDisconnect(handler.getPlayer()));
		PlayerListener.registerEvents();

		LOGGER.info("Funstart initialized (target Minecraft 26.3)");
	}

	private void onServerStarting(MinecraftServer minecraftServer) {
		server = minecraftServer;
		TickScheduler.bind(minecraftServer);
		actionBar.start();
		PlayerListener.startTasks();
	}

	private void onServerStopping(MinecraftServer minecraftServer) {
		playerDataManager.saveAll();
		rankManager.saveAll();
		actionBar.clear();
		TickScheduler.shutdown();
		server = null;
	}

	public MinecraftServer server() {
		return server;
	}

	public Path baseDirectory() {
		return baseDirectory;
	}

	public Path dataDirectory() {
		return baseDirectory.resolve("data");
	}

	public FeatureConfig getFeatureConfig() {
		return featureConfig;
	}

	public ServerSettings getServerSettings() {
		return serverSettings;
	}

	public ShikiMessages getShikiMessages() {
		return shikiMessages;
	}

	public PlayerDataManager getPlayerDataManager() {
		return playerDataManager;
	}

	public RankManager getRankManager() {
		return rankManager;
	}

	public FSTActionBar getActionBar() {
		return actionBar;
	}
}
