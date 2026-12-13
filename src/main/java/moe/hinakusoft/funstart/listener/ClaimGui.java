package moe.hinakusoft.funstart.listener;

import moe.hinakusoft.funstart.FunstartMod;
import moe.hinakusoft.funstart.FunstartMod.PendingChatType;
import moe.hinakusoft.funstart.gui.GuiView;
import moe.hinakusoft.funstart.model.ClaimRegion;
import moe.hinakusoft.funstart.util.ItemUtil;
import moe.hinakusoft.funstart.util.PlayerNames;
import moe.hinakusoft.funstart.util.Text;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.item.Items;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

public final class ClaimGui {
	private ClaimGui() {
	}

	public static void openMain(ServerPlayer player) {
		new MainView(player).open();
	}

	public static void openTrusted(ServerPlayer player) {
		new TrustedView(player).open();
	}

	private static final class MainView extends GuiView {
		private final ClaimRegion claim;

		private MainView(ServerPlayer player) {
			super(player, 3);
			claim = FunstartMod.getInstance().getClaimManager().getClaimByOwner(player.getUUID());
		}

		@Override
		protected Component title() {
			return Text.legacy("\u00a76\u9886\u5730\u7ba1\u7406");
		}

		@Override
		protected void build() {
			if (claim == null) {
				set(11, ItemUtil.named(Items.GRASS_BLOCK, "\u00a7a\u00a7l\u521b\u5efa\u9886\u5730",
					"\u00a77\u5728\u5f53\u524d\u4f4d\u7f6e\u5708\u5730", "\u00a77\u70b9\u51fb\u5f00\u59cb\u521b\u5efa\u9886\u5730"));
				set(15, ItemUtil.named(Items.BARRIER, "\u00a77\u4f60\u6ca1\u6709\u9886\u5730", "\u00a7c\u70b9\u51fb\u521b\u5efa\u9886\u5730\u6309\u94ae\u5f00\u59cb"));
			} else {
				set(4, ItemUtil.named(Items.FILLED_MAP, "\u00a76\u00a7l\u6211\u7684\u9886\u5730",
					"\u00a77\u5750\u6807: \u00a7f" + claim.getX1() + ", " + claim.getY1() + ", " + claim.getZ1(),
					"\u00a77\u81f3: \u00a7f" + claim.getX2() + ", " + claim.getY2() + ", " + claim.getZ2(),
					"\u00a77\u4f53\u79ef: \u00a7e" + claim.getVolume() + " \u00a77\u65b9\u5757",
					"\u00a77\u4fe1\u4efb\u4eba: \u00a7e" + claim.getTrustedPlayers().size() + " \u00a77\u4eba"));
				set(11, ItemUtil.named(Items.REDSTONE_BLOCK, "\u00a7c\u00a7l\u5220\u9664\u9886\u5730", "\u00a77\u70b9\u51fb\u5220\u9664\u4f60\u7684\u9886\u5730"));
				set(13, ItemUtil.named(Items.PLAYER_HEAD, "\u00a7e\u00a7l\u7ba1\u7406\u4fe1\u4efb\u4eba",
					"\u00a77\u6dfb\u52a0/\u79fb\u9664\u4fe1\u4efb\u4eba", "\u00a77\u4fe1\u4efb\u4eba\u53ef\u5728\u9886\u5730\u5185\u6b63\u5e38\u64cd\u4f5c"));
				set(15, ItemUtil.named(Items.DYE.green(), "\u00a7a\u00a7l\u6dfb\u52a0\u4fe1\u4efb\u4eba", "\u00a77\u70b9\u51fb\u540e\u5728\u804a\u5929\u6846\u8f93\u5165\u73a9\u5bb6\u540d"));
				set(21, ItemUtil.named(claim.isAllowTnt() ? Items.GUNPOWDER : Items.BARRIER,
					"\u00a76\u00a7lTNT\u7206\u70b8", "\u00a77\u5f53\u524d: " + (claim.isAllowTnt() ? "\u00a7a\u5df2\u542f\u7528" : "\u00a7c\u5df2\u7981\u7528"), "\u00a77\u70b9\u51fb\u5207\u6362"));
				set(22, ItemUtil.named(claim.isAllowCreeper() ? Items.GUNPOWDER : Items.BARRIER,
					"\u00a76\u00a7l\u82e6\u529b\u6015\u7206\u70b8", "\u00a77\u5f53\u524d: " + (claim.isAllowCreeper() ? "\u00a7a\u5df2\u542f\u7528" : "\u00a7c\u5df2\u7981\u7528"), "\u00a77\u70b9\u51fb\u5207\u6362"));
				set(23, ItemUtil.named(claim.isAllowExplosiveThrow() ? Items.FIREWORK_ROCKET : Items.BARRIER,
					"\u00a75\u00a7l\u7206\u88c2\u6295\u63b7", "\u00a77\u5f53\u524d: " + (claim.isAllowExplosiveThrow() ? "\u00a7a\u5df2\u542f\u7528" : "\u00a7c\u5df2\u7981\u7528"), "\u00a77\u70b9\u51fb\u5207\u6362"));
			}
			set(26, ItemUtil.named(Items.BARRIER, "\u00a7c\u5173\u95ed"));
			fillEmpty(button(" "));
		}

