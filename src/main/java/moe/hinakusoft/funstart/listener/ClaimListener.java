package moe.hinakusoft.funstart.listener;

import moe.hinakusoft.funstart.FunstartMod;
import moe.hinakusoft.funstart.manager.ClaimManager;
import moe.hinakusoft.funstart.model.ClaimRegion;
import moe.hinakusoft.funstart.util.TickScheduler;
import moe.hinakusoft.funstart.util.ItemUtil;
import moe.hinakusoft.funstart.util.Text;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerEntityEvents;
import net.fabricmc.fabric.api.event.player.PlayerBlockBreakEvents;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.fabricmc.fabric.api.event.player.UseEntityCallback;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public final class ClaimListener {
	private static final Map<UUID, ZoneState> ZONES = new ConcurrentHashMap<>();
	private static boolean started;

	private ClaimListener() {
	}

	public static void registerEvents() {
		PlayerBlockBreakEvents.BEFORE.register(ClaimListener::beforeBreak);
		UseBlockCallback.EVENT.register(ClaimListener::useBlock);
		UseEntityCallback.EVENT.register(ClaimListener::useEntity);
		ServerEntityEvents.ALLOW_LOAD.register(ClaimListener::allowLoad);
	}

	public static void startTasks() {
		if (started) {
			return;
		}
		started = true;
		TickScheduler.runTimer(10L, ClaimListener::zoneTick);
	}

	public static void onQuit(UUID uuid) {
		ZONES.remove(uuid);
	}

	private static boolean beforeBreak(Level level, Player rawPlayer, BlockPos pos, BlockState state, BlockEntity blockEntity) {
		if (!(rawPlayer instanceof ServerPlayer player) || !(level instanceof ServerLevel serverLevel)) {
			return true;
		}
		ClaimManager manager = FunstartMod.getInstance().getClaimManager();
		manager.setPendingBreak(player, serverLevel, pos);
		if (ClaimManager.isOp(player)) {
			return true;
		}
		if (manager.isInSpawnProtection(serverLevel, pos)) {
			player.sendSystemMessage(Text.legacy("\u00a7c\u51fa\u751f\u70b9\u4fdd\u62a4\u533a\u5185\u65e0\u6cd5\u7834\u574f\u65b9\u5757"));
			return false;
		}
		ClaimRegion claim = manager.getClaimAt(serverLevel, pos);
		if (claim != null && !claim.getOwner().equals(player.getUUID())
			&& !claim.getTrustedPlayers().contains(player.getUUID())) {
			player.sendSystemMessage(Text.legacy("\u00a7c\u4f60\u6ca1\u6709\u6743\u9650\u5728\u6b64\u533a\u57df\u7834\u574f\u65b9\u5757"));
			return false;
		}
		return true;
	}

	private static InteractionResult useBlock(Player rawPlayer, Level level, net.minecraft.world.InteractionHand hand,
											  net.minecraft.world.phys.BlockHitResult hit) {
		if (!(rawPlayer instanceof ServerPlayer player) || !(level instanceof ServerLevel serverLevel)) {
			return InteractionResult.PASS;
		}
		ClaimManager manager = FunstartMod.getInstance().getClaimManager();
		BlockPos clicked = hit.getBlockPos();
		BlockState clickedState = serverLevel.getBlockState(clicked);
		boolean op = ClaimManager.isOp(player);

		if (!op && (clickedState.is(Blocks.COMPOSTER) || serverLevel.getBlockEntity(clicked) instanceof Container)) {
			ClaimRegion claim = manager.getClaimAt(serverLevel, clicked);
			if (claim != null && !claim.getOwner().equals(player.getUUID())
				&& !claim.getTrustedPlayers().contains(player.getUUID())) {
				player.sendSystemMessage(Text.legacy("\u00a7c\u4f60\u6ca1\u6709\u6743\u9650\u4f7f\u7528\u8be5\u5bb9\u5668/\u88c5\u7f6e"));
				return InteractionResult.FAIL;
			}
		}

		ItemStack held = player.getItemInHand(hand);
		if (!op && held.getItem() instanceof BlockItem) {
			BlockPos adjacent = clicked.relative(hit.getDirection());
			for (BlockPos placement : java.util.List.of(clicked, adjacent)) {
				if (manager.isInSpawnProtection(serverLevel, placement)) {
					player.sendSystemMessage(Text.legacy("\u00a7c\u51fa\u751f\u70b9\u4fdd\u62a4\u533a\u5185\u65e0\u6cd5\u653e\u7f6e\u65b9\u5757"));
					return InteractionResult.FAIL;
				}
				ClaimRegion claim = manager.getClaimAt(serverLevel, placement);
				if (claim != null && !claim.getOwner().equals(player.getUUID())
					&& !claim.getTrustedPlayers().contains(player.getUUID())) {
					player.sendSystemMessage(Text.legacy("\u00a7c\u4f60\u6ca1\u6709\u6743\u9650\u5728\u6b64\u533a\u57df\u653e\u7f6e\u65b9\u5757"));
					return InteractionResult.FAIL;
				}
			}
		}
		return InteractionResult.PASS;
	}

	private static InteractionResult useEntity(Player rawPlayer, Level level, net.minecraft.world.InteractionHand hand,
											   Entity entity, net.minecraft.world.phys.EntityHitResult hit) {
		if (!(rawPlayer instanceof ServerPlayer player) || !(level instanceof ServerLevel serverLevel)) {
			return InteractionResult.PASS;
		}
		if (!(entity instanceof ArmorStand)) {
			return InteractionResult.PASS;
		}
		if (ClaimManager.isOp(player)) {
			return InteractionResult.PASS;
		}
		ClaimRegion claim = FunstartMod.getInstance().getClaimManager().getClaimAt(serverLevel, entity.blockPosition());
		if (claim != null && !claim.getOwner().equals(player.getUUID())
			&& !claim.getTrustedPlayers().contains(player.getUUID())) {
			player.sendSystemMessage(Text.legacy("\u00a7c\u4f60\u6ca1\u6709\u6743\u9650\u4f7f\u7528\u8be5\u76d4\u7532\u67b6"));
			return InteractionResult.FAIL;
		}
		return InteractionResult.PASS;
	}

	private static boolean allowLoad(Entity entity, ServerLevel level, EntitySpawnReason reason, boolean loadedFromDisk) {
		if (!(entity instanceof Mob)) {
			return true;
		}
		if (reason == EntitySpawnReason.LOAD || reason == EntitySpawnReason.DIMENSION_TRAVEL) {
			return true;
		}
		return !FunstartMod.getInstance().getClaimManager().isInSpawnProtection(level, entity.blockPosition());
	}

	private static void zoneTick() {
		MinecraftServer server = FunstartMod.getInstance().server();
		if (server == null) {
			return;
		}
		ClaimManager manager = FunstartMod.getInstance().getClaimManager();
		for (ServerPlayer player : server.getPlayerList().getPlayers()) {
			ServerLevel level = player.level();
			boolean inSpawn = manager.isInSpawnProtection(level, player.blockPosition());
			ClaimRegion claim = manager.getClaimAt(level, player.blockPosition());
			UUID owner = claim == null ? null : claim.getOwner();
			ZoneState current = new ZoneState(level.dimension().identifier().toString(), inSpawn, owner);
			ZoneState previous = ZONES.put(player.getUUID(), current);
			if (previous == null) {
				continue;
			}
			if (current.inSpawn() && !previous.inSpawn()) {
				player.sendSystemMessage(Text.legacy("\u00a7e[Funstart] \u00a76\u4f60\u5df2\u8fdb\u5165\u51fa\u751f\u70b9\u4fdd\u62a4\u533a (\u00a7e\u00b1" + manager.spawnRadiusText() + "\u00a76)"));
			} else if (!current.inSpawn() && previous.inSpawn()) {
				player.sendSystemMessage(Text.legacy("\u00a7e[Funstart] \u00a7a\u4f60\u5df2\u79bb\u5f00\u51fa\u751f\u70b9\u4fdd\u62a4\u533a"));
			}
			if (owner != null && !owner.equals(player.getUUID())
				&& (!owner.equals(previous.claimOwner()) || !java.util.Objects.equals(current.dimension(), previous.dimension()))) {
				player.sendSystemMessage(Text.legacy("\u00a7e[Funstart] \u00a7b"
					+ moe.hinakusoft.funstart.util.PlayerNames.name(owner) + " \u00a77\u7684\u9886\u5730"));
			}
		}
	}

	private record ZoneState(String dimension, boolean inSpawn, UUID claimOwner) {
	}
}
