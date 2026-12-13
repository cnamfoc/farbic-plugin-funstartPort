package moe.hinakusoft.funstart.listener;

import moe.hinakusoft.funstart.FunstartMod;
import moe.hinakusoft.funstart.gui.GuiView;
import moe.hinakusoft.funstart.model.CustomEnchantment;
import moe.hinakusoft.funstart.model.PlayerData;
import moe.hinakusoft.funstart.util.CustomEnchants;
import moe.hinakusoft.funstart.util.ItemUtil;
import moe.hinakusoft.funstart.util.Text;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import java.util.List;

public final class EnchantDowngradeGui {
	private EnchantDowngradeGui() {
	}

	public static void open(ServerPlayer player) {
		new DowngradeView(player).open();
	}

	private static final class DowngradeView extends GuiView {
		private DowngradeView(ServerPlayer player) {
			super(player, 2);
		}

		@Override
		protected Component title() {
			return Text.legacy("\u00a78\u964d\u7ea7\u81ea\u5b9a\u4e49\u9644\u9b54");
		}

		@Override
		protected void build() {
			ItemStack held = player.getMainHandItem();
			for (int i = 0; i < CustomEnchantment.GUI_VALUES.size(); i++) {
				CustomEnchantment enchantment = CustomEnchantment.GUI_VALUES.get(i);
				int level = held.isEmpty() ? 0 : CustomEnchants.getLevel(held, enchantment);
				String status = level > 0
					? "\u00a7e" + CustomEnchants.roman(level) + " \u00a7a\u70b9\u51fb\u964d\u7ea7 (\u00a7e" + (level * 5) + " \u70b9\u00a7a)"
					: "\u00a77\u672a\u62e5\u6709";
				set(i, ItemUtil.named(level > 0 ? Items.ENCHANTED_BOOK : Items.BARRIER,
					"\u00a7d" + enchantment.getDisplayName(), List.of("\u00a77" + enchantment.getDescription(), status)));
			}
			set(8, ItemUtil.named(Items.PAPER, "\u00a76\u00a7l\u964d\u7ea7\u8bf4\u660e",
				"\u00a77\u70b9\u51fb\u62e5\u6709\u7684\u9644\u9b54\u8fdb\u884c\u964d\u7ea7",
				"\u00a77\u7b49\u7ea71\u2192\u79fb\u9664, \u66f4\u9ad8\u7b49\u7ea7\u2192\u964d1\u7ea7",
				"\u00a77\u964d\u7ea7\u6d88\u8017: \u7b49\u7ea7\u00d75\u70b9", "\u00a77\u4e0d\u8fd4\u8fd8\u6750\u6599"));
			set(17, ItemUtil.named(Items.BARRIER, "\u00a7c\u5173\u95ed"));
			fillEmpty(button(" "));
		}

		@Override
		public void onClick(int slot, int button, ContainerInput input) {
			if (slot == 17) {
				player.closeContainer();
				return;
			}
			if (slot < 0 || slot >= CustomEnchantment.GUI_VALUES.size()) {
				return;
			}
			CustomEnchantment enchantment = CustomEnchantment.GUI_VALUES.get(slot);
			ItemStack held = player.getMainHandItem();
			if (held.isEmpty()) {
				player.sendSystemMessage(Text.legacy("\u00a7c\u8bf7\u624b\u6301\u8981\u964d\u7ea7\u7684\u7269\u54c1"));
				player.closeContainer();
				return;
			}
			int current = CustomEnchants.getLevel(held, enchantment);
			if (current <= 0) {
				player.sendSystemMessage(Text.legacy("\u00a7c\u8be5\u7269\u54c1\u6ca1\u6709\u00a7d" + enchantment.getDisplayName() + "\u00a7c\u9644\u9b54"));
				return;
			}
			int cost = current * 5;
			PlayerData data = FunstartMod.getInstance().getPlayerDataManager().get(player);
			if (data.getPoints() < cost) {
				player.sendSystemMessage(Text.legacy("\u00a7c\u70b9\u6570\u4e0d\u8db3! \u9700\u8981 \u00a7e" + PlayerData.fmt(cost) + " \u00a7c\u70b9"));
				return;
			}
			data.deductPoints(cost);
			if (current <= 1) {
				CustomEnchants.setLevel(held, enchantment, 0);
				player.sendSystemMessage(Text.legacy("\u00a7e[Funstart] \u00a7a\u5df2\u79fb\u9664 \u00a7d" + enchantment.getDisplayName()
					+ " \u00a7a\u9644\u9b54, \u6d88\u8017 \u00a7e" + PlayerData.fmt(cost) + " \u00a7a\u70b9"));
			} else {
				CustomEnchants.setLevel(held, enchantment, current - 1);
				player.sendSystemMessage(Text.legacy("\u00a7e[Funstart] \u00a7a\u5df2\u5c06 \u00a7d" + enchantment.getDisplayName()
					+ " \u00a7a\u964d\u7ea7\u81f3 \u00a7e" + CustomEnchants.roman(current - 1) + " \u00a7a, \u6d88\u8017 \u00a7e"
					+ PlayerData.fmt(cost) + " \u00a7a\u70b9"));
			}
			FunstartMod.getInstance().getPlayerDataManager().save(player);
			player.containerMenu.broadcastChanges();
			EnchantDowngradeGui.open(player);
		}
	}
}
