package moe.hinakusoft.funstart.listener;

import moe.hinakusoft.funstart.FunstartMod;
import moe.hinakusoft.funstart.manager.DailyTaskManager;
import moe.hinakusoft.funstart.manager.OrePointConfig;
import moe.hinakusoft.funstart.model.CustomEnchantment;
import moe.hinakusoft.funstart.util.CustomEnchants;
import moe.hinakusoft.funstart.model.PlayerData;
import moe.hinakusoft.funstart.util.Text;
import moe.hinakusoft.funstart.util.TickScheduler;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.event.player.PlayerBlockBreakEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.stats.Stats;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.projectile.arrow.AbstractArrow;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ThreadLocalRandom;

public final class PlayerListener {
	private static final double DAMAGE_THRESHOLD = 15.0;
	private static final long ONLINE_POINT_INTERVAL = 60_000L;
	private static final long ACTION_TICK_INTERVAL = 100L;
	private static final Map<UUID, Session> SESSIONS = new ConcurrentHashMap<>();
	private static final Map<UUID, Integer> LAST_LEVELS = new ConcurrentHashMap<>();
	private static final Map<UUID, StatBaseline> STAT_BASELINES = new ConcurrentHashMap<>();
	private static boolean started;

	private PlayerListener() {
	}

	public static void registerEvents() {
		ServerLivingEntityEvents.AFTER_DEATH.register(PlayerListener::afterDeath);
		ServerLivingEntityEvents.AFTER_DAMAGE.register(PlayerListener::afterDamage);
		PlayerBlockBreakEvents.BEFORE.register(PlayerListener::beforeBlockBreak);
	}

	public static void startTasks() {
		if (started) {
			return;
		}
		started = true;
		TickScheduler.runTimer(ACTION_TICK_INTERVAL, PlayerListener::actionTick);
		TickScheduler.runTimer(20L, PlayerListener::fastTick);
		startCleanupTask();
	}

	public static void onJoin(ServerPlayer player) {
		FunstartMod mod = FunstartMod.getInstance();
		PlayerData data = mod.getPlayerDataManager().get(player);
		mod.getRankManager().updateTeam(player);
		player.sendSystemMessage(Text.legacy("\u00a7e[Funstart] \u00a7a\u6b22\u8fce\u56de\u6765! \u4f60\u7684\u70b9\u6570: \u00a7b" + PlayerData.fmt(data.getPoints())));
		player.sendSystemMessage(Text.legacy("\u00a77\u53f3\u952e\u9762\u677f\u949f\u6253\u5f00\u529f\u80fd\u9762\u677f, \u8f93\u5165 \u00a7e/fstget \u00a77\u83b7\u53d6\u9762\u677f\u949f"));

		if (!data.hasPanelClock()) {
			boolean hasSlot = false;
			var inventory = player.getInventory();
			for (int i = 0; i < 36; i++) {
				if (inventory.getItem(i).isEmpty()) {
					hasSlot = true;
					break;
				}
			}
			if (hasSlot) {
				inventory.add(PanelGui.createPanelClock());
				data.setHasPanelClock(true);
				mod.getPlayerDataManager().save(player);
				player.sendSystemMessage(Text.legacy("\u00a7e[Funstart] \u00a7a\u5df2\u53d1\u653e\u9762\u677f\u949f, \u53f3\u952e\u6253\u5f00\u529f\u80fd\u9762\u677f"));
			} else {
				player.sendSystemMessage(Text.legacy("\u00a7e[Funstart] \u00a7c\u80cc\u5305\u5df2\u6ee1, \u4e0b\u6b21\u8fdb\u670d\u518d\u7ed9\u4f60~"));
			}
		}

		SESSIONS.put(player.getUUID(), new Session(System.currentTimeMillis(), player.position()));
		LAST_LEVELS.put(player.getUUID(), player.experienceLevel);
		STAT_BASELINES.put(player.getUUID(), currentStats(player));
	}

