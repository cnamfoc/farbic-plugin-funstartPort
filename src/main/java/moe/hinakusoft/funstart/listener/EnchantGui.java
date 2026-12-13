package moe.hinakusoft.funstart.listener;

import moe.hinakusoft.funstart.FunstartMod;
import moe.hinakusoft.funstart.gui.GuiView;
import moe.hinakusoft.funstart.model.CustomEnchantment;
import moe.hinakusoft.funstart.model.PlayerData;
import moe.hinakusoft.funstart.util.CustomEnchants;
import moe.hinakusoft.funstart.util.ItemUtil;
import moe.hinakusoft.funstart.util.Text;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.core.particles.ParticleTypes;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ThreadLocalRandom;

public final class EnchantGui {
	private static final int PER_PAGE = 45;
	private static final String LORE_SEP = "\u00a77\u00a7m--------------------------";

	private EnchantGui() {
	}

	public enum EnchantMaterial {
		LAPIS(Items.LAPIS_LAZULI, "\u00a7b\u9752\u91d1\u77f3", 1, 3, 8.0, 4, false),
		AMETHYST(Items.AMETHYST_SHARD, "\u00a7d\u7d2b\u6c34\u6676", 2, 5, 12.0, 3, true),
		BLAZE_ROD(Items.BLAZE_ROD, "\u00a76\u70c8\u7130\u68d2", 3, 6, 16.0, 2, true),
		ENDER_PEARL(Items.ENDER_PEARL, "\u00a7a\u672b\u5f71\u73cd\u73e0", 4, 7, 20.0, 1, true),
		NETHER_STAR(Items.NETHER_STAR, "\u00a7c\u4e0b\u754c\u4e4b\u661f", 6, 10, 30.0, 1, true);

		private final Item item;
		private final String displayName;
		private final int minLevel;
		private final int maxLevel;
		private final double pointCostPerLevel;
		private final int materialCostPerLevel;
		private final boolean customEnchants;

		EnchantMaterial(Item item, String displayName, int minLevel, int maxLevel,
						double pointCostPerLevel, int materialCostPerLevel, boolean customEnchants) {
			this.item = item;
			this.displayName = displayName;
			this.minLevel = minLevel;
			this.maxLevel = maxLevel;
			this.pointCostPerLevel = pointCostPerLevel;
			this.materialCostPerLevel = materialCostPerLevel;
			this.customEnchants = customEnchants;
		}
	}

	private record Category(String name, Item icon, List<String> enchantments) {
	}

	private static final List<Category> CATEGORIES = List.of(
		new Category("\u00a7f\u5251", Items.DIAMOND_SWORD, List.of("sharpness", "smite", "bane_of_arthropods", "knockback", "fire_aspect", "looting", "sweeping_edge")),
		new Category("\u00a7f\u5de5\u5177", Items.DIAMOND_PICKAXE, List.of("efficiency", "silk_touch", "fortune", "unbreaking")),
		new Category("\u00a7f\u5f13", Items.BOW, List.of("power", "punch", "flame", "infinity")),
		new Category("\u00a7f\u5f29", Items.CROSSBOW, List.of("multishot", "quick_charge", "piercing")),
		new Category("\u00a7f\u4e09\u53c9\u621f/\u91cd\u9524", Items.TRIDENT, List.of("loyalty", "impaling", "riptide", "channeling", "density", "breach", "wind_burst")),
		new Category("\u00a7f\u76d4\u7532", Items.DIAMOND_CHESTPLATE, List.of("protection", "fire_protection", "blast_protection", "projectile_protection", "feather_falling", "respiration", "aqua_affinity", "thorns", "depth_strider", "frost_walker")),
		new Category("\u00a7f\u901a\u7528", Items.ENCHANTED_BOOK, List.of("mending", "soul_speed", "swift_sneak", "luck_of_the_sea", "lure"))
	);

