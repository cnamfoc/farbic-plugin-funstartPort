package moe.hinakusoft.funstart.listener;

import moe.hinakusoft.funstart.FunstartMod;
import moe.hinakusoft.funstart.FunstartMod.PendingChatType;
import moe.hinakusoft.funstart.gui.GuiView;
import moe.hinakusoft.funstart.model.FeatureFlag;
import moe.hinakusoft.funstart.model.PlayerData;
import moe.hinakusoft.funstart.util.ItemUtil;
import moe.hinakusoft.funstart.util.Text;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import java.util.List;

public final class SettingsGui {
	private SettingsGui() {
	}

	public static void open(ServerPlayer player) {
		new SettingsView(player).open();
	}

	private static final class SettingsView extends GuiView {
		private final PlayerData data;

		private SettingsView(ServerPlayer player) {
			super(player, 3);
			data = FunstartMod.getInstance().getPlayerDataManager().get(player);
		}

		@Override
		protected Component title() {
			return Text.legacy("\u00a78\u2699 Funstart \u8bbe\u7f6e");
		}

		@Override
		protected void build() {
			set(11, feature(FeatureFlag.DAILY_TASK, Items.DIAMOND_PICKAXE,
				"\u00a76\u00a7l\u6bcf\u65e5\u4efb\u52a1", "\u00a77\u67e5\u770b\u5e76\u5b8c\u6210\u6bcf\u65e5\u4efb\u52a1", "\u00a77\u83b7\u5f97\u989d\u5916\u70b9\u6570\u5956\u52b1", "\u00a7e\u70b9\u51fb\u6253\u5f00\u6bcf\u65e5\u4efb\u52a1"));
			set(13, feature(FeatureFlag.CHAIN, data.isChainEnabled() ? Items.IRON_CHAIN : Items.BARRIER,
				"\u00a77\u00a7l\u8fde\u9501\u6316\u6398", "\u00a77\u6f5c\u884c\u65f6\u8fde\u9501\u7834\u574f\u540c\u7c7b\u65b9\u5757", "\u00a77\u6bcf16\u4e2a\u975e\u77ff\u7269\u65b9\u5757\u6d88\u80171\u70b9",
				"\u00a7a\u72b6\u6001: " + (data.isChainEnabled() ? "\u00a7a\u5df2\u5f00\u542f" : "\u00a7c\u5df2\u5173\u95ed")));
			set(14, feature(FeatureFlag.REPAIR, data.isAutoFix() ? Items.SMITHING_TABLE : Items.BARRIER,
				"\u00a7b\u00a7l\u81ea\u52a8\u4fee\u590d", "\u00a77\u81ea\u52a8\u4fee\u590d\u8010\u4e45\u4f4e\u4e8e20%\u7684\u7269\u54c1", "\u00a77\u6bcf50\u8010\u4e45\u6d88\u80171\u70b9 (\u6bcf5\u79d2\u68c0\u67e5)",
				"\u00a7a\u72b6\u6001: " + (data.isAutoFix() ? "\u00a7a\u5df2\u5f00\u542f" : "\u00a7c\u5df2\u5173\u95ed"), "\u00a7e\u70b9\u51fb\u5f00\u5173\u81ea\u52a8\u4fee\u590d"));
			set(15, feature(FeatureFlag.HARVEST, data.isHarvestEnabled() ? Items.WHEAT : Items.BARRIER,
				"\u00a7e\u00a7l\u8303\u56f4\u6536\u5272", "\u00a77\u6f5c\u884c+\u9504\u5934\u6536\u5272\u6210\u719f\u4f5c\u7269", "\u00a77\u81ea\u52a8\u91cd\u65b0\u64ad\u79cd\uff0c\u6bcf4\u4e2a\u62631\u70b9",
				"\u00a7a\u72b6\u6001: " + (data.isHarvestEnabled() ? "\u00a7a\u5df2\u5f00\u542f" : "\u00a7c\u5df2\u5173\u95ed")));
			set(20, ItemUtil.named(Items.GOLD_INGOT, "\u00a76\u00a7l\u8f6c\u8d26\u70b9\u6570",
				"\u00a77\u5c06\u70b9\u6570\u8f6c\u8d26\u7ed9\u5176\u4ed6\u73a9\u5bb6", "\u00a77\u624b\u7eed\u8d39: \u8f6c\u8d26\u91d1\u989d\u76842%", "\u00a7e\u70b9\u51fb\u9009\u62e9\u8f6c\u8d26\u76ee\u6807"));
			ItemStack tool = player.getMainHandItem();
			boolean canFix = !tool.isEmpty() && tool.isDamageableItem() && tool.getMaxDamage() > 0;
			int current = 0;
			int max = 0;
			if (canFix) {
				max = tool.getMaxDamage();
				current = max - tool.getDamageValue();
			}
			boolean needsFix = canFix && current < max;
			double fixCost = needsFix ? (double) (max - current) / 50.0 : 0.0;
			set(22, ItemUtil.named(needsFix ? Items.ANVIL : Items.BARRIER, "\u00a75\u00a7l\u8010\u4e45\u4fee\u590d (\u624b\u6301)",
				"\u00a77\u4fee\u590d\u624b\u6301\u5de5\u5177\u81f3\u6ee1\u8010\u4e45",
				needsFix ? "\u00a77\u5f53\u524d\u8010\u4e45: \u00a7e" + current + "\u00a77/\u00a7e" + max : "\u00a77\u624b\u6301\u5de5\u5177\u5df2\u662f\u6ee1\u8010\u4e45",
				needsFix ? "\u00a77\u4fee\u590d\u6d88\u8017: \u00a7e" + PlayerData.fmt(fixCost) + " \u00a77\u70b9" : "",
				"\u00a7e\u70b9\u51fb\u4fee\u590d\u5de5\u5177 (\u5173\u95ed\u754c\u9762)"));
			int repairable = 0;
			double allCost = 0.0;
			var inventory = player.getInventory();
			for (int i = 0; i < inventory.getContainerSize(); i++) {
				ItemStack stack = inventory.getItem(i);
				if (stack.isEmpty() || !stack.isDamageableItem()) {
					continue;
				}
				int maxDamage = stack.getMaxDamage();
				if (maxDamage <= 0) {
					continue;
				}
				int durability = maxDamage - stack.getDamageValue();
				if ((double) durability / maxDamage < 1.0) {
					repairable++;
					allCost += (double) (maxDamage - durability) / 50.0;
				}
			}
			ItemStack allFix = ItemUtil.glint(new ItemStack(Items.ANVIL));
			ItemUtil.named(allFix, "\u00a7d\u00a7l\u5168\u90e8\u4fee\u590d (\u5168\u8eab)",
				List.of("\u00a77\u4fee\u590d\u5168\u8eab\u6240\u6709\u975e\u6ee1\u8010\u4e45\u7684\u7269\u54c1",
					repairable > 0 ? "\u00a77\u53ef\u4fee\u590d: \u00a7e" + repairable + " \u00a77\u4e2a\u7269\u54c1, \u5171 \u00a7e" + PlayerData.fmt(allCost) + " \u00a77\u70b9" : "\u00a77\u6ca1\u6709\u9700\u8981\u4fee\u590d\u7684\u7269\u54c1",
					"\u00a7e\u70b9\u51fb\u540e\u8f93\u5165 1 \u786e\u8ba4, 0 \u53d6\u6d88"));
			set(23, allFix);
			set(26, ItemUtil.playerHead(player, "\u00a7b" + player.getGameProfile().name(),
				List.of("\u00a77\u2764 \u751f\u547d: \u00a7c" + String.format("%.0f", player.getHealth())
						+ "\u00a77/\u00a7c" + String.format("%.0f", player.getMaxHealth()),
					"\u00a77\ud83c\udf56 \u9971\u98df\u5ea6: \u00a7e" + player.getFoodData().getFoodLevel(),
					"\u00a77\ud83d\udc8e \u70b9\u6570: \u00a7b" + PlayerData.fmt(data.getPoints()))));
			fillEmpty(button(" "));
		}

