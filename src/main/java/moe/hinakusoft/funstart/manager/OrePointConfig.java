package moe.hinakusoft.funstart.manager;

import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;

import java.util.Map;

public final class OrePointConfig {
	private static final Map<Block, Double> BASE_POINTS = Map.ofEntries(
		Map.entry(Blocks.COAL_ORE, 1.0),
		Map.entry(Blocks.DEEPSLATE_COAL_ORE, 15.0),
		Map.entry(Blocks.COPPER_ORE, 3.0),
		Map.entry(Blocks.DEEPSLATE_COPPER_ORE, 4.0),
		Map.entry(Blocks.IRON_ORE, 4.0),
		Map.entry(Blocks.DEEPSLATE_IRON_ORE, 6.0),
		Map.entry(Blocks.GOLD_ORE, 3.8),
		Map.entry(Blocks.DEEPSLATE_GOLD_ORE, 5.0),
		Map.entry(Blocks.LAPIS_ORE, 5.0),
		Map.entry(Blocks.DEEPSLATE_LAPIS_ORE, 6.7),
		Map.entry(Blocks.REDSTONE_ORE, 3.0),
		Map.entry(Blocks.DEEPSLATE_REDSTONE_ORE, 4.0),
		Map.entry(Blocks.DIAMOND_ORE, 20.0),
		Map.entry(Blocks.DEEPSLATE_DIAMOND_ORE, 15.0),
		Map.entry(Blocks.EMERALD_ORE, 13.0),
		Map.entry(Blocks.DEEPSLATE_EMERALD_ORE, 25.0),
		Map.entry(Blocks.NETHER_GOLD_ORE, 2.0),
		Map.entry(Blocks.NETHER_QUARTZ_ORE, 6.0)
	);

	private OrePointConfig() {
	}

	public static double getBasePoints(Block block) {
		return BASE_POINTS.getOrDefault(block, 0.0);
	}

	public static boolean isOre(Block block) {
		return BASE_POINTS.containsKey(block);
	}

	public static double getFortuneMultiplier(int level) {
		if (level <= 0) {
			return 1.0;
		}
		if (level <= 4) {
			return 1.0 + level * 0.25;
		}
		if (level <= 15) {
			return 2.0 + (level - 5) * 0.1;
		}
		return 3.0;
	}
}
