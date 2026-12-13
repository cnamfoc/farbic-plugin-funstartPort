package moe.hinakusoft.funstart.listener;

import moe.hinakusoft.funstart.FunstartMod;
import moe.hinakusoft.funstart.FunstartMod.PendingChatType;
import moe.hinakusoft.funstart.gui.GuiView;
import moe.hinakusoft.funstart.manager.RewardBagManager;
import moe.hinakusoft.funstart.model.FeatureFlag;
import moe.hinakusoft.funstart.model.PlayerData;
import moe.hinakusoft.funstart.util.ItemUtil;
import moe.hinakusoft.funstart.util.Text;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.fabricmc.fabric.api.event.player.UseItemCallback;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import java.util.List;

public final class PanelGui {
	private static final String PANEL_KEY = "funstart:panel_clock";

	private PanelGui() {
	}

	public static void registerEvents() {
		UseItemCallback.EVENT.register((player, level, hand) -> {
			if (isPanelClock(player.getItemInHand(hand)) && player instanceof ServerPlayer serverPlayer) {
				openMain(serverPlayer);
				return InteractionResult.SUCCESS_SERVER;
			}
			return InteractionResult.PASS;
		});
		UseBlockCallback.EVENT.register((player, level, hand, hit) -> {
			if (isPanelClock(player.getItemInHand(hand)) && player instanceof ServerPlayer serverPlayer) {
				openMain(serverPlayer);
				return InteractionResult.SUCCESS_SERVER;
			}
			return InteractionResult.PASS;
		});
	}

	public static ItemStack createPanelClock() {
		ItemStack stack = ItemUtil.named(Items.CLOCK, "\u00a76\u00a7l\u9762\u677f\u949f",
			List.of("\u00a77\u53f3\u952e\u6253\u5f00 Funstart \u529f\u80fd\u9762\u677f"));
		ItemUtil.setCustom(stack, PANEL_KEY, true);
		return stack;
	}

	public static boolean isPanelClock(ItemStack stack) {
		return !stack.isEmpty() && stack.getItem() == Items.CLOCK && ItemUtil.hasCustom(stack, PANEL_KEY);
	}

	public static void openMain(ServerPlayer player) {
		new MainView(player).open();
	}

	private static final class MainView extends GuiView {
		private MainView(ServerPlayer player) {
			super(player, 6);
		}

		@Override
		protected Component title() {
			return Text.legacy("\u00a78\u00a7lFunstart \u529f\u80fd\u9762\u677f");
		}