		@Override
		public void onClick(int slot, int button, ContainerInput input) {
			switch (slot) {
				case 11 -> {
					if (check(FeatureFlag.DAILY_TASK)) {
						player.closeContainer();
						DailyTaskGui.open(player);
					}
				}
				case 13 -> {
					if (!check(FeatureFlag.CHAIN)) {
						return;
					}
					data.setChainEnabled(!data.isChainEnabled());
					FunstartMod.getInstance().getPlayerDataManager().save(player);
					player.sendSystemMessage(Text.legacy("\u00a7e[Funstart] " + (data.isChainEnabled() ? "\u00a7a\u5df2\u5f00\u542f\u8fde\u9501\u6316\u6398" : "\u00a7c\u5df2\u5173\u95ed\u8fde\u9501\u6316\u6398")));
					refreshAll();
				}
				case 14 -> {
					if (!check(FeatureFlag.REPAIR)) {
						return;
					}
					data.setAutoFix(!data.isAutoFix());
					FunstartMod.getInstance().getPlayerDataManager().save(player);
					player.sendSystemMessage(Text.legacy("\u00a7e[Funstart] " + (data.isAutoFix() ? "\u00a7a\u5df2\u5f00\u542f\u81ea\u52a8\u4fee\u590d (\u8010\u4e45<20%)" : "\u00a7c\u5df2\u5173\u95ed\u81ea\u52a8\u4fee\u590d")));
					refreshAll();
				}
				case 15 -> {
					if (!check(FeatureFlag.HARVEST)) {
						return;
					}
					data.setHarvestEnabled(!data.isHarvestEnabled());
					FunstartMod.getInstance().getPlayerDataManager().save(player);
					player.sendSystemMessage(Text.legacy("\u00a7e[Funstart] " + (data.isHarvestEnabled() ? "\u00a7a\u5df2\u5f00\u542f\u8303\u56f4\u6536\u5272" : "\u00a7c\u5df2\u5173\u95ed\u8303\u56f4\u6536\u5272")));
					refreshAll();
				}
				case 20 -> {
					player.closeContainer();
					BankGui.openPlayerSelect(player);
				}
				case 22 -> {
					if (check(FeatureFlag.REPAIR)) {
						repairHeld();
					}
				}
				case 23 -> {
					if (!check(FeatureFlag.REPAIR)) {
						return;
					}
					startAllFix();
				}
				default -> {
				}
			}
		}