	public static void openMaterialSelection(ServerPlayer player) {
		new MaterialView(player).open();
	}

	public static void openEnchant(ServerPlayer player, EnchantMaterial material, int page) {
		new EnchantView(player, material, page).open();
	}

	private static final class Entry {
		private final Holder<Enchantment> vanilla;
		private final CustomEnchantment custom;
		private final ItemStack icon;
		private final boolean header;

		private Entry(Holder<Enchantment> vanilla, CustomEnchantment custom, ItemStack icon, boolean header) {
			this.vanilla = vanilla;
			this.custom = custom;
			this.icon = icon;
			this.header = header;
		}

		private static Entry header(Item icon, String name) {
			return new Entry(null, null, ItemUtil.named(icon, name), true);
		}
	}

	private static final class MaterialView extends GuiView {
		private MaterialView(ServerPlayer player) {
			super(player, 6);
		}

		@Override
		protected Component title() {
			return Text.legacy("\u00a75\u9009\u62e9\u6ce8\u9b54\u6750\u6599");
		}

		@Override
		protected void build() {
			int[] slots = {20, 21, 22, 23, 24};
			EnchantMaterial[] materials = EnchantMaterial.values();
			for (int i = 0; i < materials.length; i++) {
				EnchantMaterial material = materials[i];
				boolean has = countItem(player, material.item) > 0;
				ItemStack stack = ItemUtil.make(has ? material.item : Items.BARRIER);
				List<String> lore = new ArrayList<>();
				if (has) {
					lore.add("\u00a77\u7b49\u7ea7\u8303\u56f4: \u00a7e" + material.minLevel + "\u00a77-\u00a7e" + material.maxLevel);
					lore.add(String.format("\u00a77\u70b9\u6570\u6d88\u8017: \u00a7b%.0f\u00a77/\u7ea7", material.pointCostPerLevel));
					lore.add("\u00a77\u6750\u6599\u6d88\u8017: \u00a7e" + material.materialCostPerLevel + "\u00a77/\u7ea7");
					if (material.customEnchants) {
						lore.add("\u00a7d\u9644\u5e26\u81ea\u5b9a\u4e49\u9644\u9b54");
					}
					lore.add("\u00a7e\u70b9\u51fb\u9009\u62e9");
				} else {
					lore.add("\u00a7c\u4f60\u6ca1\u6709\u8be5\u6750\u6599");
				}
				set(slots[i], ItemUtil.named(stack, (has ? "\u00a7a" : "\u00a7c") + material.displayName, lore));
			}
			set(49, ItemUtil.named(Items.BARRIER, "\u00a7c\u5173\u95ed"));
			fillEmpty(button(" "));
		}

		@Override
		public void onClick(int slot, int button, ContainerInput input) {
			if (slot == 49) {
				player.closeContainer();
				return;
			}
			if (slot >= 20 && slot <= 24) {
				EnchantMaterial material = EnchantMaterial.values()[slot - 20];
				if (countItem(player, material.item) <= 0) {
					player.sendSystemMessage(Text.legacy("\u00a7c\u4f60\u6ca1\u6709\u8be5\u6750\u6599"));
					return;
				}
				openEnchant(player, material, 0);
			}
		}
	}

	private static final class EnchantView extends GuiView {
		private final EnchantMaterial material;
		private final int page;
		private List<Entry> entries;

		private EnchantView(ServerPlayer player, EnchantMaterial material, int page) {
			super(player, 6);
			this.material = material;
			this.page = Math.max(0, page);
		}

		@Override
		protected Component title() {
			return Text.legacy("\u00a75" + material.displayName + " \u00a78(\u7b2c" + (page + 1) + "\u9875)");
		}

