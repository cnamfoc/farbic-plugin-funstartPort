package moe.hinakusoft.funstart.listener;

import moe.hinakusoft.funstart.FunstartMod;
import moe.hinakusoft.funstart.FunstartMod.PendingChatType;
import moe.hinakusoft.funstart.gui.GuiView;
import moe.hinakusoft.funstart.manager.ClaimManager;
import moe.hinakusoft.funstart.model.ClaimRegion;
import moe.hinakusoft.funstart.model.WarpPoint;
import moe.hinakusoft.funstart.util.ItemUtil;
import moe.hinakusoft.funstart.util.PlayerNames;
import moe.hinakusoft.funstart.util.TeleportUtil;
import moe.hinakusoft.funstart.util.Text;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

public final class AdminGui {
	private AdminGui() {
	}

	public static void openMain(ServerPlayer player) {
		new MainView(player).open();
	}

	private static boolean op(ServerPlayer player) {
		return ClaimManager.isOp(player);
	}

	private static final class MainView extends GuiView {
		private MainView(ServerPlayer player) {
			super(player, 3);
		}

		@Override
		protected Component title() {
			return Text.legacy("\u00a74\u00a7l\u7ba1\u7406\u9762\u677f");
		}

		@Override
		protected void build() {
			set(10, ItemUtil.named(Items.REDSTONE_BLOCK, "\u00a7c\u00a7l\u8e22\u51fa\u73a9\u5bb6", "\u00a77\u5c06\u73a9\u5bb6\u8e22\u51fa\u670d\u52a1\u5668"));
			set(11, ItemUtil.named(Items.COMMAND_BLOCK, "\u00a76\u00a7l\u6e38\u620f\u6a21\u5f0f", "\u00a77\u5207\u6362\u81ea\u5df1\u7684\u6e38\u620f\u6a21\u5f0f"));
			set(12, ItemUtil.named(Items.ENDER_PEARL, "\u00a7a\u00a7l\u514d\u8d39\u4f20\u9001\u70b9", "\u00a77\u65e0\u70b9\u6570\u6d88\u8017\u4f20\u9001\u81f3\u4f20\u9001\u70b9"));
			set(13, ItemUtil.named(Items.ENDER_EYE, "\u00a7b\u00a7lTPA (\u76f4\u63a5\u4f20\u9001)", "\u00a77\u65e0\u9700\u5bf9\u65b9\u540c\u610f\u4f20\u9001\u5230\u5bf9\u65b9"));
			set(14, ItemUtil.named(Items.CHORUS_FRUIT, "\u00a7d\u00a7lTPAH (\u62c9\u53d6)", "\u00a77\u65e0\u9700\u5bf9\u65b9\u540c\u610f\u62c9\u53d6\u5bf9\u65b9"));
			set(15, ItemUtil.named(Items.ENDER_CHEST, "\u00a77\u00a7l\u65e0\u58f0 TPA", "\u00a77\u65e0\u63d0\u793a\u4f20\u9001\u5230\u5bf9\u65b9"));
			set(16, ItemUtil.named(Items.CHEST, "\u00a77\u00a7l\u65e0\u58f0 TPAH", "\u00a77\u65e0\u63d0\u793a\u62c9\u53d6\u5bf9\u65b9"));
			set(17, ItemUtil.named(Items.GOLDEN_AXE, "\u00a76\u00a7l\u9886\u5730\u7ba1\u7406",
				"\u00a77\u7ba1\u7406\u6240\u6709\u9886\u5730", "\u00a7e\u4f20\u9001\u5230\u9886\u5730\u4e2d\u5fc3", "\u00a7e\u91cd\u65b0\u5708\u5730", "\u00a7e\u5220\u9664\u9886\u5730"));
			set(18, ItemUtil.named(Items.COMMAND_BLOCK, "\u00a74\u00a7l\u6570\u636e\u4fee\u6539",
				"\u00a7c\u00a7l\u26a0 \u8be5\u529f\u80fd\u5177\u6709\u5371\u9669\u6027!", "\u00a77\u4fee\u6539\u7269\u54c1\u6570\u636e", "\u00a7e\u70b9\u51fb\u540e\u624b\u6301\u7269\u54c1\u8f93\u5165 \u00a7ff \u00a7e\u7ee7\u7eed"));
			set(19, ItemUtil.named(Items.NAME_TAG, "\u00a7b\u00a7lNBT \u4fee\u6539",
				"\u00a77\u4fee\u6539\u7269\u54c1\u81ea\u5b9a\u4e49\u6807\u7b7e", "\u00a7e\u70b9\u51fb\u540e\u624b\u6301\u7269\u54c1\u8f93\u5165 \u00a7ff \u00a7e\u7ee7\u7eed"));
			set(20, ItemUtil.named(Items.REPEATER, "\u00a76\u00a7l\u670d\u52a1\u5668\u8bbe\u7f6e",
				"\u00a77\u51fa\u751f\u70b9\u4fdd\u62a4\u533a / \u7206\u88c2\u6295\u63b7", "\u00a77\u76d4\u7532\u67b6 / \u7269\u54c1\u5c55\u793a\u6846 / \u73a9\u5bb6\u65e0\u654c", "\u00a7e\u70b9\u51fb\u6253\u5f00\u8bbe\u7f6e"));
			set(26, ItemUtil.named(Items.BARRIER, "\u00a7c\u5173\u95ed"));
			fillEmpty(button(" "));
		}

