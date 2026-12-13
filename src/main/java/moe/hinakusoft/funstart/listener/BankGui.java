package moe.hinakusoft.funstart.listener;

import moe.hinakusoft.funstart.FunstartMod;
import moe.hinakusoft.funstart.FunstartMod.PendingChatType;
import moe.hinakusoft.funstart.gui.GuiView;
import moe.hinakusoft.funstart.model.PlayerData;
import moe.hinakusoft.funstart.util.ItemUtil;
import moe.hinakusoft.funstart.util.Text;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.item.Items;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

public final class BankGui {
	private BankGui() {
	}

	public static void openPlayerSelect(ServerPlayer player) {
		new SelectView(player).open();
	}

	public static void openConfirm(ServerPlayer player, UUID targetUuid, String targetName, double amount) {
		new ConfirmView(player, targetUuid, targetName, amount).open();
	}

	public static void handleAmount(ServerPlayer player, String message, UUID targetUuid) {
		double amount;
		try {
			amount = Double.parseDouble(message.trim());
			if (amount <= 0) {
				throw new NumberFormatException();
			}
		} catch (NumberFormatException e) {
			player.sendSystemMessage(Text.legacy("\u00a7c\u8f93\u5165\u65e0\u6548\u7684\u6570\u91cf"));
			return;
		}
		ServerPlayer target = FunstartMod.getInstance().server().getPlayerList().getPlayer(targetUuid);
		if (target == null) {
			player.sendSystemMessage(Text.legacy("\u00a7c\u76ee\u6807\u73a9\u5bb6\u5df2\u79bb\u7ebf"));
			return;
		}
		openConfirm(player, targetUuid, target.getGameProfile().name(), amount);
	}

	private static final class SelectView extends GuiView {
		private final List<ServerPlayer> online;

		private SelectView(ServerPlayer player) {
			super(player, 6);
			online = new ArrayList<>(player.level().getServer().getPlayerList().getPlayers());
			online.remove(player);
		}

		@Override
		protected Component title() {
			return Text.legacy("\u00a76\u9009\u62e9\u8f6c\u8d26\u76ee\u6807");
		}

		@Override
		protected void build() {
			for (int i = 0; i < Math.min(45, online.size()); i++) {
				ServerPlayer target = online.get(i);
				set(i, ItemUtil.playerHead(target, "\u00a7b" + target.getGameProfile().name(), List.of("\u00a7e\u70b9\u51fb\u9009\u62e9\u6b64\u73a9\u5bb6")));
			}
			set(49, ItemUtil.named(Items.BARRIER, "\u00a7c\u8fd4\u56de"));
			fillEmpty(button(" "));
		}

		@Override
		public void onClick(int slot, int button, ContainerInput input) {
			if (slot == 49) {
				SettingsGui.open(player);
				return;
			}
			if (slot < 0 || slot >= 45 || slot >= online.size()) {
				return;
			}
			ServerPlayer target = online.get(slot);
			player.closeContainer();
			FunstartMod.getInstance().addPendingChatAction(player.getUUID(), PendingChatType.BANK_AMOUNT,
				target.getUUID().toString());
			player.sendSystemMessage(Text.legacy("\u00a7a\u8bf7\u8f93\u5165\u8f6c\u8d26\u91d1\u989d (\u70b9\u6570)"));
			player.sendSystemMessage(Text.legacy("\u00a77\u624b\u7eed\u8d39\u4e3a\u8f6c\u8d26\u91d1\u989d\u76842% (\u6700\u4f4e1\u70b9)"));
		}
	}

	private static final class ConfirmView extends GuiView {
		private final UUID targetUuid;
		private final String targetName;
		private final double amount;

		private ConfirmView(ServerPlayer player, UUID targetUuid, String targetName, double amount) {
			super(player, 3);
			this.targetUuid = targetUuid;
			this.targetName = targetName;
			this.amount = amount;
		}

		@Override
		protected Component title() {
			return Text.legacy("\u00a76\u8f6c\u8d26\u786e\u8ba4");
		}