		private void refreshAll() {
			for (int i = 0; i < 27; i++) {
				set(i, ItemStack.EMPTY);
			}
			build();
			refresh();
		}

		private boolean check(FeatureFlag flag) {
			if (!FunstartMod.getInstance().getFeatureConfig().isEnabled(flag)) {
				player.sendSystemMessage(Text.legacy("\u00a7c\u8be5\u529f\u80fd\u5df2\u88ab\u7ba1\u7406\u5458\u7981\u7528"));
				return false;
			}
			return true;
		}

		private void repairHeld() {
			ItemStack tool = player.getMainHandItem();
			if (tool.isEmpty() || !tool.isDamageableItem() || tool.getMaxDamage() <= 0) {
				player.sendSystemMessage(Text.legacy("\u00a7c\u624b\u6301\u7269\u54c1\u65e0\u6cd5\u4fee\u590d"));
				return;
			}
			int max = tool.getMaxDamage();
			int current = max - tool.getDamageValue();
			if (current >= max) {
				player.sendSystemMessage(Text.legacy("\u00a7c\u5de5\u5177\u5df2\u662f\u6ee1\u8010\u4e45, \u65e0\u9700\u4fee\u590d"));
				return;
			}
			double cost = (double) (max - current) / 50.0;
			if (data.getPoints() < cost) {
				player.sendSystemMessage(Text.legacy("\u00a7c\u70b9\u6570\u4e0d\u8db3! \u9700\u8981 \u00a7e" + PlayerData.fmt(cost) + " \u00a7c\u70b9"));
				return;
			}
			data.deductPoints(cost);
			tool.setDamageValue(0);
			FunstartMod.getInstance().getPlayerDataManager().save(player);
			player.sendSystemMessage(Text.legacy("\u00a7e[Funstart] \u00a7a\u5df2\u4fee\u590d\u5de5\u5177, \u6d88\u8017 \u00a7e" + PlayerData.fmt(cost)
				+ " \u00a7a\u70b9, \u5269\u4f59 \u00a7e" + PlayerData.fmt(data.getPoints()) + " \u00a7a\u70b9"));
			player.closeContainer();
		}

		private void startAllFix() {
			int count = 0;
			double cost = 0.0;
			var inventory = player.getInventory();
			for (int i = 0; i < inventory.getContainerSize(); i++) {
				ItemStack stack = inventory.getItem(i);
				if (stack.isEmpty() || !stack.isDamageableItem()) {
					continue;
				}
				int max = stack.getMaxDamage();
				if (max <= 0) {
					continue;
				}
				int durability = max - stack.getDamageValue();
				if ((double) durability / max < 0.9) {
					count++;
					cost += (double) (max - durability) / 50.0;
				}
			}
			player.closeContainer();
			if (count == 0) {
				player.sendSystemMessage(Text.legacy("\u00a7c\u6ca1\u6709\u9700\u8981\u4fee\u590d\u7684\u7269\u54c1"));
				return;
			}
			FunstartMod.getInstance().addPendingChatAction(player.getUUID(), PendingChatType.ALL_FIX_CONFIRM, "");
			player.sendSystemMessage(Text.legacy("\u00a76\u5373\u5c06\u4fee\u590d \u00a7e" + count + " \u00a76\u4e2a\u7269\u54c1, \u5171\u6d88\u8017 \u00a7e" + PlayerData.fmt(cost) + " \u00a76\u70b9"));
			player.sendSystemMessage(Text.legacy("\u00a7a\u8f93\u5165 \u00a7e1 \u00a7a\u786e\u8ba4, \u00a7c0 \u00a7a\u53d6\u6d88"));
		}
	}

	private static ItemStack feature(FeatureFlag flag, ItemStack stack, String name, String... lore) {
		if (!FunstartMod.getInstance().getFeatureConfig().isEnabled(flag)) {
			return ItemUtil.named(Items.BARRIER, "\u00a7c\u00a7l" + flag.getDisplayName() + " \u00a77(\u5df2\u7981\u7528)",
				List.of("\u00a7c\u8be5\u529f\u80fd\u5df2\u88ab\u7ba1\u7406\u5458\u7981\u7528"));
		}
		return ItemUtil.named(stack, name, List.of(lore));
	}

	private static ItemStack feature(FeatureFlag flag, net.minecraft.world.item.Item item, String name, String... lore) {
		return feature(flag, new ItemStack(item), name, lore);
	}
}
