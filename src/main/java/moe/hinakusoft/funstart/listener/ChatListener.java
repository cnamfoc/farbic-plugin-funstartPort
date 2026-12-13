package moe.hinakusoft.funstart.listener;

import moe.hinakusoft.funstart.FunstartMod;
import moe.hinakusoft.funstart.FunstartMod.PendingChatAction;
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
			return true;
		}
		switch (action.type) {
			case TPA_RESPONSE -> handleTpaResponse(mod, player, text, action);
			case ADD_WARP -> handleAddWarp(mod, player, text);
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
