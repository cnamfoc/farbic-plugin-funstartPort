package moe.hinakusoft.funstart.listener;

import moe.hinakusoft.funstart.FunstartMod;
import moe.hinakusoft.funstart.FunstartMod.PendingChatType;
import moe.hinakusoft.funstart.FunstartMod.TpaResponseData;
import moe.hinakusoft.funstart.gui.GuiView;
import moe.hinakusoft.funstart.manager.BackTeleportUtil;
import moe.hinakusoft.funstart.manager.TpaManager;
import moe.hinakusoft.funstart.util.ItemUtil;
import moe.hinakusoft.funstart.util.Text;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.item.Items;

import java.util.ArrayList;
import java.util.List;

public final class TpaGui {
	private TpaGui() {
	}

	public static void openMain(ServerPlayer player, boolean isHere) {
		new MainView(player, isHere).open();
	}

	public static void openPending(ServerPlayer player, boolean isHere) {
		new PendingView(player, isHere).open();
	}

	public static void accept(FunstartMod mod, ServerPlayer responder, ServerPlayer requester, TpaManager.TpaType type) {
		mod.getTpaManager().removeRequest(requester.getUUID());
		mod.removePendingChatAction(responder.getUUID(), PendingChatType.TPA_RESPONSE);
		if (type == TpaManager.TpaType.TPAH) {
			responder.teleportTo(requester.level(), requester.getX(), requester.getY(), requester.getZ(),
				java.util.Set.of(), requester.getYRot(), requester.getXRot(), false);
			responder.sendSystemMessage(Text.legacy("\u00a7e[Funstart] \u00a7a\u5df2\u4f20\u9001\u5230 \u00a7b" + requester.getGameProfile().name() + " \u00a7a\u8eab\u8fb9"));
			requester.sendSystemMessage(Text.legacy("\u00a7e[Funstart] \u00a7b" + responder.getGameProfile().name() + " \u00a7a\u5df2\u63a5\u53d7\u9080\u8bf7, \u4f20\u9001\u81f3\u4f60\u8eab\u8fb9"));
		} else {
			requester.teleportTo(responder.level(), responder.getX(), responder.getY(), responder.getZ(),
				java.util.Set.of(), responder.getYRot(), responder.getXRot(), false);
			responder.sendSystemMessage(Text.legacy("\u00a7e[Funstart] \u00a7a\u5df2\u540c\u610f\u4f20\u9001\u8bf7\u6c42"));
			requester.sendSystemMessage(Text.legacy("\u00a7e[Funstart] \u00a7a\u5df2\u4f20\u9001\u81f3 \u00a7b" + responder.getGameProfile().name() + " \u00a7a\u8eab\u8fb9"));
		}
	}

	public static void reject(FunstartMod mod, ServerPlayer responder, TpaManager.TpaRequest request) {
		mod.getTpaManager().removeRequest(request.getRequester());
		mod.removePendingChatAction(responder.getUUID(), PendingChatType.TPA_RESPONSE);
		responder.sendSystemMessage(Text.legacy("\u00a7e[Funstart] \u00a7c\u5df2\u62d2\u7edd"));
		ServerPlayer requester = mod.server().getPlayerList().getPlayer(request.getRequester());
		if (requester != null) {
			requester.sendSystemMessage(Text.legacy("\u00a7e[Funstart] \u00a7b" + responder.getGameProfile().name() + " \u00a7c\u5df2\u62d2\u7edd"));
		}
	}

	private static final class MainView extends GuiView {
		private final boolean isHere;
		private final List<ServerPlayer> online;

		private MainView(ServerPlayer player, boolean isHere) {
			super(player, 6);
			this.isHere = isHere;
			this.online = new ArrayList<>(player.level().getServer().getPlayerList().getPlayers());
			this.online.remove(player);
		}

		@Override
		protected Component title() {
			return Text.legacy(isHere ? "\u00a78\ud83d\udce9 TPAH - \u9080\u8bf7\u4f20\u9001" : "\u00a78\ud83d\udce9 TPA - \u8bf7\u6c42\u4f20\u9001");
		}

