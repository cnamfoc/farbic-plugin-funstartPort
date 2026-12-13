package moe.hinakusoft.funstart;

import moe.hinakusoft.funstart.listener.ChainListener;
import moe.hinakusoft.funstart.custom.CustomItemManager;
import moe.hinakusoft.funstart.custom.FSTFood;
import moe.hinakusoft.funstart.custom.handler.CandyFood;
import moe.hinakusoft.funstart.custom.handler.DefaultFood;
import moe.hinakusoft.funstart.custom.handler.MeatStewFood;
import moe.hinakusoft.funstart.listener.ChatListener;
import moe.hinakusoft.funstart.listener.ClaimListener;
import moe.hinakusoft.funstart.listener.CustomEnchantListener;
import moe.hinakusoft.funstart.listener.MarketGui;
import moe.hinakusoft.funstart.listener.PanelGui;
import moe.hinakusoft.funstart.listener.PrankGui;
import moe.hinakusoft.funstart.listener.HarvestListener;
import moe.hinakusoft.funstart.listener.PlayerListener;
import moe.hinakusoft.funstart.listener.ProtectionListener;
import moe.hinakusoft.funstart.manager.ClaimManager;
import moe.hinakusoft.funstart.manager.ClaimParticleManager;
import moe.hinakusoft.funstart.manager.FSTActionBar;
import moe.hinakusoft.funstart.manager.FeatureConfig;
import moe.hinakusoft.funstart.manager.MarketManager;
import moe.hinakusoft.funstart.manager.PlayerDataManager;
import moe.hinakusoft.funstart.manager.RankManager;
import moe.hinakusoft.funstart.manager.RestApiServer;
import moe.hinakusoft.funstart.manager.RewardBagManager;
import moe.hinakusoft.funstart.manager.ServerSettings;
import moe.hinakusoft.funstart.manager.ShikiMessages;
import moe.hinakusoft.funstart.manager.TpaManager;
import moe.hinakusoft.funstart.manager.WarpManager;
import moe.hinakusoft.funstart.util.Text;
import moe.hinakusoft.funstart.util.TickScheduler;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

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
	private MarketManager marketManager;
	private RewardBagManager rewardBagManager;
	private TpaManager tpaManager;
	private WarpManager warpManager;
	private ClaimManager claimManager;
	private ClaimParticleManager claimParticleManager;
	private CustomItemManager customItemManager;
	private FSTFood fstFood;
	private RestApiServer restApiServer;

	private final Map<UUID, PendingChatAction> pendingChatActions = new ConcurrentHashMap<>();
	private final Map<UUID, PendingWarp> pendingWarps = new ConcurrentHashMap<>();

	public static FunstartMod getInstance() {
		return instance;
	}

	@Override
	public void onInitialize() {
		instance = this;
		baseDirectory = FabricLoader.getInstance().getConfigDir().resolve(MOD_ID);
		try {
			Files.createDirectories(baseDirectory);
			Files.createDirectories(dataDirectory());
		} catch (IOException e) {
			LOGGER.error("Failed to create data directory {}", baseDirectory, e);
		}

		featureConfig = new FeatureConfig(baseDirectory);
		serverSettings = new ServerSettings(baseDirectory);
		shikiMessages = new ShikiMessages(baseDirectory);
		playerDataManager = new PlayerDataManager(dataDirectory());
		rankManager = new RankManager(baseDirectory);
		actionBar = new FSTActionBar();
		marketManager = new MarketManager(dataDirectory());
		rewardBagManager = new RewardBagManager(dataDirectory());
		tpaManager = new TpaManager();
		warpManager = new WarpManager(dataDirectory());
		claimManager = new ClaimManager(dataDirectory());
		claimParticleManager = new ClaimParticleManager();

		customItemManager = new CustomItemManager();
		fstFood = new FSTFood();
		fstFood.setDefaultHandler(new DefaultFood());
		fstFood.registerHandler(new CandyFood());
		fstFood.registerHandler(new MeatStewFood());
		customItemManager.register(fstFood);
		moe.hinakusoft.funstart.api.FunstartAPI.init(this);

		ServerLifecycleEvents.SERVER_STARTING.register(this::onServerStarting);
		ServerLifecycleEvents.SERVER_STOPPING.register(this::onServerStopping);
		ServerTickEvents.END_SERVER_TICK.register(TickScheduler::tick);
		ServerPlayConnectionEvents.JOIN.register((handler, sender, srv) -> PlayerListener.onJoin(handler.getPlayer()));
		ServerPlayConnectionEvents.DISCONNECT.register((handler, srv) -> onDisconnect(handler.getPlayer()));
		PanelGui.registerEvents();
		FSTFood.registerEvents();
		ClaimListener.registerEvents();
		ProtectionListener.registerEvents();
		ChainListener.registerEvents();
		HarvestListener.registerEvents();
		PlayerListener.registerEvents();
		CustomEnchantListener.registerEvents();
		ChatListener.registerEvents();
		CommandRegistry.register();

		LOGGER.info("Funstart initialized (target Minecraft 26.3)");
	}

	private void onServerStarting(MinecraftServer minecraftServer) {
		server = minecraftServer;
		TickScheduler.bind(minecraftServer);
		actionBar.start();
		warpManager.startCleanup();
		claimParticleManager.start();
		customItemManager.start();
		TickScheduler.runTimer(6000L, marketManager::tickRestocks);
		ClaimListener.startTasks();
		PlayerListener.startTasks();
		CustomEnchantListener.startTasks();
		PrankGui.startTasks();
		try {
			restApiServer = new RestApiServer(this, 29966);
			restApiServer.start();
		} catch (Exception e) {
			LOGGER.warn("Unable to start REST API", e);
		}
	}

	private void onServerStopping(MinecraftServer minecraftServer) {
		if (restApiServer != null) {
			restApiServer.stop();
			restApiServer = null;
		}
		playerDataManager.saveAll();
		rankManager.saveAll();
		claimManager.save();
		actionBar.clear();
		pendingChatActions.clear();
		pendingWarps.clear();
		TickScheduler.shutdown();
		server = null;
	}

	private void onDisconnect(ServerPlayer player) {
		PlayerListener.onDisconnect(player);
		removePendingChatAction(player.getUUID());
		pendingWarps.remove(player.getUUID());
		ClaimListener.onQuit(player.getUUID());
		MarketGui.cleanup(player.getUUID());
		PrankGui.cleanup(player.getUUID());
		UUID uuid = player.getUUID();
		for (TpaManager.TpaRequest request : tpaManager.onQuit(player)) {
			UUID other = request.getRequester().equals(uuid) ? request.getTarget() : request.getRequester();
			PendingChatAction action = peekPendingChatAction(other);
			if (action != null && action.type == PendingChatType.TPA_RESPONSE
				&& action.data instanceof TpaResponseData response
				&& (response.requester().equals(uuid) || other.equals(uuid))) {
				removePendingChatAction(other);
			}
			ServerPlayer counterpart = server == null ? null : server.getPlayerList().getPlayer(other);
			if (counterpart != null) {
				counterpart.sendSystemMessage(Text.legacy("\u00a7e[Funstart] \u00a7b" + player.getGameProfile().name() + " \u00a7c\u5df2\u79bb\u7ebf, \u8bf7\u6c42\u5df2\u53d6\u6d88"));
			}
		}
	}

	public void addPendingChatAction(UUID uuid, PendingChatType type, Object data) {
		addPendingChatAction(uuid, type, data, 1200L);
	}

	public void addPendingChatAction(UUID uuid, PendingChatType type, Object data, long timeoutTicks) {
		PendingChatAction existing = pendingChatActions.remove(uuid);
		if (existing != null && existing.timeoutTaskId >= 0) {
			TickScheduler.cancel(existing.timeoutTaskId);
		}
		int taskId = TickScheduler.runLater(timeoutTicks, () -> timeout(uuid));
		pendingChatActions.put(uuid, new PendingChatAction(type, data, taskId));
	}

	public PendingChatAction removePendingChatAction(UUID uuid) {
		PendingChatAction action = pendingChatActions.remove(uuid);
		if (action != null && action.timeoutTaskId >= 0) {
			TickScheduler.cancel(action.timeoutTaskId);
		}
		return action;
	}

	public PendingChatAction removePendingChatAction(UUID uuid, PendingChatType type) {
		PendingChatAction action = pendingChatActions.get(uuid);
		if (action == null || action.type != type) {
			return null;
		}
		return removePendingChatAction(uuid);
	}

	public PendingChatAction peekPendingChatAction(UUID uuid) {
		return pendingChatActions.get(uuid);
	}

	private void timeout(UUID uuid) {
		PendingChatAction action = pendingChatActions.remove(uuid);
		if (action == null) {
			return;
		}
		MinecraftServer minecraftServer = server;
		if (minecraftServer == null) {
			return;
		}
		ServerPlayer player = minecraftServer.getPlayerList().getPlayer(uuid);
		if (action.type == PendingChatType.TPA_RESPONSE && action.data instanceof TpaResponseData response) {
			tpaManager.removeRequest(response.requester());
			ServerPlayer requester = minecraftServer.getPlayerList().getPlayer(response.requester());
			if (requester != null) {
				requester.sendSystemMessage(Text.legacy("\u00a7e[Funstart] \u00a7c\u4f20\u9001\u8bf7\u6c42\u5df2\u8d85\u65f6"));
			}
			if (player != null) {
				player.sendSystemMessage(Text.legacy("\u00a7e[Funstart] \u00a7c\u4f20\u9001\u8bf7\u6c42\u5df2\u8d85\u65f6"));
			}
			return;
		}
		if (player != null) {
			player.sendSystemMessage(Text.legacy("\u00a7c" + action.type.label() + " \u5df2\u8d85\u65f6"));
		}
	}

	public void startWarpCreation(ServerPlayer player) {
		pendingWarps.put(player.getUUID(), new PendingWarp(player.level(), player.position()));
		addPendingChatAction(player.getUUID(), PendingChatType.ADD_WARP, null);
		player.sendSystemMessage(Text.legacy("\u00a7a\u8bf7\u8f93\u5165\u4f20\u9001\u70b9\u540d\u79f0 (1-20\u5b57):"));
		player.sendSystemMessage(Text.legacy("\u00a77\u79fb\u52a85\u683c\u8ddd\u79bb\u53ef\u53d6\u6d88"));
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

	public MarketManager getMarketManager() {
		return marketManager;
	}

	public RewardBagManager getRewardBagManager() {
		return rewardBagManager;
	}

	public org.slf4j.Logger getLogger() {
		return LOGGER;
	}

	public TpaManager getTpaManager() {
		return tpaManager;
	}

	public WarpManager getWarpManager() {
		return warpManager;
	}

	public ClaimManager getClaimManager() {
		return claimManager;
	}

	public ClaimParticleManager getClaimParticleManager() {
		return claimParticleManager;
	}

	public FSTFood getFstFood() {
		return fstFood;
	}

	public CustomItemManager getCustomItemManager() {
		return customItemManager;
	}

	public Map<UUID, PendingWarp> getPendingWarps() {
		return pendingWarps;
	}

	public record PendingWarp(ServerLevel level, Vec3 position) {
	}

	public record TpaResponseData(UUID requester, TpaManager.TpaType type) {
	}

	public enum PendingChatType {
		ADD_WARP("\u540d\u79f0\u8f93\u5165"),
		ALL_FIX_CONFIRM("\u5168\u90e8\u4fee\u590d"),
		BANK_AMOUNT("\u8f6c\u8d26\u91d1\u989d"),
		TPA_RESPONSE("\u4f20\u9001\u8bf7\u6c42"),
		CLAIM_POSITION("\u5708\u5730\u5750\u6807"),
		ADD_TRUSTED("\u6dfb\u52a0\u4fe1\u4efb\u4eba"),
		ENCHANT_CONFIRM("\u9644\u9b54\u786e\u8ba4"),
		DISENCHANT_CONFIRM("\u9a71\u9b54\u786e\u8ba4"),
		DATA_EDIT_CONFIRM("\u6570\u636e\u4fee\u6539"),
		NBT_EDIT_CONFIRM("NBT\u4fee\u6539"),
		NBT_ADD_KEY("NBT\u6807\u7b7e\u6dfb\u52a0(\u952e\u540d)"),
		NBT_ADD_VALUE("NBT\u6807\u7b7e\u6dfb\u52a0(\u503c)"),
		MARKET_LIST_QTY("\u4e0a\u67b6\u6570\u91cf\u8f93\u5165"),
		MARKET_LIST_PRICE("\u4e0a\u67b6\u4ef7\u683c\u8f93\u5165"),
		MARKET_LIST_DURATION("\u4e0a\u67b6\u65f6\u957f\u8f93\u5165"),
		MARKET_BUY_QTY("\u8d2d\u4e70\u6570\u91cf\u8f93\u5165"),
		ADMIN_SPAWN_RADIUS_X("\u51fa\u751f\u70b9X\u534a\u5f84\u8f93\u5165"),
		ADMIN_SPAWN_RADIUS_Z("\u51fa\u751f\u70b9Z\u534a\u5f84\u8f93\u5165");

		private final String label;

		PendingChatType(String label) {
			this.label = label;
		}

		public String label() {
			return label;
		}
	}

	public static final class PendingChatAction {
		public final PendingChatType type;
		public final Object data;
		public final int timeoutTaskId;

		private PendingChatAction(PendingChatType type, Object data, int timeoutTaskId) {
			this.type = type;
			this.data = data;
			this.timeoutTaskId = timeoutTaskId;
		}
	}
}