		@Override
		protected void build() {
			double tax = Math.max(amount * 0.02, 1.0);
			double total = amount + tax;
			PlayerData data = FunstartMod.getInstance().getPlayerDataManager().get(player);
			set(13, ItemUtil.named(Items.PAPER, "\u00a76\u8f6c\u8d26\u660e\u7ec6",
				List.of("\u00a77\u76ee\u6807: \u00a7b" + targetName,
					"\u00a77\u91d1\u989d: \u00a7e" + PlayerData.fmt(amount) + " \u00a77\u70b9",
					"\u00a77\u7a0e\u8d39: \u00a7c" + PlayerData.fmt(tax) + " \u00a77\u70b9 (2%)",
					"\u00a77\u603b\u8ba1: \u00a7e" + PlayerData.fmt(total) + " \u00a77\u70b9",
					"\u00a77\u5f53\u524d\u4f59\u989d: \u00a7b" + PlayerData.fmt(data.getPoints()) + " \u00a77\u70b9",
					data.getPoints() >= total ? "\u00a7a\u4f59\u989d\u5145\u8db3" : "\u00a7c\u4f59\u989d\u4e0d\u8db3")));
			set(11, ItemUtil.named(Items.CONCRETE.lime(), "\u00a7a\u00a7l\u786e\u8ba4\u8f6c\u8d26"));
			set(15, ItemUtil.named(Items.CONCRETE.yellow(), "\u00a7e\u00a7l\u4fee\u6539\u91d1\u989d"));
			set(22, ItemUtil.named(Items.CONCRETE.red(), "\u00a7c\u00a7l\u53d6\u6d88"));
			fillEmpty(button(" "));
		}

		@Override
		public void onClick(int slot, int button, ContainerInput input) {
			if (slot == 11) {
				execute(player, targetUuid, targetName, amount);
			} else if (slot == 15) {
				player.closeContainer();
				FunstartMod.getInstance().addPendingChatAction(player.getUUID(), PendingChatType.BANK_AMOUNT,
					targetUuid.toString());
				player.sendSystemMessage(Text.legacy("\u00a7a\u8bf7\u8f93\u5165\u65b0\u7684\u8f6c\u8d26\u91d1\u989d (\u70b9\u6570)"));
			} else if (slot == 22) {
				player.closeContainer();
				player.sendSystemMessage(Text.legacy("\u00a7c\u5df2\u53d6\u6d88\u8f6c\u8d26"));
			}
		}

		private void execute(ServerPlayer player, UUID targetUuid, String targetName, double amount) {
			FunstartMod mod = FunstartMod.getInstance();
			ServerPlayer target = mod.server().getPlayerList().getPlayer(targetUuid);
			if (target == null) {
				player.sendSystemMessage(Text.legacy("\u00a7c\u76ee\u6807\u73a9\u5bb6\u5df2\u79bb\u7ebf"));
				player.closeContainer();
				return;
			}
			PlayerData data = mod.getPlayerDataManager().get(player);
			double tax = Math.max(amount * 0.02, 1.0);
			double total = amount + tax;
			if (data.getPoints() < total) {
				player.sendSystemMessage(Text.legacy("\u00a7c\u70b9\u6570\u4e0d\u8db3! \u9700\u8981 \u00a7e" + PlayerData.fmt(total) + " \u00a7c\u70b9 (\u542b\u7a0e\u8d39)"));
				player.closeContainer();
				return;
			}
			data.deductPoints(total);
			PlayerData targetData = mod.getPlayerDataManager().get(target);
			targetData.addPoints(amount);
			mod.getPlayerDataManager().save(player);
			mod.getPlayerDataManager().save(target);
			player.sendSystemMessage(Text.legacy("\u00a7e[Funstart] \u00a7a\u6210\u529f\u5411 \u00a7b" + targetName
				+ " \u00a7a\u8f6c\u8d26 \u00a7e" + PlayerData.fmt(amount) + " \u00a7a\u70b9 (\u7a0e\u8d39: \u00a7e"
				+ PlayerData.fmt(tax) + "\u00a7a), \u5269\u4f59 \u00a7e" + PlayerData.fmt(data.getPoints()) + " \u00a7a\u70b9"));
			target.sendSystemMessage(Text.legacy("\u00a7e[Funstart] \u00a7b" + player.getGameProfile().name()
				+ " \u00a7a\u5411\u4f60\u8f6c\u8d26\u4e86 \u00a7e" + PlayerData.fmt(amount) + " \u00a7a\u70b9"));
			player.closeContainer();
		}
	}
}