	public static void onDisconnect(ServerPlayer player) {
		FunstartMod.getInstance().getPlayerDataManager().save(player);
		SESSIONS.remove(player.getUUID());
		LAST_LEVELS.remove(player.getUUID());
		STAT_BASELINES.remove(player.getUUID());
	}

	private static void afterDeath(LivingEntity entity, DamageSource source) {
		FunstartMod mod = FunstartMod.getInstance();
		if (entity instanceof ServerPlayer victim) {
			PlayerData data = mod.getPlayerDataManager().get(victim);
			Vec3 pos = victim.position();
			data.setLastDeathLocation(victim.level().dimension().identifier() + ","
				+ pos.x + "," + pos.y + "," + pos.z + ","
				+ victim.getYRot() + "," + victim.getXRot());
			mod.getPlayerDataManager().save(victim);
		}
		if (source.getEntity() instanceof ServerPlayer killer) {
			PlayerData data = mod.getPlayerDataManager().get(killer);
			if (entity instanceof ServerPlayer) {
				data.addPoints(5);
				mod.getActionBar().add(killer, "\u00a7e\u51fb\u6740\u73a9\u5bb6 +5\u70b9\u6570");
			} else {
				int points = ThreadLocalRandom.current().nextInt(1, 4);
				data.addPoints(points);
				DailyTaskManager.incrementTask(data, 1, 1);
				mod.getActionBar().add(killer, "\u00a7e\u51fb\u6740\u751f\u7269 +" + points + "\u70b9\u6570");
			}
		}
	}

	private static void afterDamage(LivingEntity entity, DamageSource source, float baseDamage, float damageTaken, boolean blocked) {
		if (blocked || damageTaken <= 0) {
			return;
		}
		if (!(source.getEntity() instanceof ServerPlayer attacker)) {
			return;
		}
		PlayerData data = FunstartMod.getInstance().getPlayerDataManager().get(attacker);
		data.addDamage(damageTaken);
		if (data.getTotalDamageDealt() >= DAMAGE_THRESHOLD) {
			data.setTotalDamageDealt(data.getTotalDamageDealt() - DAMAGE_THRESHOLD);
			data.addPoints(1);
			FunstartMod.getInstance().getActionBar().add(attacker, "\u00a7e\u4f24\u5bb3 +1\u70b9\u6570");
		}
	}

	private static boolean beforeBlockBreak(Level level, net.minecraft.world.entity.player.Player rawPlayer, BlockPos pos,
											BlockState state, BlockEntity blockEntity) {
		if (!(rawPlayer instanceof ServerPlayer player)) {
			return true;
		}
		if (!(level instanceof ServerLevel serverLevel)) {
			return true;
		}
		FunstartMod mod = FunstartMod.getInstance();
		PlayerData data = mod.getPlayerDataManager().get(player);
		DailyTaskManager.incrementTask(data, 0, 1);
		if (!OrePointConfig.isOre(state.getBlock())) {
			return true;
		}
		ItemStack tool = player.getMainHandItem();
		MinecraftServer server = mod.server();
		if (server == null) {
			return true;
		}
		var enchantments = server.registryAccess().lookupOrThrow(Registries.ENCHANTMENT);
		if (EnchantmentHelper.getItemEnchantmentLevel(enchantments.getOrThrow(Enchantments.SILK_TOUCH), tool) > 0) {
			return true;
		}
		int fortune = EnchantmentHelper.getItemEnchantmentLevel(enchantments.getOrThrow(Enchantments.FORTUNE), tool);
		double points = OrePointConfig.getBasePoints(state.getBlock()) * OrePointConfig.getFortuneMultiplier(fortune);
		if (points > 0) {
			data.addPoints(points);
			player.sendSystemMessage(Text.legacy("\u00a7e[Funstart] \u00a7a\u6316\u77ff\u83b7\u5f97 \u00a7e+" + PlayerData.fmt(points) + " \u00a7a\u70b9"));
		}
		int miner = CustomEnchants.getHighestLevel(player, CustomEnchantment.MINER_AGILITY);
		if (miner > 0 && net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(tool.getItem()).getPath().contains("pickaxe")
			&& ThreadLocalRandom.current().nextInt(100) < Math.min(miner * 8, 80)) {
			var drops = net.minecraft.world.level.block.Block.getDrops(state, serverLevel, pos, blockEntity, player, tool);
			for (ItemStack drop : drops) {
				net.minecraft.world.entity.item.ItemEntity entity = new net.minecraft.world.entity.item.ItemEntity(serverLevel,
					pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, drop.copy());
				serverLevel.addFreshEntity(entity);
			}
			tool.hurtAndBreak(1, serverLevel, player, stack -> {
			});
			mod.getActionBar().add(player, "\u00a75[\u77ff\u5de5\u4e4b\u654f] \u00a7a\u53cc\u500d\u89e6\u53d1!");
		}
		return true;
	}