		@Override
		public void onClick(int slot, int button, ContainerInput input) {
			if (!op(player)) {
				player.closeContainer();
				return;
			}
			switch (slot) {
				case 10 -> new KickSelectView(player).open();
				case 11 -> new GameModeView(player).open();
				case 12 -> new FreeWarpView(player).open();
				case 13 -> new TeleportView(player, TeleportMode.TPA).open();
				case 14 -> new TeleportView(player, TeleportMode.TPAH).open();
				case 15 -> new TeleportView(player, TeleportMode.TPA_SILENT).open();
				case 16 -> new TeleportView(player, TeleportMode.TPAH_SILENT).open();
				case 17 -> new ClaimListView(player).open();
				case 18 -> {
					player.closeContainer();
					FunstartMod.getInstance().addPendingChatAction(player.getUUID(), PendingChatType.DATA_EDIT_CONFIRM, null, 600L);
					player.sendSystemMessage(Text.legacy("\u00a74\u00a7l\u26a0 \u8b66\u544a: \u8be5\u529f\u80fd\u5177\u6709\u5371\u9669\u6027, \u9519\u8bef\u64cd\u4f5c\u53ef\u80fd\u5bfc\u81f4\u7269\u54c1\u635f\u574f!"));
					player.sendSystemMessage(Text.legacy("\u00a74[\u6570\u636e\u4fee\u6539] \u00a77\u8bf7\u624b\u6301\u8981\u4fee\u6539\u7684\u7269\u54c1, \u8f93\u5165 \u00a7ef \u00a77\u7ee7\u7eed"));
				}
				case 19 -> {
					player.closeContainer();
					FunstartMod.getInstance().addPendingChatAction(player.getUUID(), PendingChatType.NBT_EDIT_CONFIRM, null, 600L);
					player.sendSystemMessage(Text.legacy("\u00a7b[NBT\u4fee\u6539] \u00a77\u8bf7\u624b\u6301\u8981\u4fee\u6539\u7684\u7269\u54c1, \u8f93\u5165 \u00a7ef \u00a77\u7ee7\u7eed"));
				}
				case 20 -> new SettingsView(player).open();
				case 26 -> player.closeContainer();
				default -> {
				}
			}
		}
	}

	private static final class KickSelectView extends GuiView {
		private final List<ServerPlayer> online;

		private KickSelectView(ServerPlayer player) {
			super(player, 6);
			online = new ArrayList<>(player.level().getServer().getPlayerList().getPlayers());
			online.remove(player);
		}

		@Override
		protected Component title() {
			return Text.legacy("\u00a7c\u9009\u62e9\u8981\u8e22\u51fa\u7684\u73a9\u5bb6");
		}