		@Override
		protected void build() {
			entries = buildEntries(player, material);
			int totalPages = Math.max(1, (entries.size() + PER_PAGE - 1) / PER_PAGE);
			int current = Math.min(page, totalPages - 1);
			int start = current * PER_PAGE;
			for (int i = 0; i < PER_PAGE && start + i < entries.size(); i++) {
				set(i, entries.get(start + i).icon);
			}
			ItemStack held = player.getMainHandItem();
			if (!held.isEmpty()) {
				ItemStack display = held.copy();
				ItemUtil.appendLore(display, List.of(LORE_SEP, "\u00a77\u70b9\u51fb\u9644\u9b54\u4e0d\u4f1a\u5173\u95ed\u754c\u9762"));
				set(45, display);
			}
			if (current > 0) {
				set(48, ItemUtil.named(Items.ARROW, "\u00a7a\u4e0a\u4e00\u9875"));
			}
			set(49, ItemUtil.named(Items.BARRIER, "\u00a7c\u5173\u95ed"));
			if (current + 1 < totalPages) {
				set(50, ItemUtil.named(Items.ARROW, "\u00a7a\u4e0b\u4e00\u9875"));
			}
			set(51, ItemUtil.named(Items.GRINDSTONE, "\u00a78\u964d\u7ea7\u81ea\u5b9a\u4e49\u9644\u9b54",
				"\u00a77\u6253\u5f00\u81ea\u5b9a\u4e49\u9644\u9b54\u964d\u7ea7\u754c\u9762", "\u00a77\u6d88\u8017: \u7b49\u7ea7\u00d75\u70b9"));
			set(53, ItemUtil.named(Items.STRUCTURE_VOID, "\u00a7e\u8fd4\u56de\u6750\u6599\u9009\u62e9"));
			fillEmpty(button(" "));
		}

		@Override
		public void onClick(int slot, int button, ContainerInput input) {
			int totalPages = Math.max(1, (entries.size() + PER_PAGE - 1) / PER_PAGE);
			int current = Math.min(page, totalPages - 1);
			if (slot == 48 && current > 0) {
				openEnchant(player, material, current - 1);
				return;
			}
			if (slot == 49) {
				player.closeContainer();
				return;
			}
			if (slot == 50) {
				openEnchant(player, material, current + 1);
				return;
			}
			if (slot == 51) {
				EnchantDowngradeGui.open(player);
				return;
			}
			if (slot == 53) {
				openMaterialSelection(player);
				return;
			}
			if (slot < 0 || slot >= PER_PAGE) {
				return;
			}
			int index = current * PER_PAGE + slot;
			if (index >= entries.size()) {
				return;
			}
			Entry entry = entries.get(index);
			if (entry.header) {
				return;
			}
			if (entry.vanilla != null) {
				applyVanilla(player, material, entry.vanilla, current);
			} else if (entry.custom != null) {
				applyCustom(player, material, entry.custom, current);
			}
		}
	}