	private static void actionTick() {
		MinecraftServer server = FunstartMod.getInstance().server();
		if (server == null) {
			return;
		}
		long now = System.currentTimeMillis();
		for (ServerPlayer player : server.getPlayerList().getPlayers()) {
			PlayerData data = FunstartMod.getInstance().getPlayerDataManager().get(player);
			Session session = SESSIONS.computeIfAbsent(player.getUUID(), ignored -> new Session(now, player.position()));
			if (now - session.lastOnlinePointTime >= ONLINE_POINT_INTERVAL) {
				session.lastOnlinePointTime = now;
				int earned = 3 + ThreadLocalRandom.current().nextInt(3);
				data.addPoints(earned);
				FunstartMod.getInstance().getActionBar().add(player, "\u00a7e\u5728\u7ebf +" + earned + "\u70b9\u6570");
			}

			Vec3 current = player.position();
			if (session.lastPosition != null) {
				double distance = session.lastPosition.distanceTo(current);
				if (distance > 0 && distance < 1000.0) {
					session.distanceSinceLastPoint += distance;
					if (session.distanceSinceLastPoint >= 1000.0) {
						int earned = (int) (session.distanceSinceLastPoint / 1000.0);
						session.distanceSinceLastPoint -= earned * 1000.0;
						earned *= 4 + ThreadLocalRandom.current().nextInt(8);
						data.addPoints(earned);
						FunstartMod.getInstance().getActionBar().add(player, "\u00a7e\u79fb\u52a8 +" + earned + "\u70b9\u6570");
					}
				}
			}
			session.lastPosition = current;
			FunstartMod.PendingWarp pendingWarp = FunstartMod.getInstance().getPendingWarps().get(player.getUUID());
			if (pendingWarp != null && pendingWarp.level() == player.level()
				&& pendingWarp.position().distanceToSqr(current) >= 25.0) {
				FunstartMod.getInstance().getPendingWarps().remove(player.getUUID());
				if (FunstartMod.getInstance().removePendingChatAction(player.getUUID(),
					FunstartMod.PendingChatType.ADD_WARP) != null) {
					player.sendSystemMessage(Text.legacy("\u00a7c\u5df2\u53d6\u6d88\u521b\u5efa\u4f20\u9001\u70b9 (\u79fb\u52a8\u8ddd\u79bb\u8fc7\u8fdc)"));
				}
			}
			autoFix(player, data, now);
		}
	}

