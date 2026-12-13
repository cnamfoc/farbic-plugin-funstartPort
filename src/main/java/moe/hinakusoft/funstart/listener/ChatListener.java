package moe.hinakusoft.funstart.listener;

import moe.hinakusoft.funstart.FunstartMod;
import moe.hinakusoft.funstart.FunstartMod.PendingChatAction;
import moe.hinakusoft.funstart.FunstartMod.PendingChatType;
import moe.hinakusoft.funstart.FunstartMod.TpaResponseData;
import moe.hinakusoft.funstart.manager.TpaManager;
import moe.hinakusoft.funstart.util.Text;
import net.fabricmc.fabric.api.message.v1.ServerMessageEvents;
import net.minecraft.network.chat.ChatType;
import net.minecraft.network.chat.PlayerChatMessage;
import net.minecraft.server.level.ServerPlayer;

public final class ChatListener {
	private ChatListener() {
	}

	public static void registerEvents() {
		ServerMessageEvents.ALLOW_CHAT_MESSAGE.register(ChatListener::allowChat);
	}

	private static boolean allowChat(PlayerChatMessage message, ServerPlayer player, ChatType.Bound bound) {
		String text = message.signedContent().trim();
		FunstartMod mod = FunstartMod.getInstance();
		PendingChatAction action = mod.removePendingChatAction(player.getUUID());
		if (action == null) {
			if ((text.equals("1") || text.equals("2")) && mod.getClaimManager().hasActiveSession(player.getUUID())) {
				mod.getClaimManager().handleClaimChat(player, text);
				return false;
			}
			return true;
		}
		switch (action.type) {
			case TPA_RESPONSE -> handleTpaResponse(mod, player, text, action);
			case ADD_WARP -> handleAddWarp(mod, player, text);
			case CLAIM_POSITION -> mod.getClaimManager().handleClaimChat(player, text);
			case ADD_TRUSTED -> handleAddTrusted(mod, player, text);
			case MARKET_LIST_QTY, MARKET_LIST_PRICE, MARKET_LIST_DURATION -> MarketGui.handleListingChat(player, text);
			case MARKET_BUY_QTY -> MarketGui.handleBuyChat(player, text);
			case ENCHANT_CONFIRM -> handleEnchantConfirm(player, text);
			case DISENCHANT_CONFIRM -> handleDisenchantConfirm(player, text);
			case ALL_FIX_CONFIRM -> handleAllFix(mod, player, text);
			case BANK_AMOUNT -> handleBankAmount(mod, player, text, action);
			case DATA_EDIT_CONFIRM -> handleDataEditor(player, text);
			case NBT_EDIT_CONFIRM -> handleNbtEditor(player, text);
			case NBT_ADD_KEY -> handleNbtKey(mod, player, text);
			case NBT_ADD_VALUE -> handleNbtValue(mod, player, text);
			case ADMIN_SPAWN_RADIUS_X -> handleSpawnRadius(mod, player, text, true);
			case ADMIN_SPAWN_RADIUS_Z -> handleSpawnRadius(mod, player, text, false);
			default -> player.sendSystemMessage(Text.legacy("\u00a7c\u8be5\u64cd\u4f5c\u5c1a\u672a\u5f00\u653e"));
		}
		return false;
	}

	private static void handleTpaResponse(FunstartMod mod, ServerPlayer player, String text, PendingChatAction action) {
		if (!(action.data instanceof TpaResponseData response)) {
			return;
		}
		if (!text.equals("1") && !text.equals("2")) {
			player.sendSystemMessage(Text.legacy("\u00a7c\u8bf7\u8f93\u5165 1 \u6216 2"));
			return;
		}
		TpaManager manager = mod.getTpaManager();
		TpaManager.TpaRequest request = manager.getRequestByRequester(response.requester());
		if (request == null) {
			player.sendSystemMessage(Text.legacy("\u00a7c\u8be5\u4f20\u9001\u8bf7\u6c42\u5df2\u8fc7\u671f"));
			return;
		}
		manager.removeRequest(response.requester());
		ServerPlayer requester = mod.server().getPlayerList().getPlayer(response.requester());
		if (requester == null) {
			player.sendSystemMessage(Text.legacy("\u00a7c\u5bf9\u65b9\u5df2\u79bb\u7ebf"));
			return;
		}
		if (text.equals("2")) {
			player.sendSystemMessage(Text.legacy("\u00a7e[Funstart] \u00a7c\u5df2\u62d2\u7edd"));
			requester.sendSystemMessage(Text.legacy("\u00a7e[Funstart] \u00a7b" + player.getGameProfile().name() + " \u00a7c\u5df2\u62d2\u7edd"));
			return;
		}
		TpaGui.accept(mod, player, requester, request.getType());
	}