	private static List<Entry> buildEntries(ServerPlayer player, EnchantMaterial material) {
		List<Entry> entries = new ArrayList<>();
		MinecraftServer server = FunstartMod.getInstance().server();
		if (server == null) {
			return entries;
		}
		var registry = server.registryAccess().lookupOrThrow(Registries.ENCHANTMENT);
		ItemStack held = player.getMainHandItem();
		for (Category category : CATEGORIES) {
			entries.add(Entry.header(category.icon, category.name));
			for (String id : category.enchantments) {
				if (id.contains("curse")) {
					continue;
				}
				Identifier identifier = Identifier.withDefaultNamespace(id);
				var holder = registry.get(identifier);
				if (holder.isEmpty()) {
					continue;
				}
				Holder.Reference<Enchantment> enchantment = holder.get();
				int current = held.isEmpty() ? 0 : EnchantmentHelper.getItemEnchantmentLevel(enchantment, held);
				int target = targetLevel(material, current);
				List<String> lore = new ArrayList<>();
				lore.add("\u00a77\u5f53\u524d: " + (current > 0 ? "\u00a7e" + CustomEnchants.roman(current) : "\u00a7c\u65e0"));
				if (current >= material.maxLevel) {
					lore.add("\u00a7c\u5df2\u8fbe\u6b64\u6750\u6599\u6700\u9ad8\u7b49\u7ea7");
				} else {
					lore.add("\u00a77\u76ee\u6807: \u00a7e" + CustomEnchants.roman(target));
					addCostLore(lore, material, target);
				}
				ItemStack icon = ItemUtil.named(Items.ENCHANTED_BOOK, "\u00a7d" + enchantName(enchantment.value(), id), lore);
				entries.add(new Entry(enchantment, null, icon, false));
			}
		}
		if (material.customEnchants) {
			entries.add(Entry.header(Items.NETHER_STAR, "\u00a75\u00a7l\u81ea\u5b9a\u4e49\u9644\u9b54"));
			for (CustomEnchantment enchantment : CustomEnchantment.GUI_VALUES) {
				int current = CustomEnchants.getLevel(held, enchantment);
				int target = targetLevel(material, current);
				List<String> lore = new ArrayList<>();
				lore.add("\u00a77" + enchantment.getDescription());
				String requirement = requirementLine(enchantment);
				if (!requirement.isEmpty()) {
					lore.add(requirement);
				}
				lore.add("\u00a77\u5f53\u524d: " + (current > 0 ? "\u00a7e" + CustomEnchants.roman(current) : "\u00a7c\u65e0"));
				if (current >= material.maxLevel) {
					lore.add("\u00a7c\u5df2\u8fbe\u6b64\u6750\u6599\u6700\u9ad8\u7b49\u7ea7");
				} else if (!canApply(held, enchantment)) {
					lore.add("\u00a7c\u5f53\u524d\u7269\u54c1\u4e0d\u6ee1\u8db3\u9644\u9b54\u6761\u4ef6");
				} else {
					lore.add("\u00a77\u76ee\u6807: \u00a7e" + CustomEnchants.roman(target));
					addCostLore(lore, material, target);
				}
				ItemStack icon = ItemUtil.named(Items.ENCHANTED_BOOK, "\u00a75" + enchantment.getDisplayName(), lore);
				entries.add(new Entry(null, enchantment, icon, false));
			}
		}
		return entries;
	}

	private static int targetLevel(EnchantMaterial material, int current) {
		int target = current > 0 ? current + 1 : material.minLevel;
		if (target < material.minLevel) {
			target = material.minLevel;
		}
		return Math.min(target, material.maxLevel);
	}