	private static void autoFix(ServerPlayer player, PlayerData data, long now) {
		if (!data.isAutoFix() || now - data.getLastAutoFixTime() < 5000L) {
			return;
		}
		var inventory = player.getInventory();
		double totalCost = 0.0;
		int count = 0;
		for (int i = 0; i < inventory.getContainerSize(); i++) {
			ItemStack stack = inventory.getItem(i);
			if (stack.isEmpty() || !stack.isDamageableItem()) {
				continue;
			}
			int max = stack.getMaxDamage();
			if (max <= 0) {
				continue;
			}
			int current = max - stack.getDamageValue();
			if ((double) current / max >= 0.2) {
				continue;
			}
			totalCost += (double) (max - current) / 50.0;
			count++;
		}
		if (count == 0 || data.getPoints() < totalCost) {
			return;
		}
		data.deductPoints(totalCost);
		data.setLastAutoFixTime(now);
		for (int i = 0; i < inventory.getContainerSize(); i++) {
			ItemStack stack = inventory.getItem(i);
			if (stack.isEmpty() || !stack.isDamageableItem()) {
				continue;
			}
			int max = stack.getMaxDamage();
			if (max <= 0) {
				continue;
			}
			int current = max - stack.getDamageValue();
			if ((double) current / max >= 0.2) {
				continue;
			}
			ItemStack repaired = stack.copy();
			repaired.setDamageValue(0);
			inventory.setItem(i, repaired);
		}
		player.containerMenu.broadcastChanges();
		player.sendSystemMessage(Text.legacy("\u00a7e[Funstart] \u00a7a\u81ea\u52a8\u4fee\u590d \u00a7b" + count + " \u00a7a\u4e2a\u7269\u54c1 (\u8010\u4e45\u4f4e\u4e8e20%), \u6d88\u8017 \u00a7e"
			+ PlayerData.fmt(totalCost) + " \u00a7a\u70b9\u6570, \u5269\u4f59 \u00a7e" + PlayerData.fmt(data.getPoints()) + " \u00a7a\u70b9\u6570"));
	}

	private static void fastTick() {
		MinecraftServer server = FunstartMod.getInstance().server();
		if (server == null) {
			return;
		}
		for (ServerPlayer player : server.getPlayerList().getPlayers()) {
			checkLevel(player);
			checkStats(player);
		}
	}

	private static void checkLevel(ServerPlayer player) {
		UUID uuid = player.getUUID();
		Integer old = LAST_LEVELS.put(uuid, player.experienceLevel);
		if (old == null || player.experienceLevel <= old) {
			return;
		}
		int gained = player.experienceLevel - old;
		int points = gained * (2 + ThreadLocalRandom.current().nextInt(4));
		FunstartMod.getInstance().getPlayerDataManager().get(player).addPoints(points);
		player.sendSystemMessage(Text.legacy("\u00a7e[Funstart] \u00a7a\u5347\u7ea7\u83b7\u5f97 \u00a7e+" + points + " \u00a7a\u70b9"));
	}

	private static void checkStats(ServerPlayer player) {
		StatBaseline old = STAT_BASELINES.get(player.getUUID());
		StatBaseline current = currentStats(player);
		STAT_BASELINES.put(player.getUUID(), current);
		if (old == null) {
			return;
		}
		PlayerData data = FunstartMod.getInstance().getPlayerDataManager().get(player);
		int fish = current.fish - old.fish;
		if (fish > 0) {
			int points = 0;
			for (int i = 0; i < fish; i++) {
				if (ThreadLocalRandom.current().nextInt(3) == 0) {
					points += ThreadLocalRandom.current().nextInt(3);
				}
			}
			if (points > 0) {
				data.addPoints(points);
				player.sendSystemMessage(Text.legacy("\u00a7e[Funstart] \u00a7a\u9493\u9c7c\u83b7\u5f97 \u00a7e+" + points + " \u00a7a\u70b9"));
			}
		}
		int bred = current.bred - old.bred;
		if (bred > 0) {
			int points = 0;
			for (int i = 0; i < bred; i++) {
				points += 1 + ThreadLocalRandom.current().nextInt(2);
			}
			data.addPoints(points);
			player.sendSystemMessage(Text.legacy("\u00a7e[Funstart] \u00a7a\u7e41\u6b96\u52a8\u7269\u83b7\u5f97 \u00a7e+" + points + " \u00a7a\u70b9"));
		}
		int traded = current.traded - old.traded;
		if (traded > 0) {
			int points = 0;
			for (int i = 0; i < traded; i++) {
				points += ThreadLocalRandom.current().nextInt(2);
			}
			if (points > 0) {
				data.addPoints(points);
				player.sendSystemMessage(Text.legacy("\u00a7e[Funstart] \u00a7a\u4ea4\u6613\u83b7\u5f97 \u00a7e+" + points + " \u00a7a\u70b9"));
			}
		}
	}