	private static void handleAddTrusted(FunstartMod mod, ServerPlayer player, String text) {
		ServerPlayer target = mod.server().getPlayerList().getPlayerByName(text.trim());
		if (target == null || target == player) {
			player.sendSystemMessage(Text.legacy("\u00a7c\u672a\u627e\u5230\u5728\u7ebf\u73a9\u5bb6: \u00a7e" + text.trim()));
			return;
		}
		if (mod.getClaimManager().addTrusted(player.getUUID(), target.getUUID())) {
			player.sendSystemMessage(Text.legacy("\u00a7e[Funstart] \u00a7a\u5df2\u5c06 \u00a7b" + target.getGameProfile().name() + " \u00a7a\u6dfb\u52a0\u4e3a\u9886\u5730\u4fe1\u4efb\u4eba"));
			target.sendSystemMessage(Text.legacy("\u00a7e[Funstart] \u00a7b" + player.getGameProfile().name() + " \u00a7a\u5c06\u4f60\u6dfb\u52a0\u4e3a\u9886\u5730\u4fe1\u4efb\u4eba"));
		} else {
			player.sendSystemMessage(Text.legacy("\u00a7c\u6dfb\u52a0\u4fe1\u4efb\u4eba\u5931\u8d25 (\u53ef\u80fd\u4f60\u6ca1\u6709\u9886\u5730\u6216\u5df2\u5728\u4fe1\u4efb\u5217\u8868\u4e2d)"));
		}
	}
	private static void handleEnchantConfirm(ServerPlayer player, String text) {
		if (!text.equalsIgnoreCase("f")) {
			player.sendSystemMessage(Text.legacy("\u00a7c\u8bf7\u8f93\u5165 \u00a7ef \u00a7c\u4ee5\u786e\u8ba4\u9644\u9b54"));
			return;
		}
		EnchantGui.openMaterialSelection(player);
	}

	private static void handleDisenchantConfirm(ServerPlayer player, String text) {
		if (!text.equalsIgnoreCase("f")) {
			player.sendSystemMessage(Text.legacy("\u00a7c\u8bf7\u8f93\u5165 \u00a7ef \u00a7c\u4ee5\u786e\u8ba4\u9a71\u9b54"));
			return;
		}
		if (player.getMainHandItem().isEmpty()) {
			player.sendSystemMessage(Text.legacy("\u00a7c\u8bf7\u624b\u6301\u8981\u9a71\u9b54\u7684\u7269\u54c1"));
			return;
		}
		DisenchantGui.open(player);
	}