		@Override
		protected void build() {
			int slot = 0;
			for (ServerPlayer target : online) {
				if (slot >= 45) {
					break;
				}
				set(slot++, ItemUtil.playerHead(target, "\u00a7b" + target.getGameProfile().name(), List.of()));
			}
			set(45, ItemUtil.named(Items.CONCRETE.lime(), "\u00a7a\u00a7l\u540c\u610f\u4f20\u9001\u8bf7\u6c42", "\u00a77\u70b9\u51fb\u540c\u610f\u5f53\u524d\u4f20\u9001\u8bf7\u6c42"));
			set(46, ItemUtil.named(Items.SKELETON_SKULL, "\u00a78\u00a7l\u56de\u5230\u6b7b\u4ea1\u70b9",
				"\u00a77\u4f20\u9001\u81f3\u4e0a\u6b21\u6b7b\u4ea1\u5730\u70b9 (\u8de8\u7ef4\u5ea6)", "\u00a7e\u6d88\u8017: 5 \u70b9"));
			set(47, ItemUtil.named(Items.BED.red(), "\u00a7c\u00a7l\u56de\u5230\u91cd\u751f\u70b9",
				"\u00a77\u4f20\u9001\u81f3\u4f60\u7684\u5e8a\u91cd\u751f\u70b9", "\u00a7e\u6d88\u8017: 3 \u70b9"));
			set(48, ItemUtil.named(Items.DIRT, "\u00a7a\u00a7l\u56de\u5230\u4e3b\u57ce",
				"\u00a77\u4f20\u9001\u81f3\u4e3b\u57ce\u51fa\u751f\u70b9", "\u00a7e\u6d88\u8017: 3 \u70b9"));
			set(50, ItemUtil.named(Items.COMPASS, "\u00a75\u00a7l\u968f\u673a\u4f20\u9001",
				"\u00a77\u6d88\u8017 \u00a7e10 \u00a77\u70b9\u6570", "\u00a7a\u70b9\u51fb\u968f\u673a\u4f20\u9001"));
			int pendingCount = FunstartMod.getInstance().getTpaManager().getRequestsByTarget(player.getUUID()).size();
			set(49, ItemUtil.named(Items.BOOK, "\u00a7d\u00a7l\u5f85\u5904\u7406\u7684\u8bf7\u6c42",
				"\u00a77\u5f53\u524d\u6709 \u00a7e" + pendingCount + " \u00a77\u4e2a\u5f85\u5904\u7406\u7684\u8bf7\u6c42", "\u00a7e\u70b9\u51fb\u67e5\u770b"));
			set(53, ItemUtil.named(Items.BARRIER, "\u00a7c\u00a7l\u62d2\u7edd\u4f20\u9001\u8bf7\u6c42", "\u00a77\u70b9\u51fb\u62d2\u7edd\u5f53\u524d\u4f20\u9001\u8bf7\u6c42"));
			fillEmpty(button(" "));
		}

		@Override
		public void onClick(int slot, int button, ContainerInput input) {
			FunstartMod mod = FunstartMod.getInstance();
			if (slot >= 0 && slot < 45) {
				if (slot >= online.size()) {
					return;
				}
				ServerPlayer target = online.get(slot);
				if (mod.getTpaManager().hasPendingRequest(player.getUUID())) {
					player.sendSystemMessage(Text.legacy("\u00a7c\u4f60\u5df2\u6709\u4e00\u4e2a\u5f85\u5904\u7406\u7684\u4f20\u9001\u8bf7\u6c42\u6216\u9080\u8bf7"));
					return;
				}
				TpaManager.TpaType type = isHere ? TpaManager.TpaType.TPAH : TpaManager.TpaType.TPA;
				mod.getTpaManager().createRequest(player.getUUID(), target.getUUID(), type);
				player.closeContainer();
				if (isHere) {
					player.sendSystemMessage(Text.legacy("\u00a7e[Funstart] \u00a7a\u5df2\u9080\u8bf7 \u00a7b" + target.getGameProfile().name() + " \u00a7a\u4f20\u9001\u5230\u4f60\u8eab\u8fb9"));
					target.sendSystemMessage(Text.legacy("\u00a7e[Funstart] \u00a7b" + player.getGameProfile().name() + " \u00a7a\u9080\u8bf7\u4f60\u4f20\u9001\u5230\u4ed6\u8eab\u8fb9!"));
				} else {
					player.sendSystemMessage(Text.legacy("\u00a7e[Funstart] \u00a7a\u5df2\u5411 \u00a7b" + target.getGameProfile().name() + " \u00a7a\u53d1\u9001\u4f20\u9001\u8bf7\u6c42"));
					target.sendSystemMessage(Text.legacy("\u00a7e[Funstart] \u00a7b" + player.getGameProfile().name() + " \u00a7a\u8bf7\u6c42\u4f20\u9001\u5230\u4f60\u8eab\u8fb9!"));
				}
				mod.addPendingChatAction(target.getUUID(), PendingChatType.TPA_RESPONSE,
					new TpaResponseData(player.getUUID(), type));
				target.sendSystemMessage(Text.legacy("\u00a77\u8f93\u5165 \u00a7a1 \u00a77\u540c\u610f, \u00a7c2 \u00a77\u62d2\u7edd (\u00a7760\u79d2\u5185)"));
				return;
			}
			switch (slot) {
				case 45 -> acceptCurrent(player);
				case 46 -> {
					player.closeContainer();
					BackTeleportUtil.backToDeath(player);
				}
				case 47 -> {
					player.closeContainer();
					BackTeleportUtil.backToHome(player);
				}
				case 48 -> {
					player.closeContainer();
					BackTeleportUtil.backToWorld(player);
				}
				case 49 -> openPending(player, isHere);
				case 50 -> {
					player.closeContainer();
					WarpGui.randomTeleport(player);
				}
				case 53 -> rejectCurrent(player);
				default -> {
				}
			}
		}