	private static StatBaseline currentStats(ServerPlayer player) {
		return new StatBaseline(
			player.getStats().getValue(Stats.CUSTOM, Stats.FISH_CAUGHT),
			player.getStats().getValue(Stats.CUSTOM, Stats.ANIMALS_BRED),
			player.getStats().getValue(Stats.CUSTOM, Stats.TRADED_WITH_VILLAGER)
		);
	}

	private static void startCleanupTask() {
		TickScheduler.runTimer(6000L, () -> {
			MinecraftServer server = FunstartMod.getInstance().server();
			if (server == null) {
				return;
			}
			TickScheduler.runLater(4800L, () -> broadcast("\u00a7e[\u626b\u5730\u673a\u5668\u4eba] \u00a7a60\u79d2\u540e\u5c06\u6e05\u7406\u6389\u843d\u7269"));
			TickScheduler.runLater(5900L, () -> broadcast("\u00a7e[\u626b\u5730\u673a\u5668\u4eba] \u00a7c\u00a7l\u00a7n5\u79d2\u540e\u6e05\u7406\u6389\u843d\u7269!"));
			TickScheduler.runLater(6000L, PlayerListener::cleanup);
		});
	}

	private static void cleanup() {
		MinecraftServer server = FunstartMod.getInstance().server();
		if (server == null) {
			return;
		}
		int count = 0;
		int arrowCount = 0;
		for (ServerLevel level : server.getAllLevels()) {
			List<? extends ItemEntity> items = level.getEntities(EntityTypes.ITEM, entity -> true);
			for (ItemEntity item : items) {
				item.discard();
				count++;
			}
			List<? extends Entity> arrows = level.getEntities(EntityTypes.ARROW,
				entity -> entity.onGround() && entity.tickCount > 600);
			List<? extends Entity> spectralArrows = level.getEntities(EntityTypes.SPECTRAL_ARROW,
				entity -> entity.onGround() && entity.tickCount > 600);
			for (Entity arrow : arrows) {
				arrow.discard();
				arrowCount++;
			}
			for (Entity arrow : spectralArrows) {
				arrow.discard();
				arrowCount++;
			}
		}
		String message = "\u00a7e[\u626b\u5730\u673a\u5668\u4eba] \u00a7a\u5df2\u6e05\u7406 \u00a7e" + count + " \u00a7a\u4e2a\u6389\u843d\u7269";
		if (arrowCount > 0) {
			message += "\u00a77, \u00a7e" + arrowCount + " \u00a77\u652f\u7bad\u77e2";
		}
		broadcast(message);
	}

	private static void broadcast(String message) {
		MinecraftServer server = FunstartMod.getInstance().server();
		if (server != null) {
			server.getPlayerList().broadcastSystemMessage(Text.legacy(message), false);
		}
	}

	private static final class Session {
		private long lastOnlinePointTime;
		private Vec3 lastPosition;
		private double distanceSinceLastPoint;

		private Session(long lastOnlinePointTime, Vec3 lastPosition) {
			this.lastOnlinePointTime = lastOnlinePointTime;
			this.lastPosition = lastPosition;
		}
	}

	private record StatBaseline(int fish, int bred, int traded) {
	}
}