		@Override
		protected void build() {
			for (int i = 0; i < Math.min(45, online.size()); i++) {
				ServerPlayer target = online.get(i);
				set(i, ItemUtil.playerHead(target, "\u00a7b" + target.getGameProfile().name(), List.of()));
			}
			set(53, ItemUtil.named(Items.BARRIER, "\u00a7c\u8fd4\u56de"));
			fillEmpty(button(" "));
		}

		@Override
		public void onClick(int slot, int button, ContainerInput input) {
			if (slot == 53) {
				openMain(player);
				return;
			}
			if (slot < 0 || slot >= 45 || slot >= online.size()) {
				return;
			}
			ServerPlayer target = online.get(slot);
			new KickConfirmView(player, target.getUUID(), target.getGameProfile().name()).open();
		}
	}

	private static final class KickConfirmView extends GuiView {
		private final UUID targetUuid;
		private final String targetName;

		private KickConfirmView(ServerPlayer player, UUID targetUuid, String targetName) {
			super(player, 3);
			this.targetUuid = targetUuid;
			this.targetName = targetName;
		}

		@Override
		protected Component title() {
			return Text.legacy("\u00a7c\u786e\u8ba4\u8e22\u51fa");
		}

		@Override
		protected void build() {
			set(11, ItemUtil.named(Items.CONCRETE.lime(), "\u00a7a\u00a7l\u786e\u8ba4\u8e22\u51fa \u00a7b" + targetName));
			set(15, ItemUtil.named(Items.CONCRETE.red(), "\u00a7c\u00a7l\u53d6\u6d88"));
			set(22, ItemUtil.named(Items.BARRIER, "\u00a7c\u8fd4\u56de"));
			fillEmpty(button(" "));
		}

		@Override
		public void onClick(int slot, int button, ContainerInput input) {
			if (slot == 11) {
				ServerPlayer target = FunstartMod.getInstance().server().getPlayerList().getPlayer(targetUuid);
				if (target != null) {
					target.connection.disconnect(Text.legacy("\u00a7c\u4f60\u5df2\u88ab\u7ba1\u7406\u5458\u8e22\u51fa"));
				}
				player.closeContainer();
			} else if (slot == 15 || slot == 22) {
				openMain(player);
			}
		}
	}

	private static final class GameModeView extends GuiView {
		private GameModeView(ServerPlayer player) {
			super(player, 3);
		}

		@Override
		protected Component title() {
			return Text.legacy("\u00a76\u9009\u62e9\u6e38\u620f\u6a21\u5f0f");
		}

		@Override
		protected void build() {
			set(11, ItemUtil.named(Items.GRASS_BLOCK, "\u00a7a\u00a7l\u751f\u5b58\u6a21\u5f0f", "\u00a77\u5207\u6362\u4e3a\u751f\u5b58\u6a21\u5f0f"));
			set(12, ItemUtil.named(Items.GOLDEN_PICKAXE, "\u00a76\u00a7l\u521b\u9020\u6a21\u5f0f", "\u00a77\u5207\u6362\u4e3a\u521b\u9020\u6a21\u5f0f"));
			set(13, ItemUtil.named(Items.ENDER_EYE, "\u00a7d\u00a7l\u65c1\u89c2\u6a21\u5f0f", "\u00a77\u5207\u6362\u4e3a\u65c1\u89c2\u6a21\u5f0f"));
			set(14, ItemUtil.named(Items.IRON_SWORD, "\u00a7b\u00a7l\u5192\u9669\u6a21\u5f0f", "\u00a77\u5207\u6362\u4e3a\u5192\u9669\u6a21\u5f0f"));
			set(26, ItemUtil.named(Items.BARRIER, "\u00a7c\u8fd4\u56de"));
			fillEmpty(button(" "));
		}

		@Override
		public void onClick(int slot, int button, ContainerInput input) {
			GameType type = switch (slot) {
				case 11 -> GameType.SURVIVAL;
				case 12 -> GameType.CREATIVE;
				case 13 -> GameType.SPECTATOR;
				case 14 -> GameType.ADVENTURE;
				default -> null;
			};
			if (type != null) {
				player.setGameMode(type);
				player.sendSystemMessage(Text.legacy("\u00a7e[\u7ba1\u7406] \u00a7a\u5df2\u5207\u6362\u6e38\u620f\u6a21\u5f0f\u4e3a \u00a7b" + type.getName()));
				openMain(player);
			} else if (slot == 26) {
				openMain(player);
			}
		}
	}