	private static void handleAllFix(FunstartMod mod, ServerPlayer player, String text) {
		if (!text.equals("1")) {
			player.sendSystemMessage(Text.legacy("\u00a7c\u5df2\u53d6\u6d88\u5168\u90e8\u4fee\u590d"));
			return;
		}
		var inventory = player.getInventory();
		double totalCost = 0.0;
		int count = 0;
		for (int i = 0; i < inventory.getContainerSize(); i++) {
			var stack = inventory.getItem(i);
			if (stack.isEmpty() || !stack.isDamageableItem()) {
				continue;
			}
			int max = stack.getMaxDamage();
			if (max <= 0) {
				continue;
			}
			int durability = max - stack.getDamageValue();
			if ((double) durability / max >= 0.9) {
				continue;
			}
			totalCost += (double) (max - durability) / 50.0;
			count++;
		}
		if (count == 0) {
			player.sendSystemMessage(Text.legacy("\u00a7c\u6ca1\u6709\u9700\u8981\u4fee\u590d\u7684\u7269\u54c1"));
			return;
		}
		var data = mod.getPlayerDataManager().get(player);
		if (data.getPoints() < totalCost) {
			player.sendSystemMessage(Text.legacy("\u00a7c\u70b9\u6570\u4e0d\u8db3! \u9700\u8981 " + moe.hinakusoft.funstart.model.PlayerData.fmt(totalCost) + " \u70b9"));
			return;
		}
		for (int i = 0; i < inventory.getContainerSize(); i++) {
			var stack = inventory.getItem(i);
			if (stack.isEmpty() || !stack.isDamageableItem()) {
				continue;
			}
			int max = stack.getMaxDamage();
			if (max <= 0) {
				continue;
			}
			int durability = max - stack.getDamageValue();
			if ((double) durability / max >= 0.9) {
				continue;
			}
			var repaired = stack.copy();
			repaired.setDamageValue(0);
			inventory.setItem(i, repaired);
		}
		data.deductPoints(totalCost);
		mod.getPlayerDataManager().save(player);
		player.containerMenu.broadcastChanges();
		player.sendSystemMessage(Text.legacy("\u00a7e[Funstart] \u00a7a\u5df2\u4fee\u590d \u00a7b" + count + " \u00a7a\u4e2a\u7269\u54c1, \u6d88\u8017 \u00a7e"
			+ moe.hinakusoft.funstart.model.PlayerData.fmt(totalCost) + " \u00a7a\u70b9, \u5269\u4f59 \u00a7e"
			+ moe.hinakusoft.funstart.model.PlayerData.fmt(data.getPoints()) + " \u00a7a\u70b9"));
	}

	private static void handleBankAmount(FunstartMod mod, ServerPlayer player, String text, PendingChatAction action) {
		if (!(action.data instanceof String uuidText)) {
			return;
		}
		java.util.UUID target;
		try {
			target = java.util.UUID.fromString(uuidText);
		} catch (IllegalArgumentException e) {
			player.sendSystemMessage(Text.legacy("\u00a7c\u76ee\u6807\u65e0\u6548"));
			return;
		}
		BankGui.handleAmount(player, text, target);
	}

	private static void handleDataEditor(ServerPlayer player, String text) {
		if (!text.equalsIgnoreCase("f")) {
			player.sendSystemMessage(Text.legacy("\u00a7c\u8bf7\u8f93\u5165 \u00a7ef \u00a7c\u4ee5\u786e\u8ba4\u6570\u636e\u4fee\u6539"));
			return;
		}
		if (player.getMainHandItem().isEmpty()) {
			player.sendSystemMessage(Text.legacy("\u00a7c\u8bf7\u624b\u6301\u8981\u4fee\u6539\u7684\u7269\u54c1"));
			return;
		}
		DataEditGui.open(player);
	}

	private static void handleNbtEditor(ServerPlayer player, String text) {
		if (!text.equalsIgnoreCase("f")) {
			player.sendSystemMessage(Text.legacy("\u00a7c\u8bf7\u8f93\u5165 \u00a7ef \u00a7c\u4ee5\u786e\u8ba4NBT\u4fee\u6539"));
			return;
		}
		if (player.getMainHandItem().isEmpty()) {
			player.sendSystemMessage(Text.legacy("\u00a7c\u8bf7\u624b\u6301\u8981\u4fee\u6539\u7684\u7269\u54c1"));
			return;
		}
		NbtEditGui.open(player);
	}