	private static void applyVanilla(ServerPlayer player, EnchantMaterial material, Holder<Enchantment> enchantment, int page) {
		ItemStack item = player.getMainHandItem();
		if (item.isEmpty()) {
			player.sendSystemMessage(Text.legacy("\u00a7c\u8bf7\u624b\u6301\u8981\u9644\u9b54\u7684\u7269\u54c1"));
			return;
		}
		int current = EnchantmentHelper.getItemEnchantmentLevel(enchantment, item);
		if (current >= material.maxLevel) {
			player.sendSystemMessage(Text.legacy("\u00a7c\u8be5\u9644\u9b54\u5df2\u8fbe\u6b64\u6750\u6599\u6700\u9ad8\u7b49\u7ea7"));
			return;
		}
		int target = targetLevel(material, current);
		if (current >= target && current > 0) {
			player.sendSystemMessage(Text.legacy("\u00a7c\u8be5\u9644\u9b54\u7b49\u7ea7\u4e0d\u4f4e\u4e8e\u76ee\u6807\u7b49\u7ea7"));
			return;
		}
		if (!deductCost(player, material, target)) {
			return;
		}
		double base = successRate(material, target);
		double actual = base + (ThreadLocalRandom.current().nextDouble() * 12 - 5);
		boolean success = ThreadLocalRandom.current().nextDouble() * 100 < actual;
		String name = enchantName(enchantment.value(), registryId(enchantment));
		if (success) {
			item.enchant(enchantment, target);
			player.sendSystemMessage(Text.legacy(String.format("\u00a7e[Funstart] \u00a7a\u9644\u9b54\u6210\u529f! \u00a7d%s \u00a7e%s", name, CustomEnchants.roman(target))));
			playEffects(player, true);
		} else {
			player.sendSystemMessage(Text.legacy(String.format("\u00a7e[Funstart] \u00a7c\u9644\u9b54\u5931\u8d25! \u00a77%s \u00a7e%s \u00a77(\u5b9e\u9645\u6210\u529f\u7387: \u00a7c%.1f%%\u00a77), \u6750\u6599\u5df2\u6d88\u8017", name, CustomEnchants.roman(target), actual)));
			playEffects(player, false);
		}
		player.containerMenu.broadcastChanges();
		openEnchant(player, material, page);
		player.sendSystemMessage(Text.legacy(String.format("  \u00a77\u57fa\u7840\u6210\u529f\u7387: \u00a7e%.0f%% \u00a77| \u5b9e\u9645: %s%.1f%%", base, success ? "\u00a7a" : "\u00a7c", actual)));
		player.sendSystemMessage(Text.legacy("  \u00a77\u6d88\u8017: \u00a7b" + (int) (target * material.pointCostPerLevel) + " \u00a77\u70b9 + \u00a7e"
			+ (target * material.materialCostPerLevel) + " \u00a77" + matName(material) + " | \u5269\u4f59: \u00a7b"
			+ PlayerData.fmt(FunstartMod.getInstance().getPlayerDataManager().get(player).getPoints()) + " \u00a77\u70b9"));
	}

	private static void applyCustom(ServerPlayer player, EnchantMaterial material, CustomEnchantment enchantment, int page) {
		ItemStack item = player.getMainHandItem();
		if (item.isEmpty()) {
			player.sendSystemMessage(Text.legacy("\u00a7c\u8bf7\u624b\u6301\u8981\u9644\u9b54\u7684\u7269\u54c1"));
			return;
		}
		int current = CustomEnchants.getLevel(item, enchantment);
		if (!canApply(item, enchantment)) {
			player.sendSystemMessage(Text.legacy(canApplyMessage(enchantment)));
			return;
		}
		if (current >= material.maxLevel) {
			player.sendSystemMessage(Text.legacy("\u00a7c\u8be5\u81ea\u5b9a\u4e49\u9644\u9b54\u5df2\u8fbe\u6b64\u6750\u6599\u6700\u9ad8\u7b49\u7ea7"));
			return;
		}
		int target = targetLevel(material, current);
		if (current >= target && current > 0) {
			player.sendSystemMessage(Text.legacy("\u00a7c\u8be5\u81ea\u5b9a\u4e49\u9644\u9b54\u7b49\u7ea7\u4e0d\u4f4e\u4e8e\u76ee\u6807\u7b49\u7ea7"));
			return;
		}
		if (!deductCost(player, material, target)) {
			return;
		}
		double base = successRate(material, target);
		double actual = base + (ThreadLocalRandom.current().nextDouble() * 12 - 5);
		boolean success = ThreadLocalRandom.current().nextDouble() * 100 < actual;
		if (success) {
			CustomEnchants.setLevel(item, enchantment, target);
			player.sendSystemMessage(Text.legacy(String.format("\u00a7e[Funstart] \u00a7a\u81ea\u5b9a\u4e49\u9644\u9b54\u6210\u529f! \u00a75%s \u00a7e%s", enchantment.getDisplayName(), CustomEnchants.roman(target))));
			playEffects(player, true);
		} else {
			player.sendSystemMessage(Text.legacy(String.format("\u00a7e[Funstart] \u00a7c\u81ea\u5b9a\u4e49\u9644\u9b54\u5931\u8d25! \u00a77%s \u00a7e%s \u00a77(\u5b9e\u9645\u6210\u529f\u7387: \u00a7c%.1f%%\u00a77), \u6750\u6599\u5df2\u6d88\u8017", enchantment.getDisplayName(), CustomEnchants.roman(target), actual)));
			playEffects(player, false);
		}
		player.containerMenu.broadcastChanges();
		openEnchant(player, material, page);
		player.sendSystemMessage(Text.legacy(String.format("  \u00a77\u57fa\u7840\u6210\u529f\u7387: \u00a7e%.0f%% \u00a77| \u5b9e\u9645: %s%.1f%%", base, success ? "\u00a7a" : "\u00a7c", actual)));
		player.sendSystemMessage(Text.legacy("  \u00a77\u6d88\u8017: \u00a7b" + (int) (target * material.pointCostPerLevel) + " \u00a77\u70b9 + \u00a7e"
			+ (target * material.materialCostPerLevel) + " \u00a77" + matName(material) + " | \u5269\u4f59: \u00a7b"
			+ PlayerData.fmt(FunstartMod.getInstance().getPlayerDataManager().get(player).getPoints()) + " \u00a77\u70b9"));
	}

