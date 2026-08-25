package moe.hinakusoft.funstart.manager;

import org.bukkit.Material;

import java.util.Map;

public class OrePointConfig {

    private static final Map<Material, Double> BASE_POINTS = Map.ofEntries(
        Map.entry(Material.COAL_ORE, 1.0),
        Map.entry(Material.DEEPSLATE_COAL_ORE, 15.0),
        Map.entry(Material.COPPER_ORE, 3.0),
        Map.entry(Material.DEEPSLATE_COPPER_ORE, 4.0),
        Map.entry(Material.IRON_ORE, 4.0),
        Map.entry(Material.DEEPSLATE_IRON_ORE, 6.0),
        Map.entry(Material.GOLD_ORE, 3.8),
        Map.entry(Material.DEEPSLATE_GOLD_ORE, 5.0),
        Map.entry(Material.LAPIS_ORE, 5.0),
        Map.entry(Material.DEEPSLATE_LAPIS_ORE, 6.7),
        Map.entry(Material.REDSTONE_ORE, 3.0),
        Map.entry(Material.DEEPSLATE_REDSTONE_ORE, 4.0),
        Map.entry(Material.DIAMOND_ORE, 20.0),
        Map.entry(Material.DEEPSLATE_DIAMOND_ORE, 15.0),
        Map.entry(Material.EMERALD_ORE, 13.0),
        Map.entry(Material.DEEPSLATE_EMERALD_ORE, 25.0),
        Map.entry(Material.NETHER_GOLD_ORE, 2.0),
        Map.entry(Material.NETHER_QUARTZ_ORE, 6.0)
    );

    public static double getBasePoints(Material material) {
        return BASE_POINTS.getOrDefault(material, 0.0);
    }

    public static double getFortuneMultiplier(int level) {
        if (level <= 0) return 1.0;
        if (level <= 4) return 1.0 + level * 0.25;
        if (level <= 15) return 2.0 + (level - 5) * 0.1;
        return 3.0;
    }
}