	private static final class FreeWarpView extends GuiView {
		private final List<WarpPoint> warps;

		private FreeWarpView(ServerPlayer player) {
			super(player, 6);
			warps = FunstartMod.getInstance().getWarpManager().getAvailableWarps(player);
		}

		@Override
		protected Component title() {
			return Text.legacy("\u00a7a\u514d\u8d39\u4f20\u9001\u70b9");
		}

		@Override
		protected void build() {
			for (int i = 0; i < Math.min(45, warps.size()); i++) {
				WarpPoint warp = warps.get(i);
				set(i, ItemUtil.named(Items.COMPASS, "\u00a7b" + warp.getName(),
					List.of("\u00a77\u4e16\u754c: " + WarpGui.dimensionName(warp.getDimension()), "\u00a7e\u70b9\u51fb\u514d\u8d39\u4f20\u9001")));
			}
			set(53, ItemUtil.named(Items.BARRIER, "\u00a7c\u8fd4\u56de"));
			fillEmpty(button(" "));
		}

		@Override
		public void onClick(int slot, int button, ContainerInput input) {
			if (slot == 53) {
				openMain(player);
				return;
			}
			if (slot < 0 || slot >= 45 || slot >= warps.size()) {
				return;
			}
			WarpPoint warp = warps.get(slot);
			ServerLevel level = TeleportUtil.level(warp.getDimension());
			if (level == null) {
				player.sendSystemMessage(Text.legacy("\u00a7c\u4f20\u9001\u70b9\u6240\u5728\u4e16\u754c\u4e0d\u53ef\u7528"));
				return;
			}
			TeleportUtil.teleport(player, level, warp.getX(), warp.getY(), warp.getZ(), warp.getYaw(), warp.getPitch());
			player.sendSystemMessage(Text.legacy("\u00a7e[\u7ba1\u7406] \u00a7a\u5df2\u514d\u8d39\u4f20\u9001\u81f3 \u00a7b" + warp.getName()));
			player.closeContainer();
		}
	}

	private enum TeleportMode {
		TPA,
		TPAH,
		TPA_SILENT,
		TPAH_SILENT
	}

	private static final class TeleportView extends GuiView {
		private final TeleportMode mode;
		private final List<ServerPlayer> online;

		private TeleportView(ServerPlayer player, TeleportMode mode) {
			super(player, 6);
			this.mode = mode;
			online = new ArrayList<>(player.level().getServer().getPlayerList().getPlayers());
			online.remove(player);
		}

		@Override
		protected Component title() {
			return Text.legacy(switch (mode) {
				case TPA -> "\u00a7b\u9009\u62e9\u4f20\u9001\u76ee\u6807 (\u76f4\u63a5)";
				case TPAH -> "\u00a7d\u9009\u62e9\u62c9\u53d6\u76ee\u6807 (\u5f3a\u5236)";
				case TPA_SILENT -> "\u00a77\u9009\u62e9\u4f20\u9001\u76ee\u6807 (\u65e0\u58f0)";
				case TPAH_SILENT -> "\u00a77\u9009\u62e9\u62c9\u53d6\u76ee\u6807 (\u65e0\u58f0)";
			});
		}

		@Override
		protected void build() {
			for (int i = 0; i < Math.min(45, online.size()); i++) {
				ServerPlayer target = online.get(i);
				set(i, ItemUtil.playerHead(target, "\u00a7b" + target.getGameProfile().name(), List.of()));
			}
			set(53, ItemUtil.named(Items.BARRIER, "\u00a7c\u8fd4\u56de"));
			fillEmpty(button(" "));
		}

