package moe.hinakusoft.funstart.listener;

import moe.hinakusoft.funstart.FunstartMod;
import moe.hinakusoft.funstart.manager.BlockUtils;
import moe.hinakusoft.funstart.manager.DailyTaskManager;
import moe.hinakusoft.funstart.manager.OrePointConfig;
import moe.hinakusoft.funstart.model.ClaimRegion;
import moe.hinakusoft.funstart.model.CustomEnchantment;
import moe.hinakusoft.funstart.model.PlayerData;
import moe.hinakusoft.funstart.util.CustomEnchants;
import moe.hinakusoft.funstart.util.Text;
import net.fabricmc.fabric.api.event.player.PlayerBlockBreakEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.concurrent.ThreadLocalRandom;

public final class ChainListener {
	private ChainListener() {
	}

	public static void registerEvents() {
		PlayerBlockBreakEvents.BEFORE.register(ChainListener::beforeBreak);
	}

	private static boolean beforeBreak(Level level, net.minecraft.world.entity.player.Player rawPlayer, BlockPos origin,
									   BlockState originState, BlockEntity originEntity) {
		if (!(rawPlayer instanceof ServerPlayer player) || !(level instanceof ServerLevel serverLevel)) {
			return true;
		}
		if (!player.isShiftKeyDown()) {
			return true;
		}
		FunstartMod mod = FunstartMod.getInstance();
		PlayerData data = mod.getPlayerDataManager().get(player);
		if (!data.isChainEnabled()) {
			return true;
		}
		ItemStack holding = player.getMainHandItem();
		if (!isChainTool(holding)) {
			return true;
		}
		if (isCrop(originState.getBlock())) {
			return true;
		}
		int max = data.getMaxChainBlocks();
		Set<BlockPos> candidates = BlockUtils.floodFill(serverLevel, origin,
			state -> state.getBlock() == originState.getBlock(), max);
		if (candidates.size() <= 1) {
			return true;
		}

		int estimatedNonOre = 0;
		for (BlockPos pos : candidates) {
			if (!isOre(serverLevel.getBlockState(pos))) {
				estimatedNonOre++;
			}
		}
		double estimatedCost = estimatedNonOre / 16.0;
		if (estimatedCost > 0 && data.getPoints() < estimatedCost) {
			player.sendSystemMessage(Text.legacy("\u00a7c\u70b9\u6570\u4e0d\u8db3\uff0c\u65e0\u6cd5\u8fde\u9501!"));
			return true;
		}

		MinecraftServer server = mod.server();
		if (server == null) {
			return true;
		}
		var enchantments = server.registryAccess().lookupOrThrow(Registries.ENCHANTMENT);

		List<BlockPos> broken = new ArrayList<>();
		int nonOre = 0;
		double orePoints = 0.0;

		for (BlockPos pos : candidates) {
			if (mod.getClaimManager().isInSpawnProtection(serverLevel, pos)) {
				continue;
			}
			ClaimRegion claim = mod.getClaimManager().getClaimAt(serverLevel, pos);
			if (claim != null && !claim.getOwner().equals(player.getUUID())
				&& !claim.getTrustedPlayers().contains(player.getUUID())) {
				continue;
			}
			ItemStack tool = player.getMainHandItem();
			if (!isChainTool(tool)) {
				if (!broken.isEmpty()) {
					player.sendSystemMessage(Text.legacy("\u00a7c\u5de5\u5177\u5df2\u635f\u574f\uff0c\u8fde\u9501\u505c\u6b62"));
				}
				break;
			}
			BlockState state = serverLevel.getBlockState(pos);
			if (state.isAir()) {
				continue;
			}
			boolean ore = isOre(state);
			if (!ore) {
				nonOre++;
			}
			BlockEntity blockEntity = serverLevel.getBlockEntity(pos);
			var drops = net.minecraft.world.level.block.Block.getDrops(state, serverLevel, pos, blockEntity, player, tool);
			net.minecraft.world.level.block.Block.dropResources(state, serverLevel, pos, blockEntity, player, tool);
			serverLevel.removeBlock(pos, false);
			tool.hurtAndBreak(1, serverLevel, player, stack -> {
			});
			broken.add(pos);

			if (ore) {
				boolean silk = EnchantmentHelper.getItemEnchantmentLevel(enchantments.getOrThrow(Enchantments.SILK_TOUCH), tool) > 0;
				if (!silk) {
					int fortune = EnchantmentHelper.getItemEnchantmentLevel(enchantments.getOrThrow(Enchantments.FORTUNE), tool);
					double base = OrePointConfig.getBasePoints(state.getBlock());
					double multiplier = OrePointConfig.getFortuneMultiplier(fortune);
					if (base > 0) {
						orePoints += base * multiplier;
					}
					int miner = CustomEnchants.getHighestLevel(player, CustomEnchantment.MINER_AGILITY);
					if (miner > 0 && isPickaxe(tool)
						&& ThreadLocalRandom.current().nextInt(100) < Math.min(miner * 8, 80)) {
						if (base > 0) {
							orePoints += base * multiplier;
						}
						spawnExtraDrops(serverLevel, pos, drops);
						tool.hurtAndBreak(1, serverLevel, player, stack -> {
						});
					}
				}
			}
		}

		double actualCost = nonOre / 16.0;
		if (actualCost > 0) {
			data.deductPoints(actualCost);
		}
		if (orePoints > 0) {
			data.addPoints(orePoints);
		}
		DailyTaskManager.incrementTask(data, 0, broken.size());

		BlockPos center = origin;
		for (BlockPos pos : broken) {
			AABB box = new AABB(pos.getX() - 1.5, pos.getY() - 1.5, pos.getZ() - 1.5,
				pos.getX() + 2.5, pos.getY() + 2.5, pos.getZ() + 2.5);
			for (ItemEntity item : serverLevel.getEntities(EntityTypes.ITEM, box, entity -> true)) {
				item.setPos(center.getX() + 0.5, center.getY() + 0.5, center.getZ() + 0.5);
			}
		}

		StringBuilder message = new StringBuilder("\u00a7e[Funstart] \u00a7a\u8fde\u9501\u6316\u6398 \u00a7b" + broken.size() + " \u00a7a\u4e2a\u65b9\u5757");
		if (actualCost > 0) {
			message.append(", \u6d88\u8017 \u00a7e").append(PlayerData.fmt(actualCost)).append(" \u00a7a\u70b9");
		}
		if (orePoints > 0) {
			message.append(", \u77ff\u77f3\u83b7\u5f97 \u00a7e").append(PlayerData.fmt(orePoints)).append(" \u00a7a\u70b9");
		}
		message.append(", \u5269\u4f59 \u00a7e").append(PlayerData.fmt(data.getPoints())).append(" \u00a7a\u70b9");
		player.sendSystemMessage(Text.legacy(message.toString()));
		return false;
	}

	private static void spawnExtraDrops(ServerLevel level, BlockPos pos, List<ItemStack> drops) {
		for (ItemStack stack : drops) {
			ItemEntity entity = new ItemEntity(level, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, stack.copy());
			level.addFreshEntity(entity);
		}
	}

	private static boolean isChainTool(ItemStack stack) {
		if (stack.isEmpty()) {
			return false;
		}
		String path = BuiltInRegistries.ITEM.getKey(stack.getItem()).getPath();
		return path.contains("pickaxe") || path.contains("shovel") || path.contains("hoe")
			|| path.contains("sword") || path.contains("_axe") || path.contains("shears");
	}

	private static boolean isPickaxe(ItemStack stack) {
		return BuiltInRegistries.ITEM.getKey(stack.getItem()).getPath().contains("pickaxe");
	}

	private static boolean isOre(BlockState state) {
		return OrePointConfig.isOre(state.getBlock()) || state.getBlock() == Blocks.ANCIENT_DEBRIS;
	}

	private static boolean isCrop(net.minecraft.world.level.block.Block block) {
		return block == Blocks.WHEAT || block == Blocks.CARROTS || block == Blocks.POTATOES
			|| block == Blocks.BEETROOTS || block == Blocks.NETHER_WART;
	}
}