		private void acceptCurrent(ServerPlayer player) {
			FunstartMod mod = FunstartMod.getInstance();
			TpaManager.TpaRequest request = mod.getTpaManager().getRequestByTarget(player.getUUID());
			if (request == null) {
				player.sendSystemMessage(Text.legacy("\u00a7c\u6ca1\u6709\u5f85\u5904\u7406\u7684\u4f20\u9001\u8bf7\u6c42"));
				return;
			}
			ServerPlayer requester = mod.server().getPlayerList().getPlayer(request.getRequester());
			if (requester == null) {
				mod.getTpaManager().removeRequest(request.getRequester());
				player.sendSystemMessage(Text.legacy("\u00a7c\u5bf9\u65b9\u5df2\u79bb\u7ebf"));
				return;
			}
			accept(mod, player, requester, request.getType());
			openPending(player, isHere);
		}

		private void rejectCurrent(ServerPlayer player) {
			FunstartMod mod = FunstartMod.getInstance();
			TpaManager.TpaRequest request = mod.getTpaManager().getRequestByTarget(player.getUUID());
			if (request == null) {
				player.sendSystemMessage(Text.legacy("\u00a7c\u6ca1\u6709\u5f85\u5904\u7406\u7684\u4f20\u9001\u8bf7\u6c42"));
				return;
			}
			reject(mod, player, request);
			openPending(player, isHere);
		}
	}

	private static final class PendingView extends GuiView {
		private final boolean isHere;
		private final List<TpaManager.TpaRequest> requests;

		private PendingView(ServerPlayer player, boolean isHere) {
			super(player, 6);
			this.isHere = isHere;
			this.requests = FunstartMod.getInstance().getTpaManager().getRequestsByTarget(player.getUUID());
		}

		@Override
		protected Component title() {
			return Text.legacy("\u00a7d\u5f85\u5904\u7406\u7684\u4f20\u9001\u8bf7\u6c42");
		}

		@Override
		protected void build() {
			int slot = 0;
			for (TpaManager.TpaRequest request : requests) {
				if (slot + 3 > 54) {
					break;
				}
				ServerPlayer requester = player.level().getServer().getPlayerList().getPlayer(request.getRequester());
				String name = requester != null ? requester.getGameProfile().name()
					: moe.hinakusoft.funstart.util.PlayerNames.name(request.getRequester());
				String type = request.getType() == TpaManager.TpaType.TPAH ? "\u9080\u8bf7\u4f60" : "\u8bf7\u6c42\u4f20\u9001";
				net.minecraft.world.item.ItemStack head = requester != null
					? ItemUtil.playerHead(requester, "\u00a7b" + name, List.of("\u00a77" + type))
					: ItemUtil.playerHead(request.getRequester(), "\u00a7b" + name, List.of("\u00a77" + type));
				set(slot++, head);
				set(slot++, ItemUtil.named(Items.CONCRETE.lime(), "\u00a7a\u00a7l\u63a5\u53d7", "\u00a77\u63a5\u53d7 \u00a7b" + name + " \u00a77\u7684\u8bf7\u6c42"));
				set(slot++, ItemUtil.named(Items.CONCRETE.red(), "\u00a7c\u00a7l\u62d2\u7edd", "\u00a77\u62d2\u7edd \u00a7b" + name + " \u00a77\u7684\u8bf7\u6c42"));
			}
			set(49, ItemUtil.named(Items.ARROW, "\u00a7a\u8fd4\u56de", "\u00a77\u8fd4\u56de\u4e0a\u4e00\u9875"));
			set(53, ItemUtil.named(Items.BARRIER, "\u00a7c\u5173\u95ed"));
			fillEmpty(button(" "));
		}

		@Override
		public void onClick(int slot, int button, ContainerInput input) {
			if (slot == 49) {
				openMain(player, isHere);
				return;
			}
			if (slot == 53) {
				player.closeContainer();
				return;
			}
			int index = slot / 3;
			int sub = slot % 3;
			if (index >= requests.size()) {
				return;
			}
			TpaManager.TpaRequest request = requests.get(index);
			FunstartMod mod = FunstartMod.getInstance();
			if (sub == 1) {
				ServerPlayer requester = mod.server().getPlayerList().getPlayer(request.getRequester());
				if (requester == null) {
					mod.getTpaManager().removeRequest(request.getRequester());
					player.sendSystemMessage(Text.legacy("\u00a7c\u5bf9\u65b9\u5df2\u79bb\u7ebf"));
					openPending(player, isHere);
					return;
				}
				accept(mod, player, requester, request.getType());
				openPending(player, isHere);
			} else if (sub == 2) {
				reject(mod, player, request);
				openPending(player, isHere);
			}
		}
	}
}