		@Override
		public void onClick(int slot, int button, ContainerInput input) {
			if (slot == 53) {
				openMain(player);
				return;
			}
			if (slot < 0 || slot >= 45 || slot >= online.size()) {
				return;
			}
			ServerPlayer target = online.get(slot);
			boolean silent = mode == TeleportMode.TPA_SILENT || mode == TeleportMode.TPAH_SILENT;
			if (mode == TeleportMode.TPA || mode == TeleportMode.TPA_SILENT) {
				player.teleportTo(target.level(), target.getX(), target.getY(), target.getZ(),
					java.util.Set.of(), target.getYRot(), target.getXRot(), false);
				player.sendSystemMessage(Text.legacy("\u00a7e[\u7ba1\u7406] \u00a7a\u5df2\u4f20\u9001\u81f3 \u00a7b" + target.getGameProfile().name()));
				if (!silent) {
					target.sendSystemMessage(Text.legacy("\u00a7e[\u7ba1\u7406] \u00a7b" + player.getGameProfile().name() + " \u00a7a\u4f20\u9001\u5230\u4e86\u4f60\u8eab\u8fb9"));
				}
			} else {
				target.teleportTo(player.level(), player.getX(), player.getY(), player.getZ(),
					java.util.Set.of(), player.getYRot(), player.getXRot(), false);
				player.sendSystemMessage(Text.legacy("\u00a7e[\u7ba1\u7406] \u00a7a\u5df2\u5c06 \u00a7b" + target.getGameProfile().name() + " \u00a7a\u62c9\u53d6\u81f3\u8eab\u8fb9"));
				if (!silent) {
					target.sendSystemMessage(Text.legacy("\u00a7e[\u7ba1\u7406] \u00a7b" + player.getGameProfile().name() + " \u00a7a\u5c06\u4f60\u62c9\u53d6\u5230\u4e86\u8eab\u8fb9"));
				}
			}
			player.closeContainer();
		}
	}

	private static final class ClaimListView extends GuiView {
		private final List<ClaimRegion> claims;

		private ClaimListView(ServerPlayer player) {
			super(player, 6);
			claims = FunstartMod.getInstance().getClaimManager().getAllClaims();
		}

		@Override
		protected Component title() {
			return Text.legacy("\u00a76\u00a7l\u9886\u5730\u5217\u8868");
		}

		@Override
		protected void build() {
			for (int i = 0; i < Math.min(45, claims.size()); i++) {
				ClaimRegion claim = claims.get(i);
				int centerX = (claim.getX1() + claim.getX2()) / 2;
				int centerZ = (claim.getZ1() + claim.getZ2()) / 2;
				set(i, ItemUtil.named(Items.GRASS_BLOCK, "\u00a7b" + PlayerNames.name(claim.getOwner()) + " \u00a77\u7684\u9886\u5730",
					List.of("\u00a77\u4e16\u754c: " + WarpGui.dimensionName(claim.getDimension()),
						"\u00a77\u5750\u6807: \u00a7e" + centerX + ", " + centerZ,
						"\u00a77\u4f53\u79ef: \u00a7e" + claim.getVolume() + " \u00a77\u65b9\u5757",
						"\u00a77\u4fe1\u4efb\u73a9\u5bb6: \u00a7e" + claim.getTrustedPlayers().size() + " \u00a77\u4eba",
						"\u00a7a\u70b9\u51fb\u7ba1\u7406")));
			}
			set(49, ItemUtil.named(Items.BARRIER, "\u00a7c\u8fd4\u56de"));
			fillEmpty(button(" "));
		}

		@Override
		public void onClick(int slot, int button, ContainerInput input) {
			if (slot == 49) {
				openMain(player);
				return;
			}
			if (slot < 0 || slot >= 45 || slot >= claims.size()) {
				return;
			}
			new ClaimDetailView(player, claims.get(slot)).open();
		}
	}

	private static final class ClaimDetailView extends GuiView {
		private final ClaimRegion claim;

		private ClaimDetailView(ServerPlayer player, ClaimRegion claim) {
			super(player, 3);
			this.claim = claim;
		}

		@Override
		protected Component title() {
			return Text.legacy("\u00a76\u00a7l\u9886\u5730\u7ba1\u7406");
		}

