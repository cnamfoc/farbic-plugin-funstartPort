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
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentHelper;

import java.util.ArrayList;
import java.util.List;

public final class DisenchantGui {
	private static final List<String> TARGETS = List.of("mending", "silk_touch", "frost_walker", "thorns",
		"soul_speed", "swift_sneak");
	private static final int COST = 10;

	private DisenchantGui() {
	}

	public static void open(ServerPlayer player) {
		new DisenchantView(player).open();
	}

	private record Option(Holder.Reference<Enchantment> vanilla, CustomEnchantment custom, int slot) {
	}

	private static final class DisenchantView extends GuiView {
		private final List<Option> options = new ArrayList<>();

		private DisenchantView(ServerPlayer player) {
			super(player, 3);
		}

		@Override
		protected Component title() {
			return Text.legacy("\u00a7c\u9a71\u9b54");
		}

		@Override
		protected void build() {
			options.clear();
			ItemStack held = player.getMainHandItem();
			if (held.isEmpty()) {
				set(13, ItemUtil.named(Items.BARRIER, "\u00a7c\u8bf7\u624b\u6301\u9700\u8981\u9a71\u9b54\u7684\u7269\u54c1"));
				set(26, ItemUtil.named(Items.BARRIER, "\u00a7c\u5173\u95ed"));
				fillEmpty(button(" "));
				return;
			}
			var registry = FunstartMod.getInstance().server().registryAccess().lookupOrThrow(Registries.ENCHANTMENT);
			List<Holder.Reference<Enchantment>> vanilla = new ArrayList<>();
			for (String id : TARGETS) {
				var holder = registry.get(Identifier.withDefaultNamespace(id));
				if (holder.isPresent()) {
					Holder.Reference<Enchantment> enchantment = holder.get();
					if (EnchantmentHelper.getItemEnchantmentLevel(enchantment, held) > 0) {
						vanilla.add(enchantment);
					}
				}
			}
			List<CustomEnchantment> custom = new ArrayList<>();
			for (CustomEnchantment enchantment : CustomEnchantment.VALUES) {
				if (CustomEnchants.getLevel(held, enchantment) > 0) {
					custom.add(enchantment);
				}
			}
			boolean any = !vanilla.isEmpty() || !custom.isEmpty();
			ItemStack display = held.copy();
			List<String> lore = new ArrayList<>();
			if (any) {
				lore.add("");
				lore.add("\u00a77--- \u53ef\u9a71\u9b54\u9644\u9b54 ---");
				for (Holder.Reference<Enchantment> enchantment : vanilla) {
					lore.add(" \u00a7e- " + EnchantGui.name(enchantment) + " "
						+ CustomEnchants.roman(EnchantmentHelper.getItemEnchantmentLevel(enchantment, held)));
				}
				for (CustomEnchantment enchantment : custom) {
					lore.add(" \u00a75- " + enchantment.getDisplayName() + " "
						+ CustomEnchants.roman(CustomEnchants.getLevel(held, enchantment)));
				}
				lore.add("");
				lore.add("\u00a7c\u70b9\u51fb\u4e0a\u65b9\u9644\u9b54\u4e66\u5355\u72ec\u79fb\u9664");
				lore.add("\u00a77\u6bcf\u4e2a\u6d88\u8017 \u00a7e10 \u00a77\u70b9");
			} else {
				lore.add("");
				lore.add("\u00a77\u8be5\u7269\u54c1\u6ca1\u6709\u9700\u8981\u9a71\u9b54\u7684\u9644\u9b54");
			}
			ItemUtil.appendLore(display, lore);
			set(13, display);

			PlayerData data = FunstartMod.getInstance().getPlayerDataManager().get(player);
			int[] slots = {10, 11, 12, 14, 15, 16};
			int index = 0;
			for (Holder.Reference<Enchantment> enchantment : vanilla) {
				if (index >= slots.length) {
					break;
				}
				ItemStack book = ItemUtil.named(Items.ENCHANTED_BOOK,
					"\u00a7c[\u9a71\u9b54] \u00a7e" + EnchantGui.name(enchantment) + " "
						+ CustomEnchants.roman(EnchantmentHelper.getItemEnchantmentLevel(enchantment, held)),
					List.of("\u00a77\u6d88\u8017: \u00a7e10 \u00a77\u70b9",
						data.getPoints() >= COST ? "\u00a7a\u4f59\u989d\u5145\u8db3" : "\u00a7c\u4f59\u989d\u4e0d\u8db3",
						"\u00a7e\u70b9\u51fb\u79fb\u9664"));
				set(slots[index], book);
				options.add(new Option(enchantment, null, slots[index]));
				index++;
			}
			int[] customSlots = {18, 19, 20, 21, 22, 23, 24, 25};
			index = 0;
			for (CustomEnchantment enchantment : custom) {
				if (index >= customSlots.length) {
					break;
				}
				ItemStack book = ItemUtil.named(Items.ENCHANTED_BOOK,
					"\u00a7c[\u9a71\u9b54] \u00a75" + enchantment.getDisplayName() + " "
						+ CustomEnchants.roman(CustomEnchants.getLevel(held, enchantment)),
					List.of("\u00a77\u6d88\u8017: \u00a7e10 \u00a77\u70b9",
						data.getPoints() >= COST ? "\u00a7a\u4f59\u989d\u5145\u8db3" : "\u00a7c\u4f59\u989d\u4e0d\u8db3",
						"\u00a7e\u70b9\u51fb\u79fb\u9664"));
				set(customSlots[index], book);
				options.add(new Option(null, enchantment, customSlots[index]));
				index++;
			}
			set(26, ItemUtil.named(Items.BARRIER, "\u00a7c\u5173\u95ed"));
			fillEmpty(button(" "));
		}

