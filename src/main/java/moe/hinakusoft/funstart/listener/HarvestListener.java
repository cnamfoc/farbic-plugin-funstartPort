package moe.hinakusoft.funstart.listener;

import moe.hinakusoft.funstart.FunstartMod;
import moe.hinakusoft.funstart.manager.BlockUtils;
import moe.hinakusoft.funstart.manager.DailyTaskManager;
import moe.hinakusoft.funstart.model.ClaimRegion;
import moe.hinakusoft.funstart.model.PlayerData;
import moe.hinakusoft.funstart.util.Text;
import net.fabricmc.fabric.api.event.player.PlayerBlockBreakEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.NetherWartBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

public final class HarvestListener {
	private HarvestListener() {
	}

	public static void registerEvents() {
		PlayerBlockBreakEvents.BEFORE.register(HarvestListener::beforeBreak);
	}

	private static boolean beforeBreak(Level level, net.minecraft.world.entity.player.Player rawPlayer, BlockPos origin,
									   BlockState originState, BlockEntity blockEntity) {
		if (!(rawPlayer instanceof ServerPlayer player) || !(level instanceof ServerLevel serverLevel)) {
			return true;
		}
		if (!player.isShiftKeyDown()) {
			return true;
		}
		FunstartMod mod = FunstartMod.getInstance();
		PlayerData data = mod.getPlayerDataManager().get(player);
		if (!data.isHarvestEnabled()) {
			return true;
		}
		ItemStack tool = player.getMainHandItem();
		if (!isHoe(tool)) {
			return true;
		}
		if (!isMature(originState)) {
			return true;
		}
		Set<BlockPos> crops = BlockUtils.floodFill2D(serverLevel, origin,
			state -> state.getBlock() == originState.getBlock() && isMature(state), 64);
		crops.removeIf(pos -> {
			if (mod.getClaimManager().isInSpawnProtection(serverLevel, pos)) {
				return true;
			}
			ClaimRegion claim = mod.getClaimManager().getClaimAt(serverLevel, pos);
			return claim != null && !claim.getOwner().equals(player.getUUID())
				&& !claim.getTrustedPlayers().contains(player.getUUID());
		});
		if (crops.size() <= 1) {
			return true;
		}

		int estimatedReplant = 0;
		for (BlockPos pos : crops) {
			if (serverLevel.getBlockState(pos).getBlock() != Blocks.NETHER_WART) {
				estimatedReplant++;
			}
		}
		double estimatedCost = estimatedReplant / 4.0;
		if (estimatedCost > 0 && data.getPoints() < estimatedCost) {
			player.sendSystemMessage(Text.legacy("\u00a7c\u70b9\u6570\u4e0d\u8db3\uff0c\u65e0\u6cd5\u8303\u56f4\u6536\u5272!"));
			return true;
		}

		int replanted = 0;
		List<BlockPos> broken = new ArrayList<>();
		for (BlockPos pos : crops) {
			BlockState state = serverLevel.getBlockState(pos);
			net.minecraft.world.level.block.Block.dropResources(state, serverLevel, pos,
				serverLevel.getBlockEntity(pos), player, tool);
			serverLevel.removeBlock(pos, false);
			broken.add(pos);
			if (state.getBlock() != Blocks.NETHER_WART) {
				serverLevel.setBlock(pos, state.getBlock().defaultBlockState(), 3);
				replanted++;
			}
		}

		BlockPos center = origin;
		for (BlockPos pos : broken) {
			AABB box = new AABB(pos.getX() - 1.5, pos.getY() - 1.5, pos.getZ() - 1.5,
				pos.getX() + 2.5, pos.getY() + 2.5, pos.getZ() + 2.5);
			for (ItemEntity item : serverLevel.getEntities(EntityTypes.ITEM, box, entity -> true)) {
				item.setPos(center.getX() + 0.5, center.getY() + 0.5, center.getZ() + 0.5);
			}
		}

		double actualCost = replanted / 4.0;
		if (actualCost > 0) {
			data.deductPoints(actualCost);
		}
		DailyTaskManager.incrementTask(data, 0, broken.size());
		player.sendSystemMessage(Text.legacy("\u00a7e[Funstart] \u00a7a\u8303\u56f4\u6536\u5272 \u00a7b" + crops.size()
			+ " \u00a7a\u4e2a\u4f5c\u7269, \u64ad\u79cd \u00a7b" + replanted + " \u00a7a\u4e2a, \u6d88\u8017 \u00a7e"
			+ PlayerData.fmt(actualCost) + " \u00a7a\u70b9, \u5269\u4f59 \u00a7e" + PlayerData.fmt(data.getPoints()) + " \u00a7a\u70b9"));
		return false;
	}

	private static boolean isHoe(ItemStack stack) {
		if (stack.isEmpty()) {
			return false;
		}
		return BuiltInRegistries.ITEM.getKey(stack.getItem()).getPath().contains("_hoe");
	}

	private static boolean isMature(BlockState state) {
		if (state.getBlock() instanceof CropBlock crop) {
			return crop.isMaxAge(state);
		}
		if (state.getBlock() instanceof NetherWartBlock) {
			return state.getValue(NetherWartBlock.AGE) >= NetherWartBlock.MAX_AGE;
		}
		return false;
	}
}