		@Override
		protected void build() {
			int centerX = (claim.getX1() + claim.getX2()) / 2;
			int centerY = (claim.getY1() + claim.getY2()) / 2;
			int centerZ = (claim.getZ1() + claim.getZ2()) / 2;
			set(4, ItemUtil.named(Items.GRASS_BLOCK, "\u00a7b" + PlayerNames.name(claim.getOwner()) + " \u00a77\u7684\u9886\u5730",
				List.of("\u00a77\u4e16\u754c: " + WarpGui.dimensionName(claim.getDimension()),
					"\u00a77\u8303\u56f4: \u00a7e(" + claim.getX1() + ", " + claim.getY1() + ", " + claim.getZ1() + ") \u00a77\u2192 \u00a7e("
						+ claim.getX2() + ", " + claim.getY2() + ", " + claim.getZ2() + ")",
					"\u00a77\u4e2d\u5fc3: \u00a7e" + centerX + ", " + centerY + ", " + centerZ,
					"\u00a77\u4f53\u79ef: \u00a7e" + claim.getVolume() + " \u00a77\u65b9\u5757",
					"\u00a77\u4fe1\u4efb\u73a9\u5bb6: \u00a7e" + claim.getTrustedPlayers().size() + " \u00a77\u4eba")));
			set(11, ItemUtil.named(Items.ENDER_PEARL, "\u00a7a\u00a7l\u4f20\u9001\u81f3\u9886\u5730\u4e2d\u5fc3",
				"\u00a77\u4f20\u9001\u81f3 \u00a7e" + centerX + ", " + centerY + ", " + centerZ));
			set(13, ItemUtil.named(Items.GOLDEN_AXE, "\u00a76\u00a7l\u91cd\u65b0\u5708\u5730",
				"\u00a77\u5220\u9664\u65e7\u9886\u5730\u5e76\u521b\u5efa\u65b0\u7684", "\u00a77\u65b0\u9886\u5730\u5c06\u5206\u914d\u7ed9\u539f\u73a9\u5bb6"));
			set(15, ItemUtil.named(Items.REDSTONE_BLOCK, "\u00a7c\u00a7l\u5220\u9664\u9886\u5730", "\u00a77\u5220\u9664\u8be5\u9886\u5730"));
			set(22, ItemUtil.named(Items.BARRIER, "\u00a7c\u8fd4\u56de"));
			fillEmpty(button(" "));
		}

		@Override
		public void onClick(int slot, int button, ContainerInput input) {
			ClaimManager manager = FunstartMod.getInstance().getClaimManager();
			UUID owner = claim.getOwner();
			if (slot == 11) {
				ServerLevel level = TeleportUtil.level(claim.getDimension());
				if (level == null) {
					player.sendSystemMessage(Text.legacy("\u00a7c\u9886\u5730\u6240\u5728\u4e16\u754c\u4e0d\u53ef\u7528"));
					return;
				}
				int x = (claim.getX1() + claim.getX2()) / 2;
				int y = (claim.getY1() + claim.getY2()) / 2;
				int z = (claim.getZ1() + claim.getZ2()) / 2;
				TeleportUtil.teleport(player, level, x + 0.5, y + 0.5, z + 0.5, player.getYRot(), player.getXRot());
				player.sendSystemMessage(Text.legacy("\u00a7e[\u7ba1\u7406] \u00a7a\u5df2\u4f20\u9001\u81f3\u9886\u5730\u4e2d\u5fc3"));
				player.closeContainer();
			} else if (slot == 13) {
				manager.deleteClaim(owner);
				manager.setReclaimTarget(player.getUUID(), owner);
				manager.startClaimSession(player);
				player.sendSystemMessage(Text.legacy("\u00a76[\u7ba1\u7406] \u00a7a\u5df2\u5220\u9664\u65e7\u9886\u5730, \u8bf7\u91cd\u65b0\u9009\u62e9\u5708\u5730\u8303\u56f4"));
				player.sendSystemMessage(Text.legacy("\u00a77\u65b0\u9886\u5730\u521b\u5efa\u540e\u5c06\u5206\u914d\u7ed9\u539f\u73a9\u5bb6"));
			} else if (slot == 15) {
				manager.deleteClaim(owner);
				player.sendSystemMessage(Text.legacy("\u00a7e[\u7ba1\u7406] \u00a7a\u5df2\u5220\u9664\u8be5\u9886\u5730"));
				openMain(player);
			} else if (slot == 22) {
				new ClaimListView(player).open();
			}
		}
	}