	private static boolean deductCost(ServerPlayer player, EnchantMaterial material, int level) {
		double pointCost = level * material.pointCostPerLevel;
		int materialCost = level * material.materialCostPerLevel;
		PlayerData data = FunstartMod.getInstance().getPlayerDataManager().get(player);
		if (data.getPoints() < pointCost) {
			player.sendSystemMessage(Text.legacy("\u00a7c\u70b9\u6570\u4e0d\u8db3! \u9700\u8981 \u00a7e" + PlayerData.fmt(pointCost) + " \u00a7c\u70b9"));
			return false;
		}
		if (countItem(player, material.item) < materialCost) {
			player.sendSystemMessage(Text.legacy(String.format("\u00a7c\u6750\u6599\u4e0d\u8db3! \u9700\u8981 \u00a7e%d \u00a7c\u4e2a%s", materialCost, matName(material))));
			return false;
		}
		data.deductPoints(pointCost);
		removeItems(player, material.item, materialCost);
		FunstartMod.getInstance().getPlayerDataManager().save(player);
		player.sendSystemMessage(Text.legacy(String.format("\u00a77\u5df2\u6d88\u8017 \u00a7b%.0f \u00a77\u70b9 + \u00a7e%d \u00a77%s", pointCost, materialCost, matName(material))));
		return true;
	}

	private static double successRate(EnchantMaterial material, int level) {
		return switch (material) {
			case LAPIS -> Math.max(10, 60 - (level - 1) * 10);
			case AMETHYST -> Math.max(10, 50 - (level - 2) * 8);
			case BLAZE_ROD -> Math.max(10, 40 - (level - 3) * 6);
			case ENDER_PEARL -> Math.max(10, 30 - (level - 4) * 5);
			case NETHER_STAR -> Math.max(10, 100 - (level - 6) * 10);
		};
	}

	private static boolean canApply(ItemStack item, CustomEnchantment enchantment) {
		if (item.isEmpty()) {
			return true;
		}
		Item type = item.getItem();
		return switch (enchantment) {
			case EXPLOSIVE_THROW -> type == Items.BOW || type == Items.CROSSBOW || type == Items.TRIDENT || type == Items.SNOWBALL;
			case DENSE_SHOT -> type == Items.CROSSBOW && item.getEnchantments().getLevel(
				FunstartMod.getInstance().server().registryAccess().lookupOrThrow(Registries.ENCHANTMENT)
					.getOrThrow(Enchantments.MULTISHOT)) > 0;
			case MINER_AGILITY -> net.minecraft.core.registries.BuiltInRegistries.ITEM
				.getKey(type).getPath().contains("pickaxe");
			default -> true;
		};
	}