	private static void handleNbtKey(FunstartMod mod, ServerPlayer player, String text) {
		if (!text.matches("[a-zA-Z0-9_]{1,32}")) {
			player.sendSystemMessage(Text.legacy("\u00a7c\u6807\u7b7e\u540d\u5fc5\u987b\u4e3a1-32\u4e2a\u5b57\u6bcd\u6570\u5b57\u6216\u4e0b\u5212\u7ebf"));
			return;
		}
		NbtEditGui.pendingKeys().put(player.getUUID(), text);
		mod.addPendingChatAction(player.getUUID(), PendingChatType.NBT_ADD_VALUE, null);
		player.sendSystemMessage(Text.legacy("\u00a7b[NBT] \u00a7a\u8bf7\u8f93\u5165\u6807\u7b7e\u503c (\u6587\u672c):"));
		player.sendSystemMessage(Text.legacy("\u00a77\u8f93\u5165\u4efb\u610f\u5185\u5bb9\u4f5c\u4e3a\u503c, \u8f93\u5165 \u00a7ec \u00a77\u53d6\u6d88"));
	}

	private static void handleNbtValue(FunstartMod mod, ServerPlayer player, String text) {
		if (text.equalsIgnoreCase("c")) {
			NbtEditGui.pendingKeys().remove(player.getUUID());
			player.sendSystemMessage(Text.legacy("\u00a7b[NBT] \u00a7c\u5df2\u53d6\u6d88\u6dfb\u52a0\u6807\u7b7e"));
			return;
		}
		String key = NbtEditGui.pendingKeys().remove(player.getUUID());
		if (key == null) {
			player.sendSystemMessage(Text.legacy("\u00a7c\u64cd\u4f5c\u5df2\u5931\u6548, \u8bf7\u91cd\u65b0\u5f00\u59cb"));
			return;
		}
		var held = player.getMainHandItem();
		if (held.isEmpty()) {
			player.sendSystemMessage(Text.legacy("\u00a7c\u624b\u6301\u7269\u54c1\u4e0d\u80fd\u4e3a\u7a7a"));
			return;
		}
		NbtEditGui.addTag(held, key, text.trim());
		player.containerMenu.broadcastChanges();
		player.sendSystemMessage(Text.legacy("\u00a7b[NBT] \u00a7a\u5df2\u6dfb\u52a0\u6807\u7b7e: \u00a7e" + key + " \u00a77= \u00a7f" + text.trim()));
		NbtEditGui.open(player);
	}

	private static void handleSpawnRadius(FunstartMod mod, ServerPlayer player, String text, boolean xAxis) {
		int value;
		try {
			value = Integer.parseInt(text.trim());
			if (value < 0) {
				throw new NumberFormatException();
			}
		} catch (NumberFormatException e) {
			player.sendSystemMessage(Text.legacy("\u00a7c\u8bf7\u8f93\u5165\u4e00\u4e2a\u975e\u8d1f\u6574\u6570"));
			return;
		}
		if (xAxis) {
			mod.getServerSettings().setSpawnRadiusX(value);
			player.sendSystemMessage(Text.legacy("\u00a76[\u8bbe\u7f6e] \u00a7a\u51fa\u751f\u70b9X\u534a\u5f84\u5df2\u8bbe\u4e3a \u00a7e" + value + " \u00a7a\u683c"));
		} else {
			mod.getServerSettings().setSpawnRadiusZ(value);
			player.sendSystemMessage(Text.legacy("\u00a76[\u8bbe\u7f6e] \u00a7a\u51fa\u751f\u70b9Z\u534a\u5f84\u5df2\u8bbe\u4e3a \u00a7e" + value + " \u00a7a\u683c"));
		}
	}

	private static void handleAddWarp(FunstartMod mod, ServerPlayer player, String text) {
		if (text.length() < 1 || text.length() > 20) {
			player.sendSystemMessage(Text.legacy("\u00a7c\u540d\u79f0\u957f\u5ea6\u9700\u57281-20\u5b57\u4e4b\u95f4"));
			return;
		}
		if (mod.getWarpManager().warpExists(text, player.getUUID())) {
			player.sendSystemMessage(Text.legacy("\u00a7c\u5df2\u5b58\u5728\u540c\u540d\u4f20\u9001\u70b9"));
			return;
		}
		mod.getPendingWarps().remove(player.getUUID());
		WarpGui.openCreateConfirm(player, text);
	}
}