		@Override
		public void onClick(int slot, int button, ContainerInput input) {
			FunstartMod mod = FunstartMod.getInstance();
			ClaimRegion current = mod.getClaimManager().getClaimByOwner(player.getUUID());
			if (slot == 11) {
				player.closeContainer();
				if (current == null) {
					mod.getClaimManager().startClaimSession(player);
				} else {
					mod.getClaimManager().deleteClaim(player.getUUID());
					player.sendSystemMessage(Text.legacy("\u00a7e[Funstart] \u00a7a\u5df2\u5220\u9664\u4f60\u7684\u9886\u5730"));
				}
				return;
			}
			if (current == null) {
				if (slot == 26) {
					player.closeContainer();
				}
				return;
			}
			switch (slot) {
				case 13 -> openTrusted(player);
				case 15 -> {
					player.closeContainer();
					mod.addPendingChatAction(player.getUUID(), PendingChatType.ADD_TRUSTED, null);
					player.sendSystemMessage(Text.legacy("\u00a7a\u8bf7\u8f93\u5165\u8981\u6dfb\u52a0\u7684\u4fe1\u4efb\u4eba\u73a9\u5bb6\u540d:"));
				}
				case 21 -> {
					current.setAllowTnt(!current.isAllowTnt());
					mod.getClaimManager().save();
					openMain(player);
				}
				case 22 -> {
					current.setAllowCreeper(!current.isAllowCreeper());
					mod.getClaimManager().save();
					openMain(player);
				}
				case 23 -> {
					current.setAllowExplosiveThrow(!current.isAllowExplosiveThrow());
					mod.getClaimManager().save();
					openMain(player);
				}
				case 26 -> player.closeContainer();
				default -> {
				}
			}
		}
	}

	private static final class TrustedView extends GuiView {
		private final ClaimRegion claim;
		private final List<UUID> trusted;

		private TrustedView(ServerPlayer player) {
			super(player, 6);
			claim = FunstartMod.getInstance().getClaimManager().getClaimByOwner(player.getUUID());
			trusted = claim == null ? new ArrayList<>() : new ArrayList<>(claim.getTrustedPlayers());
		}

		@Override
		protected Component title() {
			return Text.legacy("\u00a76\u4fe1\u4efb\u4eba\u5217\u8868");
		}

		@Override
		protected void build() {
			if (claim == null) {
				set(22, ItemUtil.named(Items.BARRIER, "\u00a77\u4f60\u6ca1\u6709\u9886\u5730"));
				set(49, ItemUtil.named(Items.ARROW, "\u00a7a\u8fd4\u56de"));
				fillEmpty(button(" "));
				return;
			}
			for (int i = 0; i < Math.min(45, trusted.size()); i++) {
				UUID uuid = trusted.get(i);
				set(i, ItemUtil.playerHead(uuid, "\u00a7b" + PlayerNames.name(uuid), List.of("\u00a7c\u70b9\u51fb\u79fb\u9664\u4fe1\u4efb\u4eba")));
			}
			if (trusted.isEmpty()) {
				set(22, ItemUtil.named(Items.BARRIER, "\u00a77\u6682\u65e0\u4fe1\u4efb\u4eba"));
			}
			set(49, ItemUtil.named(Items.ARROW, "\u00a7a\u8fd4\u56de"));
			fillEmpty(button(" "));
		}

		@Override
		public void onClick(int slot, int button, ContainerInput input) {
			if (slot == 49) {
				openMain(player);
				return;
			}
			if (claim == null || slot < 0 || slot >= 45 || slot >= trusted.size()) {
				return;
			}
			UUID target = trusted.get(slot);
			if (FunstartMod.getInstance().getClaimManager().removeTrusted(player.getUUID(), target)) {
				player.sendSystemMessage(Text.legacy("\u00a7e[Funstart] \u00a7a\u5df2\u79fb\u9664\u4fe1\u4efb\u4eba \u00a7b" + PlayerNames.name(target)));
			}
			openTrusted(player);
		}
	}
}