	private static final class SettingsView extends GuiView {
		private SettingsView(ServerPlayer player) {
			super(player, 3);
		}

		@Override
		protected Component title() {
			return Text.legacy("\u00a76\u00a7l\u670d\u52a1\u5668\u8bbe\u7f6e");
		}

		@Override
		protected void build() {
			var settings = FunstartMod.getInstance().getServerSettings();
			set(10, ItemUtil.named(Items.COMPASS, "\u00a7e\u51fa\u751f\u70b9X\u534a\u5f84: \u00a7b" + settings.getSpawnRadiusX(),
				"\u00a77\u5f53\u524dX\u65b9\u5411\u534a\u5f84\u4e3a \u00b1" + settings.getSpawnRadiusX() + " \u683c", "\u00a7a\u70b9\u51fb\u540e\u5728\u804a\u5929\u6846\u8f93\u5165\u65b0\u6570\u503c"));
			set(11, ItemUtil.named(Items.COMPASS, "\u00a7e\u51fa\u751f\u70b9Z\u534a\u5f84: \u00a7b" + settings.getSpawnRadiusZ(),
				"\u00a77\u5f53\u524dZ\u65b9\u5411\u534a\u5f84\u4e3a \u00b1" + settings.getSpawnRadiusZ() + " \u683c", "\u00a7a\u70b9\u51fb\u540e\u5728\u804a\u5929\u6846\u8f93\u5165\u65b0\u6570\u503c"));
			set(12, ItemUtil.named(Items.REDSTONE, "\u00a7c\u00a7l\u91cd\u7f6e\u4e3a\u9ed8\u8ba4 \u00b1360", "\u00a77\u5c06X\u548cZ\u534a\u5f84\u90fd\u91cd\u7f6e\u4e3a \u00a7e360"));
			set(19, ItemUtil.named(settings.isAllowExplosiveThrow() ? Items.CONCRETE.green() : Items.CONCRETE.red(),
				settings.isAllowExplosiveThrow() ? "\u00a7a\u00a7l\u7206\u88c2\u6295\u63b7: \u5141\u8bb8" : "\u00a7c\u00a7l\u7206\u88c2\u6295\u63b7: \u7981\u6b62",
				"\u00a77\u70b9\u51fb\u5207\u6362\u5168\u5c40\u7206\u88c2\u6295\u63b7\u662f\u5426\u751f\u6548"));
			set(20, ItemUtil.named(settings.isArmorStandsProtected() ? Items.CONCRETE.red() : Items.CONCRETE.green(),
				settings.isArmorStandsProtected() ? "\u00a7c\u00a7l\u76d4\u7532\u67b6: \u53d7\u4fdd\u62a4" : "\u00a7a\u00a7l\u76d4\u7532\u67b6: \u53ef\u7834\u574f",
				"\u00a77\u70b9\u51fb\u5207\u6362\u76d4\u7532\u67b6\u662f\u5426\u88ab\u4fdd\u62a4"));
			set(21, ItemUtil.named(settings.isItemFramesProtected() ? Items.CONCRETE.red() : Items.CONCRETE.green(),
				settings.isItemFramesProtected() ? "\u00a7c\u00a7l\u7269\u54c1\u5c55\u793a\u6846: \u53d7\u4fdd\u62a4" : "\u00a7a\u00a7l\u7269\u54c1\u5c55\u793a\u6846: \u53ef\u7834\u574f",
				"\u00a77\u70b9\u51fb\u5207\u6362\u7269\u54c1\u5c55\u793a\u6846\u662f\u5426\u88ab\u4fdd\u62a4"));
			set(22, ItemUtil.named(settings.isPlayersInvulnerable() ? Items.CONCRETE.red() : Items.CONCRETE.green(),
				settings.isPlayersInvulnerable() ? "\u00a7c\u00a7l\u73a9\u5bb6\u65e0\u654c: \u5f00\u542f" : "\u00a7a\u00a7l\u73a9\u5bb6\u65e0\u654c: \u5173\u95ed",
				"\u00a77\u975e OP \u73a9\u5bb6\u514d\u75ab\u6240\u6709\u4f24\u5bb3"));
			set(26, ItemUtil.named(Items.BARRIER, "\u00a7c\u8fd4\u56de"));
			fillEmpty(button(" "));
		}