		@Override
		public void onClick(int slot, int button, ContainerInput input) {
			if (slot == 26) {
				player.closeContainer();
				return;
			}
			Option option = null;
			for (Option candidate : options) {
				if (candidate.slot == slot) {
					option = candidate;
					break;
				}
			}
			if (option == null) {
				return;
			}
			ItemStack held = player.getMainHandItem();
			if (held.isEmpty()) {
				player.sendSystemMessage(Text.legacy("\u00a7c\u624b\u6301\u7269\u54c1\u4e3a\u7a7a"));
				player.closeContainer();
				return;
			}
			PlayerData data = FunstartMod.getInstance().getPlayerDataManager().get(player);
			if (data.getPoints() < COST) {
				player.sendSystemMessage(Text.legacy("\u00a7c\u70b9\u6570\u4e0d\u8db3! \u9700\u8981 \u00a7e10 \u00a7c\u70b9"));
				return;
			}
			data.deductPoints(COST);
			if (option.vanilla != null) {
				Holder.Reference<Enchantment> target = option.vanilla;
				EnchantmentHelper.updateEnchantments(held, mutable ->
					mutable.removeIf(holder -> holder.unwrapKey().equals(target.unwrapKey())));
				player.sendSystemMessage(Text.legacy("\u00a7e[Funstart] \u00a7a\u5df2\u79fb\u9664\u9644\u9b54 \u00a7e"
					+ EnchantGui.name(target) + "\u00a7a, \u6d88\u8017 \u00a7e10 \u00a7a\u70b9"));
			} else if (option.custom != null) {
				CustomEnchants.setLevel(held, option.custom, 0);
				player.sendSystemMessage(Text.legacy("\u00a7e[Funstart] \u00a7a\u5df2\u79fb\u9664\u81ea\u5b9a\u4e49\u9644\u9b54 \u00a75"
					+ option.custom.getDisplayName() + "\u00a7a, \u6d88\u8017 \u00a7e10 \u00a7a\u70b9"));
			}
			FunstartMod.getInstance().getPlayerDataManager().save(player);
			player.containerMenu.broadcastChanges();
			DisenchantGui.open(player);
		}
	}
}