		@Override
		protected void build() {
			set(0, feature(FeatureFlag.MAIN_MENU, Items.GOLD_BLOCK, true,
				"\u00a76\u00a7lFunStart \u9762\u677f", "\u00a77\u6253\u5f00\u4e3b\u8981\u529f\u80fd\u8bbe\u7f6e", "\u00a77\u8fde\u9501\u6316\u6398 / \u8303\u56f4\u6536\u5272 / \u81ea\u52a8\u4fee\u590d\u7b49"));
			set(1, feature(FeatureFlag.WARP, Items.CRYING_OBSIDIAN, true,
				"\u00a75\u00a7l\u4f20\u9001\u70b9\u9762\u677f", "\u00a77\u4f20\u9001\u70b9\u7ba1\u7406", "\u00a77\u521b\u5efa / \u4f20\u9001 / \u5206\u4eab\u4f20\u9001\u70b9"));
			set(2, ItemUtil.playerHead(player, "\u00a7b\u00a7lTPA \u9762\u677f", List.of("\u00a77\u8bf7\u6c42\u4f20\u9001\u5230\u5176\u4ed6\u73a9\u5bb6")));
			set(3, ItemUtil.glint(ItemUtil.named(Items.END_PORTAL_FRAME, "\u00a7d\u00a7lTPAH \u9762\u677f",
				List.of("\u00a77\u9080\u8bf7\u5176\u4ed6\u73a9\u5bb6\u4f20\u9001\u5230\u4f60\u8eab\u8fb9"))));
			set(4, feature(FeatureFlag.ENCHANT, Items.ENCHANTED_BOOK, true,
				"\u00a7d\u00a7l\u6ce8\u9b54\u9644\u9b54", "\u00a77\u4e3a\u88c5\u5907\u6dfb\u52a0\u9644\u9b54", "\u00a77\u652f\u6301\u591a\u79cd\u9644\u9b54\u4e0e\u81ea\u5b9a\u4e49\u9644\u9b54"));
			set(5, feature(FeatureFlag.DISENCHANT, Items.GRINDSTONE, false,
				"\u00a7c\u00a7l\u9a71\u9b54", "\u00a77\u79fb\u9664\u7269\u54c1\u4e0a\u7684\u6307\u5b9a\u9644\u9b54", "\u00a77\u624b\u6301\u7269\u54c1\u70b9\u51fb"));
			set(6, feature(FeatureFlag.CLAIM, Items.GRASS_BLOCK, false,
				"\u00a7a\u00a7l\u9886\u5730\u7ba1\u7406", "\u00a77\u521b\u5efa/\u7ba1\u7406\u4f60\u7684\u5708\u5730"));
			set(7, ItemUtil.named(Items.CLOCK, "\u00a7a\u00a7l\u5173\u4e8e Funstart", "\u00a77\u67e5\u770b\u63d2\u4ef6\u7248\u672c\u548c\u73a9\u5bb6\u4fe1\u606f"));
			set(8, feature(FeatureFlag.MARKET, Items.GOLD_INGOT, false,
				"\u00a76\u00a7l\u5e02\u573a", "\u00a77\u6d4f\u89c8\u670d\u52a1\u5668\u5546\u5e97\u4e0e\u73a9\u5bb6\u5e02\u573a", "\u00a77\u8d2d\u4e70/\u51fa\u552e\u7269\u54c1"));

			FunstartMod mod = FunstartMod.getInstance();
			if (moe.hinakusoft.funstart.manager.ClaimManager.isOp(player)) {
				set(9, feature(FeatureFlag.ADMIN, Items.REDSTONE_BLOCK, false,
					"\u00a74\u00a7l\u7ba1\u7406\u9762\u677f", "\u00a77\u8e22\u51fa\u73a9\u5bb6 / \u5207\u6362\u6a21\u5f0f", "\u00a77\u514d\u8d39\u4f20\u9001 / TPA / TPAH"));
				set(17, feature(FeatureFlag.PRANK, Items.TNT, false,
					"\u00a75\u00a7l\u6076\u641e\u9762\u677f", "\u00a77\u9690\u8eab / \u95ea\u7535 / \u7206\u70b8", "\u00a77\u79fb\u52a8\u7269\u54c1\u680f"));
			}
			if (mod.getMarketManager().hasPendingRewards(player.getUUID())) {
				set(18, ItemUtil.named(Items.CHEST, "\u00a76\u00a7l\u9886\u53d6\u5956\u52b1",
					"\u00a77\u4f60\u6709\u5f85\u9886\u53d6\u7684\u5e02\u573a\u6536\u76ca", "\u00a7a\u70b9\u51fb\u9886\u53d6"));
			}

			set(45, ItemUtil.named(Items.CHEST, "\u00a7a\u00a7l\u65b0\u624b\u793c\u5305",
				"\u00a77\u9996\u6b21\u9886\u53d6\u53ef\u83b7\u5f97", "\u00a773\u00d7\u94dc\u952d 3\u00d7\u719f\u9cc7\u9c7c 5\u00d7\u77f3\u5934",
				"\u00a774\u00d7\u6df1\u8272\u6a61\u6728\u6811\u82d7 1\u00d7\u7cd6", "\u00a77\u5e76\u8d60\u9001 \u00a7e300 \u70b9\u6570"));
			PlayerData data = mod.getPlayerDataManager().get(player);
			set(53, ItemUtil.playerHead(player, "\u00a7b" + player.getGameProfile().name(),
				List.of("\u00a77\u2764 \u751f\u547d: \u00a7c" + String.format("%.0f", player.getHealth())
						+ "\u00a77/\u00a7c" + String.format("%.0f", player.getMaxHealth()),
					"\u00a77\ud83d\udc8e \u70b9\u6570: \u00a7b" + PlayerData.fmt(data.getPoints()))));
			fillEmpty(button(" "));
		}

		@Override
		public void onClick(int slot, int button, ContainerInput input) {
			FunstartMod mod = FunstartMod.getInstance();
			switch (slot) {
				case 0 -> {
					if (require(player, FeatureFlag.MAIN_MENU)) {
						SettingsGui.open(player);
					}
				}
				case 1 -> {
					if (require(player, FeatureFlag.WARP)) {
						WarpGui.openMain(player);
					}
				}
				case 2 -> TpaGui.openMain(player, false);
				case 3 -> TpaGui.openMain(player, true);
				case 4 -> startEnchant(player);
				case 5 -> startDisenchant(player);
				case 6 -> {
					if (require(player, FeatureFlag.CLAIM)) {
						ClaimGui.openMain(player);
					}
				}
				case 7 -> openAbout(player);
				case 8 -> {
					if (require(player, FeatureFlag.MARKET)) {
						MarketGui.openMarket(player);
					}
				}
				case 9 -> {
					if (moe.hinakusoft.funstart.manager.ClaimManager.isOp(player) && require(player, FeatureFlag.ADMIN)) {
						AdminGui.openMain(player);
					}
				}
				case 17 -> {
					if (moe.hinakusoft.funstart.manager.ClaimManager.isOp(player) && require(player, FeatureFlag.PRANK)) {
						PrankGui.openMain(player);
					}
				}
				case 18 -> MarketGui.openClaim(player);
				case 45 -> claimFirstReward(player);
				default -> {
				}
			}
		}

		private void startEnchant(ServerPlayer player) {
			if (!require(player, FeatureFlag.ENCHANT)) {
				return;
			}
			player.closeContainer();
			FunstartMod.getInstance().addPendingChatAction(player.getUUID(), PendingChatType.ENCHANT_CONFIRM, null, 600L);
			player.sendSystemMessage(Text.legacy("\u00a7d[\u9644\u9b54] \u8bf7\u624b\u6301\u8981\u9644\u9b54\u7684\u7269\u54c1, \u804a\u5929\u6846\u8f93\u5165 \u00a7ef \u00a7d\u7ee7\u7eed"));
		}