		@Override
		public void onClick(int slot, int button, ContainerInput input) {
			var settings = FunstartMod.getInstance().getServerSettings();
			switch (slot) {
				case 10 -> {
					player.closeContainer();
					FunstartMod.getInstance().addPendingChatAction(player.getUUID(), PendingChatType.ADMIN_SPAWN_RADIUS_X, null, 600L);
					player.sendSystemMessage(Text.legacy("\u00a76[\u8bbe\u7f6e] \u00a7e\u8bf7\u8f93\u5165\u65b0\u7684\u51fa\u751f\u70b9X\u534a\u5f84 (\u6b63\u6574\u6570, \u5f53\u524d: \u00a7b" + settings.getSpawnRadiusX() + "\u00a7e):"));
				}
				case 11 -> {
					player.closeContainer();
					FunstartMod.getInstance().addPendingChatAction(player.getUUID(), PendingChatType.ADMIN_SPAWN_RADIUS_Z, null, 600L);
					player.sendSystemMessage(Text.legacy("\u00a76[\u8bbe\u7f6e] \u00a7e\u8bf7\u8f93\u5165\u65b0\u7684\u51fa\u751f\u70b9Z\u534a\u5f84 (\u6b63\u6574\u6570, \u5f53\u524d: \u00a7b" + settings.getSpawnRadiusZ() + "\u00a7e):"));
				}
				case 12 -> {
					settings.resetSpawnRadius();
					player.sendSystemMessage(Text.legacy("\u00a76[\u8bbe\u7f6e] \u00a7a\u51fa\u751f\u70b9\u4fdd\u62a4\u533a\u5df2\u91cd\u7f6e\u4e3a \u00a7e\u00b1360 \u00a7a\u683c"));
					new SettingsView(player).open();
				}
				case 19 -> {
					settings.setAllowExplosiveThrow(!settings.isAllowExplosiveThrow());
					player.sendSystemMessage(Text.legacy("\u00a76[\u8bbe\u7f6e] \u00a7a\u7206\u88c2\u6295\u63b7\u5df2\u8bbe\u4e3a: \u00a7e" + (settings.isAllowExplosiveThrow() ? "\u5141\u8bb8" : "\u7981\u6b62")));
					new SettingsView(player).open();
				}
				case 20 -> {
					settings.setArmorStandsProtected(!settings.isArmorStandsProtected());
					player.sendSystemMessage(Text.legacy("\u00a76[\u8bbe\u7f6e] \u00a7a\u76d4\u7532\u67b6\u4fdd\u62a4\u5df2\u8bbe\u4e3a: \u00a7e" + (settings.isArmorStandsProtected() ? "\u53d7\u4fdd\u62a4" : "\u53ef\u7834\u574f")));
					new SettingsView(player).open();
				}
				case 21 -> {
					settings.setItemFramesProtected(!settings.isItemFramesProtected());
					player.sendSystemMessage(Text.legacy("\u00a76[\u8bbe\u7f6e] \u00a7a\u7269\u54c1\u5c55\u793a\u6846\u4fdd\u62a4\u5df2\u8bbe\u4e3a: \u00a7e" + (settings.isItemFramesProtected() ? "\u53d7\u4fdd\u62a4" : "\u53ef\u7834\u574f")));
					new SettingsView(player).open();
				}
				case 22 -> {
					settings.setPlayersInvulnerable(!settings.isPlayersInvulnerable());
					player.sendSystemMessage(Text.legacy("\u00a76[\u8bbe\u7f6e] \u00a7a\u73a9\u5bb6\u65e0\u654c\u5df2\u8bbe\u4e3a: \u00a7e" + (settings.isPlayersInvulnerable() ? "\u5f00\u542f" : "\u5173\u95ed")));
					new SettingsView(player).open();
				}
				case 26 -> openMain(player);
				default -> {
				}
			}
		}
	}
}
