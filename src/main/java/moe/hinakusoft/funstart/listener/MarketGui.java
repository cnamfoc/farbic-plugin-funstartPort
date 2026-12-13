package moe.hinakusoft.funstart.listener;

import moe.hinakusoft.funstart.FunstartMod;
import moe.hinakusoft.funstart.FunstartMod.PendingChatType;
import moe.hinakusoft.funstart.gui.GuiView;
import moe.hinakusoft.funstart.manager.MarketManager;
import moe.hinakusoft.funstart.model.ItemStackData;
import moe.hinakusoft.funstart.model.MarketItem;
import moe.hinakusoft.funstart.model.PlayerData;
import moe.hinakusoft.funstart.model.PlayerRank;
import moe.hinakusoft.funstart.util.ItemUtil;
import moe.hinakusoft.funstart.util.Text;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public final class MarketGui {
	private static final int PAGE_SIZE = 45;
	private static final Map<UUID, ListingSession> LISTING_SESSIONS = new ConcurrentHashMap<>();
	private static final Map<UUID, BuyingSession> BUYING_SESSIONS = new ConcurrentHashMap<>();

	private MarketGui() {
	}

	public static void openMarket(ServerPlayer player) {
		openMarket(player, 0, 0);
	}

	private static void openMarket(ServerPlayer player, int page, int filter) {
		new MarketView(player, page, filter).open();
	}

	public static void openClaim(ServerPlayer player) {
		new ClaimView(player).open();
	}

	public static void cleanup(UUID uuid) {
		LISTING_SESSIONS.remove(uuid);
		BUYING_SESSIONS.remove(uuid);
	}

	public static void handleListingChat(ServerPlayer player, String message) {
		UUID uuid = player.getUUID();
		ListingSession session = LISTING_SESSIONS.computeIfAbsent(uuid, ignored -> new ListingSession());
		String text = message.trim();
		if (session.step == 0) {
			int quantity;
			try {
				quantity = Integer.parseInt(text);
			} catch (NumberFormatException e) {
				player.sendSystemMessage(Text.legacy("\u00a7c\u8bf7\u8f93\u5165\u6709\u6548\u6570\u5b57"));
				return;
			}
			if (quantity <= 0) {
				LISTING_SESSIONS.remove(uuid);
				player.sendSystemMessage(Text.legacy("\u00a7c\u5df2\u53d6\u6d88\u4e0a\u67b6"));
				return;
			}
			ItemStack held = player.getMainHandItem();
			if (held.isEmpty()) {
				LISTING_SESSIONS.remove(uuid);
				player.sendSystemMessage(Text.legacy("\u00a7c\u8bf7\u624b\u6301\u8981\u51fa\u552e\u7684\u7269\u54c1"));
				return;
			}
			if (held.getCount() < quantity) {
				LISTING_SESSIONS.remove(uuid);
				player.sendSystemMessage(Text.legacy("\u00a7c\u4f60\u6ca1\u6709\u8db3\u591f\u7684\u7269\u54c1"));
				return;
			}
			session.item = held.copyWithCount(quantity);
			session.snbt = ItemUtil.key(held);
			session.quantity = quantity;
			session.step = 1;
			player.sendSystemMessage(Text.legacy(FunstartMod.getInstance().getMarketManager().getMarketPriceInfo(session.snbt)));
			player.sendSystemMessage(Text.legacy("\u00a76\u8bf7\u8f93\u5165\u6bcf\u4e2a\u7684\u4ef7\u683c (\u70b9\u6570):"));
			FunstartMod.getInstance().addPendingChatAction(uuid, PendingChatType.MARKET_LIST_PRICE, null, 600L);
		} else if (session.step == 1) {
			double price;
			try {
				price = Double.parseDouble(text);
			} catch (NumberFormatException e) {
				player.sendSystemMessage(Text.legacy("\u00a7c\u8bf7\u8f93\u5165\u6709\u6548\u6570\u5b57"));
				return;
			}
			if (price <= 0) {
				LISTING_SESSIONS.remove(uuid);
				player.sendSystemMessage(Text.legacy("\u00a7c\u5df2\u53d6\u6d88\u4e0a\u67b6"));
				return;
			}
			session.pricePerUnit = price;
			session.step = 2;
			player.sendSystemMessage(Text.legacy("\u00a76\u8bf7\u8f93\u5165\u6302\u552e\u65f6\u957f (\u5c0f\u65f6, \u53ea\u80fd\u4e3a 12 \u6216 24):"));
			FunstartMod.getInstance().addPendingChatAction(uuid, PendingChatType.MARKET_LIST_DURATION, null, 600L);
		} else if (session.step == 2) {
			long hours;
			try {
				hours = Long.parseLong(text);
			} catch (NumberFormatException e) {
				player.sendSystemMessage(Text.legacy("\u00a7c\u8bf7\u8f93\u5165\u6709\u6548\u6570\u5b57 (12 \u6216 24)"));
				return;
			}
			if (hours != 12 && hours != 24) {
				player.sendSystemMessage(Text.legacy("\u00a7c\u4e0a\u67b6\u65f6\u957f\u53ea\u80fd\u4e3a 12 \u6216 24 \u5c0f\u65f6, \u8bf7\u91cd\u65b0\u8f93\u5165:"));
				return;
			}
			session.durationHours = hours;
			double fee = hours == 12 ? 2.5 : 5.0;
			player.sendSystemMessage(Text.legacy("\u00a76[\u5e02\u573a] \u4e0a\u67b6\u786e\u8ba4:"));
			player.sendSystemMessage(Text.legacy("\u00a77\u7269\u54c1: \u00a7e" + ItemUtil.itemName(session.item) + " \u00a77\u00d7 \u00a7e" + session.quantity));
			player.sendSystemMessage(Text.legacy("\u00a77\u5355\u4ef7: \u00a7e" + String.format("%.1f", session.pricePerUnit) + " \u00a77\u70b9\u6570"));
			player.sendSystemMessage(Text.legacy("\u00a77\u65f6\u957f: \u00a7e" + hours + " \u00a77\u5c0f\u65f6"));
			player.sendSystemMessage(Text.legacy("\u00a77\u624b\u7eed\u8d39: \u00a7e" + fee + "%"));
			player.sendSystemMessage(Text.legacy("\u00a77\u8f93\u5165 \u00a7ayes \u00a77\u786e\u8ba4\u4e0a\u67b6\uff0c\u8f93\u5165 \u00a7cno \u00a77\u53d6\u6d88:"));
			session.step = 3;
			FunstartMod.getInstance().addPendingChatAction(uuid, PendingChatType.MARKET_LIST_DURATION, null, 600L);
		} else if (session.step == 3) {
			if (text.equalsIgnoreCase("yes") || text.equalsIgnoreCase("y")) {
				ItemStack held = player.getMainHandItem();
				if (held.isEmpty() || !ItemStack.isSameItemSameComponents(held, session.item)) {
					player.sendSystemMessage(Text.legacy("\u00a7c\u7269\u54c1\u5df2\u53d8\u66f4\uff0c\u4e0a\u67b6\u53d6\u6d88"));
					LISTING_SESSIONS.remove(uuid);
					return;
				}
				if (held.getCount() < session.quantity) {
					player.sendSystemMessage(Text.legacy("\u00a7c\u4f60\u6ca1\u6709\u8db3\u591f\u7684\u7269\u54c1"));
					LISTING_SESSIONS.remove(uuid);
					return;
				}
				held.shrink(session.quantity);
				if (held.isEmpty()) {
					player.getInventory().setSelectedItem(ItemStack.EMPTY);
				}
				double fee = session.durationHours == 12 ? 2.5 : 5.0;
				MarketItem listing = MarketItem.createPlayerListing(uuid, player.getGameProfile().name(),
					new ItemStackData(session.item), session.pricePerUnit, session.quantity,
					session.durationHours, fee);
				FunstartMod.getInstance().getMarketManager().addItem(listing);
				player.sendSystemMessage(Text.legacy("\u00a7a[\u5e02\u573a] \u4e0a\u67b6\u6210\u529f! \u00a7e" + session.quantity
					+ " \u00a7a\u4e2a " + ItemUtil.itemName(session.item) + " \u00a7e"
					+ String.format("%.1f", session.pricePerUnit) + " \u00a7a\u70b9\u6570/\u4e2a \u00a77(\u624b\u7eed\u8d39" + fee + "%)"));
			} else {
				player.sendSystemMessage(Text.legacy("\u00a7c\u5df2\u53d6\u6d88\u4e0a\u67b6"));
			}
			LISTING_SESSIONS.remove(uuid);
		}
	}

	public static void handleBuyChat(ServerPlayer player, String message) {
		UUID uuid = player.getUUID();
		BuyingSession session = BUYING_SESSIONS.get(uuid);
		if (session == null) {
			player.sendSystemMessage(Text.legacy("\u00a7c\u8d2d\u4e70\u5df2\u8d85\u65f6\uff0c\u8bf7\u91cd\u65b0\u9009\u62e9\u7269\u54c1"));
			return;
		}
		int quantity;
		try {
			quantity = Integer.parseInt(message.trim());
		} catch (NumberFormatException e) {
			player.sendSystemMessage(Text.legacy("\u00a7c\u8bf7\u8f93\u5165\u6709\u6548\u6570\u5b57"));
			return;
		}
		if (quantity <= 0) {
			BUYING_SESSIONS.remove(uuid);
			player.sendSystemMessage(Text.legacy("\u00a7c\u5df2\u53d6\u6d88\u8d2d\u4e70"));
			return;
		}
		MarketItem item = session.marketItem;
		if (item.getStock() <= 0) {
			BUYING_SESSIONS.remove(uuid);
			player.sendSystemMessage(Text.legacy("\u00a7c\u8be5\u7269\u54c1\u5df2\u552e\u7f44"));
			return;
		}
		PlayerData data = FunstartMod.getInstance().getPlayerDataManager().get(player);
		int maxAfford = (int) (data.getPoints() / item.getCurrentPrice());
		quantity = Math.min(quantity, Math.min(item.getStock(), maxAfford));
		if (quantity <= 0) {
			BUYING_SESSIONS.remove(uuid);
			player.sendSystemMessage(Text.legacy("\u00a7c\u70b9\u6570\u4e0d\u8db3"));
			return;
		}
		session.quantity = quantity;
		FunstartMod.getInstance().removePendingChatAction(uuid);
		new ConfirmView(player, session).open();
	}

	private static List<MarketItem> filtered(MarketManager manager, int filter) {
		return filter == 1 ? manager.getPlayerListings() : filter == 2 ? manager.getOpShopItems() : manager.getItems();
	}

	private static boolean hasFreeSlot(ServerPlayer player) {
		var inventory = player.getInventory();
		for (int i = 0; i < 36; i++) {
			if (inventory.getItem(i).isEmpty()) {
				return true;
			}
		}
		return false;
	}

	private static void giveItem(ServerPlayer player, ItemStack stack) {
		if (!player.getInventory().add(stack)) {
			net.minecraft.world.entity.item.ItemEntity entity = new net.minecraft.world.entity.item.ItemEntity(
				player.level(), player.getX(), player.getY(), player.getZ(), stack);
			player.level().addFreshEntity(entity);
		}
	}

	private static final class MarketView extends GuiView {
		private final int page;
		private final int filter;
		private List<MarketItem> displayed;

		private MarketView(ServerPlayer player, int page, int filter) {
			super(player, 6);
			this.page = Math.max(0, page);
			this.filter = filter;
		}

		@Override
		protected Component title() {
			String label = filter == 1 ? "\u00a7b\u73a9\u5bb6" : filter == 2 ? "\u00a76\u670d\u52a1\u5668" : "\u00a7a\u5168\u90e8";
			return Text.legacy("\u00a76\u5e02\u573a " + label + " \u00a77(\u7b2c" + (page + 1) + "\u9875)");
		}

		@Override
		protected void build() {
			MarketManager manager = FunstartMod.getInstance().getMarketManager();
			boolean changed = false;
			for (MarketItem item : new ArrayList<>(manager.getItems())) {
				if (item.getType() == MarketItem.Type.PLAYER_LISTING && item.getStock() <= 0) {
					manager.delistPlayerListing(item);
					changed = true;
				}
			}
			displayed = new ArrayList<>(filtered(manager, filter));
			int start = page * PAGE_SIZE;
			for (int i = 0; i < PAGE_SIZE && start + i < displayed.size(); i++) {
				MarketItem item = displayed.get(start + i);
				ItemStack display = item.getItemData().toItemStack();
				if (display.isEmpty()) {
					display = ItemUtil.make(Items.BARRIER);
				} else {
					display = display.copyWithCount(1);
				}
				List<String> lore = new ArrayList<>();
				lore.add("");
				if (item.getType() == MarketItem.Type.OP_SHOP) {
					lore.add("\u00a76\u00a7l[\u670d\u52a1\u5668\u5546\u5e97]");
				} else {
					lore.add("\u00a7b\u00a7l[\u73a9\u5bb6\u51fa\u552e] \u00a77" + item.getSellerName());
				}
				lore.add("\u00a77\u4ef7\u683c: \u00a7e" + String.format("%.1f", item.getCurrentPrice()) + " \u00a77\u70b9\u6570/\u4e2a");
				lore.add("\u00a77\u5e93\u5b58: \u00a7e" + item.getStock() + " \u00a77\u4e2a");
				if (item.getPriceUpCount() > 0 || item.getPriceDownCount() > 0) {
					lore.add("\u00a77\u2191\u6da8: \u00a7c" + item.getPriceUpCount() + "\u00a77/3  \u2193\u964d: \u00a7a" + item.getPriceDownCount() + "\u00a77/3");
				}
				if (item.getType() == MarketItem.Type.OP_SHOP) {
					lore.add("\u00a77\u57fa\u7840\u4ef7: \u00a7e" + String.format("%.1f", item.getBasePrice()));
					lore.add("\u00a7a\u5de6\u952e\u8d2d\u4e70");
				} else {
					long remaining = item.getExpireTime() > 0 ? (item.getExpireTime() - System.currentTimeMillis()) / 3_600_000L : -1;
					if (remaining > 0) {
						lore.add("\u00a77\u5269\u4f59: \u00a7e" + remaining + " \u00a77\u5c0f\u65f6");
					}
					if (item.getSellerId().equals(player.getUUID())) {
						lore.add("\u00a7c\u53f3\u952e\u4e0b\u67b6");
					} else {
						lore.add("\u00a7a\u5de6\u952e\u8d2d\u4e70");
					}
				}
				set(i, ItemUtil.named(display, "\u00a7f" + ItemUtil.itemName(item.getItemData().toItemStack()), lore));
			}
			int totalPages = Math.max(1, (displayed.size() + PAGE_SIZE - 1) / PAGE_SIZE);
			int current = Math.min(page, totalPages - 1);
			if (current > 0) {
				set(45, ItemUtil.named(Items.ARROW, "\u00a7a\u4e0a\u4e00\u9875"));
			}
			set(46, ItemUtil.named(Items.COMPASS, "\u00a7e\u7b5b\u9009\u5668",
				"\u00a77\u5de6\u952e\u5207\u6362\u7b5b\u9009\u6a21\u5f0f", "\u00a77\u5168\u90e8 | \u73a9\u5bb6 | \u670d\u52a1\u5668"));
			set(48, ItemUtil.named(Items.CHEST, "\u00a76\u00a7l\u9886\u53d6\u5956\u52b1", "\u00a77\u9886\u53d6\u5f85\u9886\u7684\u70b9\u6570\u548c\u7269\u54c1"));
			set(49, ItemUtil.named(Items.HOPPER, "\u00a7e\u00a7l\u4e0a\u67b6\u7269\u54c1", "\u00a77\u624b\u6301\u8981\u51fa\u552e\u7684\u7269\u54c1", "\u00a77\u6309\u7167\u63d0\u793a\u64cd\u4f5c"));
			set(50, ItemUtil.named(Items.BARRIER, "\u00a7c\u5173\u95ed"));
			if (current + 1 < totalPages) {
				set(53, ItemUtil.named(Items.ARROW, "\u00a7a\u4e0b\u4e00\u9875"));
			}
			fillEmpty(button(" "));
		}

		@Override
		public void onClick(int slot, int button, ContainerInput input) {
			if (slot >= 0 && slot < PAGE_SIZE) {
				int index = page * PAGE_SIZE + slot;
				if (displayed == null || index >= displayed.size()) {
					return;
				}
				MarketItem item = displayed.get(index);
				if (button == 1) {
					rightClick(item);
				} else {
					leftClick(item);
				}
				return;
			}
			switch (slot) {
				case 45 -> openMarket(player, page - 1, filter);
				case 46 -> openMarket(player, 0, (filter + 1) % 3);
				case 48 -> openClaim(player);
				case 49 -> {
					player.closeContainer();
					LISTING_SESSIONS.remove(player.getUUID());
					FunstartMod.getInstance().addPendingChatAction(player.getUUID(), PendingChatType.MARKET_LIST_QTY, null, 600L);
					player.sendSystemMessage(Text.legacy("\u00a76[\u5e02\u573a] \u8bf7\u8f93\u5165\u4e0a\u67b6\u6570\u91cf:"));
				}
				case 50 -> player.closeContainer();
				case 53 -> openMarket(player, page + 1, filter);
				default -> {
				}
			}
		}

		private void rightClick(MarketItem item) {
			if (item.getType() != MarketItem.Type.PLAYER_LISTING) {
				return;
			}
			if (!item.getSellerId().equals(player.getUUID())) {
				player.sendSystemMessage(Text.legacy("\u00a7c\u8fd9\u4e0d\u662f\u4f60\u4e0a\u67b6\u7684\u7269\u54c1"));
				return;
			}
			int returned = item.getStock();
			FunstartMod.getInstance().getMarketManager().delistPlayerListing(item);
			player.sendSystemMessage(Text.legacy("\u00a7a[\u5e02\u573a] \u5df2\u4e0b\u67b6 " + ItemUtil.itemName(item.getItemData().toItemStack())
				+ " \u00a7e(" + returned + " \u00a7a\u4e2a\u5df2\u8fd4\u8fd8\u5230\u5f85\u9886\u53d6)"));
			openMarket(player, page, filter);
		}

		private void leftClick(MarketItem item) {
			if (item.getStock() <= 0) {
				player.sendSystemMessage(Text.legacy("\u00a7c\u8be5\u7269\u54c1\u5df2\u552e\u7f44"));
				return;
			}
			if (item.getType() == MarketItem.Type.PLAYER_LISTING && item.getSellerId().equals(player.getUUID())) {
				player.sendSystemMessage(Text.legacy("\u00a7c\u4e0d\u80fd\u8d2d\u4e70\u81ea\u5df1\u7684\u7269\u54c1"));
				return;
			}
			PlayerData data = FunstartMod.getInstance().getPlayerDataManager().get(player);
			int maxBuy = Math.min(item.getStock(), (int) (data.getPoints() / item.getCurrentPrice()));
			if (maxBuy <= 0) {
				player.sendSystemMessage(Text.legacy("\u00a7c\u70b9\u6570\u4e0d\u8db3\uff0c\u65e0\u6cd5\u8d2d\u4e70\u8be5\u7269\u54c1"));
				return;
			}
			BuyingSession session = new BuyingSession(item);
			BUYING_SESSIONS.put(player.getUUID(), session);
			player.closeContainer();
			FunstartMod.getInstance().addPendingChatAction(player.getUUID(), PendingChatType.MARKET_BUY_QTY, null, 600L);
			player.sendSystemMessage(Text.legacy("\u00a76[\u5e02\u573a] " + ItemUtil.itemName(item.getItemData().toItemStack())
				+ " \u00a7e" + String.format("%.1f", item.getCurrentPrice()) + " \u00a76\u70b9\u6570/\u4e2a"));
			player.sendSystemMessage(Text.legacy("\u00a76\u8bf7\u8f93\u5165\u8d2d\u4e70\u6570\u91cf (\u6700\u591a \u00a7e" + maxBuy + " \u00a76\u4e2a, 0=\u53d6\u6d88):"));
		}
	}

	private static final class ConfirmView extends GuiView {
		private final BuyingSession session;

		private ConfirmView(ServerPlayer player, BuyingSession session) {
			super(player, 3);
			this.session = session;
		}

		@Override
		protected Component title() {
			return Text.legacy("\u00a76\u786e\u8ba4\u8d2d\u4e70");
		}

		@Override
		protected void build() {
			MarketItem item = session.marketItem;
			double total = item.getCurrentPrice() * session.quantity;
			ItemStack display = item.getItemData().toItemStack().copyWithCount(1);
			ItemUtil.appendLore(display, List.of("", "\u00a77\u6570\u91cf: \u00a7e" + session.quantity,
				"\u00a77\u5355\u4ef7: \u00a7e" + String.format("%.1f", item.getCurrentPrice()),
				"\u00a77\u603b\u4ef7: \u00a7e" + String.format("%.1f", total)));
			set(4, display);
			set(11, ItemUtil.named(Items.DYE.lime(), "\u00a7a\u00a7l\u786e\u8ba4\u8d2d\u4e70",
				"\u00a77\u8d2d\u4e70 \u00a7e" + session.quantity + " \u00a77\u4e2a", "\u00a77\u82b1\u8d39 \u00a7e" + String.format("%.1f", total) + " \u00a77\u70b9\u6570"));
			set(15, ItemUtil.named(Items.DYE.red(), "\u00a7c\u53d6\u6d88"));
			set(22, ItemUtil.named(Items.PAPER, "\u00a7e\u8d2d\u4e70\u8be6\u60c5",
				"\u00a77\u7269\u54c1: " + ItemUtil.itemName(item.getItemData().toItemStack()),
				"\u00a77\u5356\u5bb6: " + item.getSellerName(),
				"\u00a77\u6570\u91cf: \u00a7e" + session.quantity,
				"\u00a77\u603b\u4ef7: \u00a7e" + String.format("%.1f", total)));
			set(26, ItemUtil.named(Items.BARRIER, "\u00a7c\u53d6\u6d88"));
			fillEmpty(button(" "));
		}

		@Override
		public void onClick(int slot, int button, ContainerInput input) {
			if (slot == 11) {
				player.closeContainer();
				purchase(player, session);
			} else if (slot == 15 || slot == 26) {
				player.closeContainer();
				BUYING_SESSIONS.remove(player.getUUID());
				player.sendSystemMessage(Text.legacy("\u00a7c\u5df2\u53d6\u6d88\u8d2d\u4e70"));
			}
		}
	}

	private static final class ClaimView extends GuiView {
		private ClaimView(ServerPlayer player) {
			super(player, 3);
		}

		@Override
		protected Component title() {
			return Text.legacy("\u00a76\u9886\u53d6\u5956\u52b1");
		}

		@Override
		protected void build() {
			MarketManager manager = FunstartMod.getInstance().getMarketManager();
			double points = manager.getPendingPointsTotal(player.getUUID());
			int items = manager.getPendingItemCount(player.getUUID());
			set(11, ItemUtil.named(Items.GOLD_INGOT, "\u00a76\u00a7l\u9886\u53d6\u70b9\u6570",
				points > 0 ? "\u00a77\u5f85\u9886\u53d6: \u00a7e" + String.format("%.1f", points) + " \u00a77\u70b9\u6570" : "\u00a77\u6682\u65e0\u5f85\u9886\u70b9\u6570",
				points > 0 ? "\u00a7a\u70b9\u51fb\u9886\u53d6" : "\u00a77\u65e0"));
			set(13, ItemUtil.named(Items.CHEST, "\u00a76\u00a7l\u9886\u53d6\u7269\u54c1",
				items > 0 ? "\u00a77\u5f85\u9886\u53d6: \u00a7e" + items + " \u00a77\u4e2a\u7269\u54c1" : "\u00a77\u6682\u65e0\u5f85\u9886\u7269\u54c1",
				items > 0 ? "\u00a7a\u70b9\u51fb\u9010\u4e2a\u9886\u53d6" : "\u00a77\u65e0"));
			set(22, ItemUtil.named(Items.PAPER, "\u00a7e\u9886\u53d6\u8bf4\u660e",
				"\u00a77- \u51fa\u552e\u7269\u54c1\u6240\u5f97\u70b9\u6570(\u5356\u5bb6\u79bb\u7ebf\u65f6\u6682\u5b58)",
				"\u00a77- \u8fc7\u671f\u4e0b\u67b6\u7269\u54c1\u6682\u5b58\u4e8e\u6b64",
				"\u00a77- \u9886\u53d6\u7269\u54c1\u65f6\u80cc\u5305\u6ee1\u5219\u7559\u5728\u5f85\u9886"));
			set(26, ItemUtil.named(Items.ARROW, "\u00a7a\u8fd4\u56de\u5e02\u573a"));
			set(18, ItemUtil.named(Items.BARRIER, "\u00a7c\u5173\u95ed"));
			fillEmpty(button(" "));
		}

		@Override
		public void onClick(int slot, int button, ContainerInput input) {
			MarketManager manager = FunstartMod.getInstance().getMarketManager();
			if (slot == 11) {
				double amount = manager.claimPendingPoints(player.getUUID());
				if (amount > 0) {
					PlayerData data = FunstartMod.getInstance().getPlayerDataManager().get(player);
					data.addPoints(amount);
					FunstartMod.getInstance().getPlayerDataManager().save(player);
					player.sendSystemMessage(Text.legacy("\u00a7a[\u5e02\u573a] \u5df2\u9886\u53d6 \u00a7e" + String.format("%.1f", amount) + " \u00a7a\u70b9\u6570"));
				} else {
					player.sendSystemMessage(Text.legacy("\u00a7c\u6ca1\u6709\u5f85\u9886\u53d6\u7684\u70b9\u6570"));
				}
				openClaim(player);
			} else if (slot == 13) {
				ItemStackData data = manager.claimOnePendingItem(player.getUUID());
				if (data == null) {
					player.sendSystemMessage(Text.legacy("\u00a7c\u6ca1\u6709\u5f85\u9886\u53d6\u7684\u7269\u54c1"));
				} else if (!hasFreeSlot(player)) {
					manager.addPendingItem(player.getUUID(), data);
					player.sendSystemMessage(Text.legacy("\u00a7c\u80cc\u5305\u5df2\u6ee1\uff0c\u7269\u54c1\u7559\u5728\u5f85\u9886\u53d6\u4e2d"));
				} else {
					ItemStack item = data.toItemStack();
					giveItem(player, item);
					player.sendSystemMessage(Text.legacy("\u00a7a[\u5e02\u573a] \u5df2\u9886\u53d6 \u00a7e" + ItemUtil.itemName(item) + " \u00a7a\u00d7" + item.getCount()));
				}
				openClaim(player);
			} else if (slot == 26) {
				openMarket(player);
			} else if (slot == 18) {
				player.closeContainer();
			}
		}
	}

	private static void purchase(ServerPlayer player, BuyingSession session) {
		MarketItem item = session.marketItem;
		MarketManager manager = FunstartMod.getInstance().getMarketManager();
		if (item.getStock() <= 0 || !manager.getItems().contains(item)) {
			player.sendSystemMessage(Text.legacy("\u00a7c\u8be5\u7269\u54c1\u5df2\u4e0b\u67b6"));
			BUYING_SESSIONS.remove(player.getUUID());
			return;
		}
		PlayerData data = FunstartMod.getInstance().getPlayerDataManager().get(player);
		int quantity = Math.min(session.quantity, item.getStock());
		int maxAfford = (int) (data.getPoints() / item.getCurrentPrice());
		quantity = Math.min(quantity, maxAfford);
		if (quantity <= 0 || !hasFreeSlot(player)) {
			player.sendSystemMessage(Text.legacy("\u00a7c\u5e93\u5b58\u4e0d\u8db3\u3001\u70b9\u6570\u4e0d\u8db3\u6216\u80cc\u5305\u5df2\u6ee1"));
			BUYING_SESSIONS.remove(player.getUUID());
			return;
		}
		double totalCost = item.getCurrentPrice() * quantity;
		data.deductPoints(totalCost);
		ItemStack bought = item.getItemData().toItemStack().copyWithCount(quantity);
		giveItem(player, bought);
		item.setStock(item.getStock() - quantity);
		item.setSoldQuantity(item.getSoldQuantity() + quantity);
		String snbt = MarketManager.itemKey(item.getItemData());
		manager.recordTrade(snbt, item.getCurrentPrice());

		if (item.getType() == MarketItem.Type.PLAYER_LISTING) {
			double fee = item.getFeePercent();
			double lastPrice = manager.getLastTradePrice(snbt);
			if (lastPrice > 0 && item.getCurrentPrice() > lastPrice * 1.5) {
				double ratio = item.getCurrentPrice() / lastPrice;
				int overSteps = (int) ((ratio - 1.0) / 0.5);
				fee = Math.min(fee + overSteps * 4.5, 50.0);
			}
			double sellerEarn = totalCost * (1 - fee / 100.0);
			ServerPlayer seller = FunstartMod.getInstance().server().getPlayerList().getPlayer(item.getSellerId());
			if (seller != null) {
				PlayerData sellerData = FunstartMod.getInstance().getPlayerDataManager().get(seller);
				sellerData.addPoints(sellerEarn);
				FunstartMod.getInstance().getPlayerDataManager().save(seller);
				seller.sendSystemMessage(Text.legacy("\u00a7e[\u5e02\u573a] \u00a7a\u4f60\u7684\u7269\u54c1\u5df2\u552e\u51fa \u00a7e" + quantity
					+ " \u00a7a\u4e2a, \u83b7\u5f97 \u00a7e" + String.format("%.1f", sellerEarn) + " \u00a7a\u70b9\u6570 (\u624b\u7eed\u8d39" + String.format("%.1f", fee) + "%)"));
			} else {
				manager.addPendingPoints(item.getSellerId(), sellerEarn);
			}
		}
		if (item.getType() == MarketItem.Type.PLAYER_LISTING && item.getStock() <= 0) {
			manager.delistPlayerListing(item);
		}
		manager.save();
		player.sendSystemMessage(Text.legacy("\u00a7a[\u5e02\u573a] \u8d2d\u4e70\u6210\u529f! \u00a7e" + quantity + " \u00a7a\u4e2a "
			+ ItemUtil.itemName(bought) + " \u00a7e" + String.format("%.1f", totalCost) + " \u00a7a\u70b9\u6570"));
		distributeShare(totalCost);
		BUYING_SESSIONS.remove(player.getUUID());
	}

	private static void distributeShare(double totalCost) {
		double share = totalCost * 0.012;
		if (share <= 0) {
			return;
		}
		List<ServerPlayer> zanzhu = new ArrayList<>();
		for (ServerPlayer online : FunstartMod.getInstance().server().getPlayerList().getPlayers()) {
			PlayerRank rank = FunstartMod.getInstance().getRankManager().getRank(online.getUUID());
			if (rank != null && rank.getType() == PlayerRank.RankType.ZANZHU) {
				zanzhu.add(online);
			}
		}
		List<ServerPlayer> receivers = zanzhu.isEmpty()
			? new ArrayList<>(FunstartMod.getInstance().server().getPlayerList().getPlayers())
			: zanzhu;
		if (receivers.isEmpty()) {
			return;
		}
		double each = share / receivers.size();
		for (ServerPlayer online : receivers) {
			PlayerData data = FunstartMod.getInstance().getPlayerDataManager().get(online);
			if (!data.canEarnZanzhuToday()) {
				continue;
			}
			double earn = Math.min(each, 120 - data.getZanzhuDailyPoints());
			if (earn > 0) {
				data.addPoints(earn);
				data.setZanzhuDailyPoints(data.getZanzhuDailyPoints() + earn);
				online.sendSystemMessage(Text.legacy("\u00a7e[\u5e02\u573a] \u00a7a\u6536\u5230\u5206\u7ea2 \u00a7e" + String.format("%.1f", earn) + " \u00a7a\u70b9\u6570"));
			}
		}
	}

	private static final class ListingSession {
		private ItemStack item = ItemStack.EMPTY;
		private String snbt = "";
		private int quantity;
		private double pricePerUnit;
		private long durationHours;
		private int step;
	}

	private static final class BuyingSession {
		private final MarketItem marketItem;
		private int quantity;

		private BuyingSession(MarketItem marketItem) {
			this.marketItem = marketItem;
		}
	}
}