	private static String canApplyMessage(CustomEnchantment enchantment) {
		return switch (enchantment) {
			case EXPLOSIVE_THROW -> "\u00a7c\u7206\u88c2\u6295\u63b7\u53ea\u80fd\u9644\u9b54\u5728 \u5f13/\u5f29/\u4e09\u53c9\u621f/\u96ea\u7403 \u4e0a";
			case DENSE_SHOT -> "\u00a7c\u5bc6\u96c6\u5c04\u51fb\u9700\u8981\u5f29\u62e5\u6709\u591a\u91cd\u5c04\u51fb\u9644\u9b54";
			case MINER_AGILITY -> "\u00a7c\u77ff\u5de5\u4e4b\u654f\u53ea\u80fd\u9644\u9b54\u5728\u9550\u4e0a";
			default -> "\u00a7c\u5f53\u524d\u7269\u54c1\u4e0d\u6ee1\u8db3\u9644\u9b54\u6761\u4ef6";
		};
	}

	private static String requirementLine(CustomEnchantment enchantment) {
		return switch (enchantment) {
			case EXPLOSIVE_THROW -> "\u00a77\u9002\u7528: \u5f13/\u5f29/\u4e09\u53c9\u621f/\u96ea\u7403";
			case DENSE_SHOT -> "\u00a77\u9700\u6c42: \u5f29 + \u591a\u91cd\u5c04\u51fb";
			case MINER_AGILITY -> "\u00a77\u9002\u7528: \u9550";
			default -> "";
		};
	}

	private static void addCostLore(List<String> lore, EnchantMaterial material, int level) {
		double points = level * material.pointCostPerLevel;
		int materialCost = level * material.materialCostPerLevel;
		double rate = successRate(material, level);
		lore.add(String.format("\u00a77\u6d88\u8017: \u00a7b%.0f \u00a77\u70b9 + \u00a7e%d \u00a77%s", points, materialCost, matName(material)));
		lore.add(String.format("\u00a77\u6210\u529f\u7387: %s%.0f%% \u00a77(\u968f\u673a\u504f\u79fb\u00b15~7)", rate >= 70 ? "\u00a7a" : rate >= 40 ? "\u00a7e" : rate >= 20 ? "\u00a76" : "\u00a7c", rate));
		lore.add("\u00a7e\u70b9\u51fb\u9644\u9b54");
	}

	private static String matName(EnchantMaterial material) {
		return switch (material) {
			case LAPIS -> "\u9752\u91d1\u77f3";
			case AMETHYST -> "\u7d2b\u6c34\u6676";
			case BLAZE_ROD -> "\u70c8\u7130\u68d2";
			case ENDER_PEARL -> "\u672b\u5f71\u73cd\u73e0";
			case NETHER_STAR -> "\u4e0b\u754c\u4e4b\u661f";
		};
	}

	private static int countItem(ServerPlayer player, Item item) {
		int count = 0;
		var inventory = player.getInventory();
		for (int i = 0; i < inventory.getContainerSize(); i++) {
			ItemStack stack = inventory.getItem(i);
			if (!stack.isEmpty() && stack.getItem() == item) {
				count += stack.getCount();
			}
		}
		return count;
	}

	private static void removeItems(ServerPlayer player, Item item, int amount) {
		var inventory = player.getInventory();
		for (int i = 0; i < inventory.getContainerSize() && amount > 0; i++) {
			ItemStack stack = inventory.getItem(i);
			if (stack.isEmpty() || stack.getItem() != item) {
				continue;
			}
			int remove = Math.min(stack.getCount(), amount);
			stack.shrink(remove);
			amount -= remove;
			inventory.setItem(i, stack);
		}
	}

	private static String registryId(Holder<Enchantment> holder) {
		return holder.unwrapKey().map(key -> key.identifier().getPath()).orElse("enchantment");
	}