		private void startDisenchant(ServerPlayer player) {
			if (!require(player, FeatureFlag.DISENCHANT)) {
				return;
			}
			player.closeContainer();
			FunstartMod.getInstance().addPendingChatAction(player.getUUID(), PendingChatType.DISENCHANT_CONFIRM, null, 600L);
			player.sendSystemMessage(Text.legacy("\u00a7c[\u9a71\u9b54] \u8bf7\u624b\u6301\u8981\u53bb\u9a71\u9b54\u7684\u7269\u54c1, \u804a\u5929\u6846\u8f93\u5165 \u00a7ef \u00a7c\u7ee7\u7eed"));
		}

		private void claimFirstReward(ServerPlayer player) {
			RewardBagManager manager = FunstartMod.getInstance().getRewardBagManager();
			RewardBagManager.ClaimResult result = manager.claim(player, "firstReward");
			String message = switch (result) {
				case SUCCESS -> "\u00a7a\u65b0\u624b\u793c\u5305\u9886\u53d6\u6210\u529f! \u83b7\u5f97 \u00a7e300 \u70b9\u6570 \u00a7a\u548c\u591a\u79cd\u7269\u54c1";
				case ALREADY_CLAIMED -> "\u00a7c\u4f60\u5df2\u7ecf\u9886\u53d6\u8fc7\u65b0\u624b\u793c\u5305\u4e86";
				case NO_SPACE -> "\u00a7c\u80cc\u5305\u7a7a\u95f4\u4e0d\u8db3! \u8bf7\u6e05\u7406\u51fa\u7a7a\u683c";
				case NOT_FOUND -> "\u00a7c\u8be5\u793c\u5305\u4e0d\u5b58\u5728";
			};
			player.sendSystemMessage(Text.legacy("\u00a7e[Funstart] " + message));
			openMain(player);
		}
	}

	private static boolean require(ServerPlayer player, FeatureFlag flag) {
		if (!FunstartMod.getInstance().getFeatureConfig().isEnabled(flag)) {
			player.sendSystemMessage(Text.legacy("\u00a7c\u8be5\u529f\u80fd\u5df2\u88ab\u7ba1\u7406\u5458\u7981\u7528"));
			return false;
		}
		return true;
	}

	private static ItemStack feature(FeatureFlag flag, Item item, boolean enchanted, String name, String... lore) {
		if (!FunstartMod.getInstance().getFeatureConfig().isEnabled(flag)) {
			ItemStack barrier = ItemUtil.make(Items.BARRIER);
			List<String> lines = new java.util.ArrayList<>(List.of(lore));
			lines.add("");
			lines.add("\u00a7c\u8be5\u529f\u80fd\u5df2\u88ab\u7ba1\u7406\u5458\u7981\u7528");
			return ItemUtil.named(barrier, "\u00a7c\u00a7l" + flag.getDisplayName() + " \u00a77(\u5df2\u7981\u7528)", lines);
		}
		ItemStack stack = ItemUtil.named(item, name, lore);
		return enchanted ? ItemUtil.glint(stack) : stack;
	}

	private static void openAbout(ServerPlayer player) {
		new AboutView(player).open();
	}

	private static final class AboutView extends GuiView {
		private AboutView(ServerPlayer player) {
			super(player, 3);
		}

		@Override
		protected Component title() {
			return Text.legacy("\u00a78\u00a7l\u5173\u4e8e Funstart");
		}

		@Override
		protected void build() {
			String version = FabricLoader.getInstance().getModContainer(FunstartMod.MOD_ID)
				.map(container -> container.getMetadata().getVersion().getFriendlyString())
				.orElse("3.0.0");
			set(11, ItemUtil.named(Items.KNOWLEDGE_BOOK, "\u00a76\u00a7l\u63d2\u4ef6\u7248\u672c",
				"\u00a77Funstart \u00a7ev" + version, "\u00a77Fabric 26.3"));
			set(13, ItemUtil.named(Items.NAME_TAG, "\u00a7b\u00a7l\u4f60\u7684 UUID",
				"\u00a77" + player.getUUID(), "", "\u00a7c\u00a7l\u8bf7\u52ff\u5411\u4ed6\u4eba\u5206\u4eab\u4f60\u7684 UUID!"));
			set(15, ItemUtil.named(Items.SUNFLOWER, "\u00a7e\u00a7l\u611f\u8c22\u4f7f\u7528",
				"\u00a77Funstart \u529f\u80fd\u9762\u677f", "\u00a77\u4e3a\u4f60\u63d0\u4f9b\u66f4\u597d\u7684\u6e38\u620f\u4f53\u9a8c"));
			set(26, ItemUtil.named(Items.BARRIER, "\u00a7c\u5173\u95ed"));
			fillEmpty(button(" "));
		}

		@Override
		public void onClick(int slot, int button, ContainerInput input) {
			if (slot == 26) {
				player.closeContainer();
			}
		}
	}
}