	public static String name(Holder<Enchantment> holder) {
		String id = holder.unwrapKey().map(key -> key.identifier().getPath()).orElse("");
		return enchantName(holder.value(), id);
	}

	private static String enchantName(Enchantment enchantment, String id) {
		return switch (id) {
			case "protection" -> "\u4fdd\u62a4";
			case "fire_protection" -> "\u706b\u7130\u4fdd\u62a4";
			case "feather_falling" -> "\u6454\u843d\u4fdd\u62a4";
			case "blast_protection" -> "\u7206\u70b8\u4fdd\u62a4";
			case "projectile_protection" -> "\u5f39\u5c04\u7269\u4fdd\u62a4";
			case "respiration" -> "\u6c34\u4e0b\u547c\u5438";
			case "aqua_affinity" -> "\u6c34\u4e0b\u901f\u6398";
			case "thorns" -> "\u8346\u68d8";
			case "depth_strider" -> "\u6df1\u6d77\u63a2\u7d22\u8005";
			case "frost_walker" -> "\u51b0\u971c\u884c\u8005";
			case "sharpness" -> "\u950b\u5229";
			case "smite" -> "\u4ea1\u7075\u6740\u624b";
			case "bane_of_arthropods" -> "\u8282\u80a2\u6740\u624b";
			case "knockback" -> "\u51fb\u9000";
			case "fire_aspect" -> "\u706b\u7130\u9644\u52a0";
			case "looting" -> "\u62a2\u593a";
			case "sweeping_edge" -> "\u6a2a\u626b\u4e4b\u5203";
			case "efficiency" -> "\u6548\u7387";
			case "silk_touch" -> "\u7cbe\u51c6\u91c7\u96c6";
			case "unbreaking" -> "\u8010\u4e45";
			case "fortune" -> "\u65f6\u8fd0";
			case "power" -> "\u529b\u91cf";
			case "punch" -> "\u51b2\u51fb";
			case "flame" -> "\u706b\u7130";
			case "infinity" -> "\u65e0\u9650";
			case "luck_of_the_sea" -> "\u6d77\u4e4b\u7737\u987e";
			case "lure" -> "\u9975\u9493";
			case "loyalty" -> "\u5fe0\u8bda";
			case "impaling" -> "\u7a7f\u523a";
			case "riptide" -> "\u6fc0\u6d41";
			case "channeling" -> "\u5f15\u96f7";
			case "multishot" -> "\u591a\u91cd\u5c04\u51fb";
			case "quick_charge" -> "\u5feb\u901f\u88c5\u586b";
			case "piercing" -> "\u7a7f\u900f";
			case "density" -> "\u81f4\u5bc6";
			case "breach" -> "\u7834\u7532";
			case "wind_burst" -> "\u98ce\u7206";
			case "mending" -> "\u7ecf\u9a8c\u4fee\u8865";
			case "soul_speed" -> "\u7075\u9b42\u75be\u884c";
			case "swift_sneak" -> "\u8fc5\u6377\u6f5c\u884c";
			default -> enchantment.description().getString();
		};
	}

	private static void playEffects(ServerPlayer player, boolean success) {
		if (success) {
			player.level().playSound(null, player.getX(), player.getY(), player.getZ(),
				SoundEvents.PLAYER_LEVELUP, SoundSource.PLAYERS, 1.0f, 1.0f);
			player.level().sendParticles(ParticleTypes.ENCHANT, player.getX(), player.getY() + 1, player.getZ(),
				30, 0.5, 0.5, 0.5, 0.5);
		} else {
			player.level().playSound(null, player.getX(), player.getY(), player.getZ(),
				SoundEvents.NOTE_BLOCK_BASS, SoundSource.PLAYERS, 1.0f, 0.5f);
			player.level().sendParticles(ParticleTypes.SMOKE, player.getX(), player.getY() + 1, player.getZ(),
				20, 0.5, 0.5, 0.5, 0.05);
		}
	}
}
