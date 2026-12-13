package moe.hinakusoft.funstart.listener;

import moe.hinakusoft.funstart.FunstartMod;
import moe.hinakusoft.funstart.gui.GuiView;
import moe.hinakusoft.funstart.manager.WarpManager;
import moe.hinakusoft.funstart.model.ClaimRegion;
import moe.hinakusoft.funstart.model.PlayerData;
import moe.hinakusoft.funstart.model.WarpPoint;
import moe.hinakusoft.funstart.util.ItemUtil;
import moe.hinakusoft.funstart.util.PlayerNames;
import moe.hinakusoft.funstart.util.TeleportUtil;
import moe.hinakusoft.funstart.util.Text;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.levelgen.Heightmap;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;

public final class WarpGui {
	private static final int PAGE_SIZE = 45;

	private WarpGui() {
	}

	public static void openMain(ServerPlayer player) {
		new MainView(player).open();
	}

	public static void openTeleportList(ServerPlayer player, int page, boolean deleteMode) {
		new TeleportListView(player, page, deleteMode).open();
	}

	public static void openShareSelection(ServerPlayer player) {
		new ShareSelectView(player).open();
	}

	public static void openShareTarget(ServerPlayer player, String warpId) {
		new ShareTargetView(player, warpId).open();
	}

	public static void openPendingShares(ServerPlayer player) {
		new PendingSharesView(player).open();
	}

	public static void openCreateConfirm(ServerPlayer player, String warpName) {
		new CreateConfirmView(player, warpName).open();
	}

	public static String dimensionName(String key) {
		if (key == null) {
			return "\u672a\u77e5";
		}
		String lower = key.toLowerCase();
		if (lower.contains("nether")) {
			return "\u4e0b\u754c";
		}
		if (lower.contains("end")) {
			return "\u672b\u5730";
		}
		if (lower.contains("overworld")) {
			return "\u4e3b\u4e16\u754c";
		}
		return key;
	}

	private static ItemStack warpIcon(WarpPoint warp) {
		String key = warp.getDimension() == null ? "" : warp.getDimension().toLowerCase();
		Item item = Items.GRASS_BLOCK;
		if (key.contains("nether")) {
			item = Items.NETHERRACK;
		} else if (key.contains("end")) {
			item = Items.END_STONE;
		}
		return ItemUtil.make(item);
	}

	private static double cost(ServerPlayer player, WarpPoint warp) {
		if (!player.level().dimension().identifier().toString().equals(warp.getDimension())) {
			return 100.0;
		}
		double dx = player.getX() - warp.getX();
		double dy = player.getY() - warp.getY();
		double dz = player.getZ() - warp.getZ();
		return Math.max(1.0, Math.sqrt(dx * dx + dy * dy + dz * dz) / 100.0);
	}

	private static String distance(ServerPlayer player, WarpPoint warp) {
		if (!player.level().dimension().identifier().toString().equals(warp.getDimension())) {
			return "\u00a7c\u8de8\u4e16\u754c";
		}
		double dx = player.getX() - warp.getX();
		double dy = player.getY() - warp.getY();
		double dz = player.getZ() - warp.getZ();
		double value = Math.sqrt(dx * dx + dy * dy + dz * dz);
		if (value < 1000) {
			return String.format("%.0f \u00a77\u7c73", value);
		}
		return String.format("%.1f \u00a77\u5343\u7c73", value / 1000.0);
	}

	private static boolean nearClaim(ServerLevel level, int x, int z) {
		String dimension = level.dimension().identifier().toString();
		for (ClaimRegion claim : FunstartMod.getInstance().getClaimManager().getAllClaims()) {
			if (!dimension.equals(claim.getDimension())) {
				continue;
			}
			double cx = (claim.getX1() + claim.getX2()) / 2.0;
			double cz = (claim.getZ1() + claim.getZ2()) / 2.0;
			if (Math.abs(x - cx) < 5 * 16 || Math.abs(z - cz) < 5 * 16) {
				return true;
			}
		}
		return false;
	}

	private static void teleport(ServerPlayer player, WarpPoint warp) {
		FunstartMod mod = FunstartMod.getInstance();
		ServerLevel level = TeleportUtil.level(warp.getDimension());
		if (level == null) {
			player.sendSystemMessage(Text.legacy("\u00a7c\u4f20\u9001\u70b9\u6240\u5728\u4e16\u754c\u4e0d\u53ef\u7528"));
			return;
		}
		PlayerData data = mod.getPlayerDataManager().get(player);
		double cost = cost(player, warp);
		if (data.getPoints() < cost) {
			player.sendSystemMessage(Text.legacy("\u00a7c\u70b9\u6570\u4e0d\u8db3! \u9700\u8981 \u00a7e" + PlayerData.fmt(cost) + " \u00a7c\u70b9"));
			return;
		}
		player.closeContainer();
		boolean success = TeleportUtil.teleport(player, level, warp.getX(), warp.getY(), warp.getZ(), warp.getYaw(), warp.getPitch());
		if (!success) {
			player.sendSystemMessage(Text.legacy("\u00a7c\u4f20\u9001\u5931\u8d25"));
			return;
		}
		data.deductPoints(cost);
		mod.getPlayerDataManager().save(player);
		player.sendSystemMessage(Text.legacy("\u00a7e[Funstart] \u00a7a\u5df2\u4f20\u9001\u5230 \u00a7b" + warp.getName()
			+ " \u00a7a, \u6d88\u8017 \u00a7e" + PlayerData.fmt(cost) + " \u00a7a\u70b9, \u5269\u4f59 \u00a7e"
			+ PlayerData.fmt(data.getPoints()) + " \u00a7a\u70b9"));
	}

	public static void randomTeleport(ServerPlayer player) {
		FunstartMod mod = FunstartMod.getInstance();
		PlayerData data = mod.getPlayerDataManager().get(player);
		if (data.getPoints() < 10.0) {
			player.sendSystemMessage(Text.legacy("\u00a7c\u70b9\u6570\u4e0d\u8db3! \u9700\u8981 \u00a7e10 \u00a7c\u70b9"));
			return;
		}
		ServerLevel level = player.level();
		int radius = 10_000;
		int minY = level.getMinY() + 5;
		int maxY = level.getMaxY() - 5;
		BlockPos target = null;
		for (int attempt = 0; attempt < 100 && target == null; attempt++) {
			int x = ThreadLocalRandom.current().nextInt(-radius, radius);
			int z = ThreadLocalRandom.current().nextInt(-radius, radius);
			if (level.getChunkSource().hasChunk(x >> 4, z >> 4)) {
				continue;
			}
			if (nearClaim(level, x, z)) {
				continue;
			}
			int height = level.getHeight(Heightmap.Types.WORLD_SURFACE, x, z);
			if (height < minY || height > maxY) {
				continue;
			}
			if (!level.getBlockState(new BlockPos(x, height + 1, z)).isAir()
				|| !level.getBlockState(new BlockPos(x, height + 2, z)).isAir()) {
				continue;
			}
			target = new BlockPos(x, height + 1, z);
		}
		if (target == null) {
			for (int attempt = 0; attempt < 200 && target == null; attempt++) {
				int x = ThreadLocalRandom.current().nextInt(-radius, radius);
				int z = ThreadLocalRandom.current().nextInt(-radius, radius);
				if (nearClaim(level, x, z)) {
					continue;
				}
				int height = level.getHeight(Heightmap.Types.WORLD_SURFACE, x, z);
				if (height < minY || height > maxY) {
					continue;
				}
				if (!level.getBlockState(new BlockPos(x, height + 1, z)).isAir()
					|| !level.getBlockState(new BlockPos(x, height + 2, z)).isAir()) {
					continue;
				}
				target = new BlockPos(x, height + 1, z);
			}
		}
		if (target == null) {
			player.sendSystemMessage(Text.legacy("\u00a7c\u672a\u627e\u5230\u5408\u9002\u7684\u4f20\u9001\u4f4d\u7f6e\uff0c\u8bf7\u7a0d\u540e\u518d\u8bd5"));
			return;
		}
		player.closeContainer();
		boolean success = TeleportUtil.teleport(player, level, target.getX() + 0.5, target.getY(), target.getZ() + 0.5, player.getYRot(), player.getXRot());
		if (!success) {
			player.sendSystemMessage(Text.legacy("\u00a75[\u968f\u673a\u4f20\u9001] \u00a7c\u4f20\u9001\u5931\u8d25\uff0c\u70b9\u6570\u672a\u6263\u9664"));
			return;
		}
		data.deductPoints(10.0);
		mod.getPlayerDataManager().save(player);
		player.sendSystemMessage(Text.legacy("\u00a75[\u968f\u673a\u4f20\u9001] \u00a7a\u5df2\u4f20\u9001, \u6d88\u8017 \u00a7e10 \u00a7a\u70b9, \u5269\u4f59 \u00a7e"
			+ PlayerData.fmt(data.getPoints()) + " \u00a7a\u70b9"));
	}

	private static final class MainView extends GuiView {
		private MainView(ServerPlayer player) {
			super(player, 3);
		}

		@Override
		protected Component title() {
			return Text.legacy("\u00a78\u26a1 \u4f20\u9001\u70b9\u7cfb\u7edf");
		}

		@Override
		protected void build() {
			set(10, ItemUtil.named(Items.ENDER_PEARL, "\u00a7a\u00a7l\u4f20\u9001\u4f20\u9001\u70b9",
				"\u00a77\u67e5\u770b\u6240\u6709\u53ef\u7528\u4f20\u9001\u70b9", "\u00a77\u70b9\u51fb\u4f20\u9001\u6216\u5220\u9664"));
			set(12, ItemUtil.named(Items.COMPASS, "\u00a76\u00a7l\u5206\u4eab\u4f20\u9001\u70b9",
				"\u00a77\u5206\u4eab\u4f60\u7684\u4f20\u9001\u70b9\u7ed9\u5176\u4ed6\u73a9\u5bb6", "\u00a77\u7eaf\u9762\u677f\u64cd\u4f5c"));
			set(14, ItemUtil.named(Items.NETHER_STAR, "\u00a7b\u00a7l\u521b\u5efa\u4f20\u9001\u70b9",
				"\u00a77\u5728\u5f53\u524d\u4f4d\u7f6e\u521b\u5efa\u4f20\u9001\u70b9", "\u00a7a\u70b9\u51fb\u540e\u5728\u804a\u5929\u6846\u8f93\u5165\u540d\u79f0"));

			FunstartMod mod = FunstartMod.getInstance();
			int available = mod.getWarpManager().getAvailableWarps(player).size();
			int own = mod.getWarpManager().getOwnWarps(player.getUUID()).size();
			set(22, ItemUtil.playerHead(player, "\u00a7b" + player.getGameProfile().name(),
				List.of("\u00a77\u53ef\u7528\u4f20\u9001\u70b9: \u00a7e" + available,
					"\u00a77\u62e5\u6709\u7684\u4f20\u9001\u70b9: \u00a7e" + own)));
			fillEmpty(button(" "));
		}

		@Override
		public void onClick(int slot, int button, ContainerInput input) {
			switch (slot) {
				case 10 -> openTeleportList(player, 0, false);
				case 12 -> openShareSelection(player);
				case 14 -> {
					player.closeContainer();
					FunstartMod.getInstance().startWarpCreation(player);
				}
				default -> {
				}
			}
		}
	}

	private static final class TeleportListView extends GuiView {
		private int page;
		private boolean deleteMode;
		private List<WarpPoint> warps;

		private TeleportListView(ServerPlayer player, int page, boolean deleteMode) {
			super(player, 6);
			this.warps = new ArrayList<>();
			ClaimRegion claim = FunstartMod.getInstance().getClaimManager().getClaimByOwner(player.getUUID());
			if (claim != null) {
				warps.add(new WarpPoint("__claim__", "\u00a7d\u6211\u7684\u9886\u5730", player.getUUID(), claim.getDimension(),
					(claim.getX1() + claim.getX2()) / 2.0, claim.getY1(), (claim.getZ1() + claim.getZ2()) / 2.0, 0f, 0f));
			}
			warps.addAll(FunstartMod.getInstance().getWarpManager().getAvailableWarps(player));
			int totalPages = Math.max(1, (warps.size() + PAGE_SIZE - 1) / PAGE_SIZE);
			this.page = Math.max(0, Math.min(page, totalPages - 1));
			this.deleteMode = deleteMode;
		}

		@Override
		protected Component title() {
			int totalPages = Math.max(1, (warps.size() + PAGE_SIZE - 1) / PAGE_SIZE);
			return deleteMode
				? Text.legacy("\u00a7c\u00a7l\u5220\u9664\u4f20\u9001\u70b9")
				: Text.legacy("\u00a78\u4f20\u9001\u70b9 (\u7b2c" + (page + 1) + "/" + totalPages + "\u9875)");
		}

		@Override
		protected void build() {
			int start = page * PAGE_SIZE;
			for (int slot = 0; slot < PAGE_SIZE && start + slot < warps.size(); slot++) {
				WarpPoint warp = warps.get(start + slot);
				boolean claimEntry = warp.getId().equals("__claim__");
				boolean shared = !claimEntry && !warp.getOwner().equals(player.getUUID());
				ItemStack item = claimEntry ? ItemUtil.make(Items.CHEST) : warpIcon(warp);
				List<String> lore = new ArrayList<>();
				if (deleteMode) {
					lore.add(claimEntry ? "\u00a7e\u8bf7\u5728\u9886\u5730\u7ba1\u7406\u754c\u9762\u5220\u9664\u9886\u5730" : "\u00a7c\u00a7l\u70b9\u51fb\u5220\u9664\u6b64\u4f20\u9001\u70b9");
				} else {
					lore.add("\u00a77\u4e16\u754c: \u00a7f" + dimensionName(warp.getDimension()));
					lore.add("\u00a77\u5750\u6807: \u00a7f" + (int) warp.getX() + ", " + (int) warp.getY() + ", " + (int) warp.getZ());
					lore.add("\u00a77\u8ddd\u79bb: \u00a7f" + distance(player, warp));
					lore.add(claimEntry ? "\u00a7a\u514d\u8d39\u4f20\u9001" : "\u00a7e\u4f20\u9001: " + PlayerData.fmt(cost(player, warp)) + " \u70b9");
				}
				if (shared) {
					lore.add("\u00a77\u5206\u4eab\u8005: \u00a7b" + PlayerNames.name(warp.getOwner()));
				}
				set(slot, ItemUtil.named(item, "\u00a7b" + warp.getName(), lore));
			}
			int totalPages = Math.max(1, (warps.size() + PAGE_SIZE - 1) / PAGE_SIZE);
			if (page > 0) {
				set(45, ItemUtil.named(Items.ARROW, "\u00a7a\u4e0a\u4e00\u9875", "\u00a77\u7b2c" + page + "\u9875"));
			}
			if (deleteMode) {
				set(46, ItemUtil.named(Items.REDSTONE_BLOCK, "\u00a7c\u00a7l\u9000\u51fa\u5220\u9664\u6a21\u5f0f", "\u00a77\u70b9\u51fb\u9000\u51fa\u5220\u9664\u6a21\u5f0f"));
			} else {
				set(46, ItemUtil.named(Items.TNT, "\u00a7c\u00a7l\u5220\u9664\u4f20\u9001\u70b9",
					"\u00a77\u70b9\u51fb\u8fdb\u5165\u5220\u9664\u6a21\u5f0f", "\u00a7c\u6ce8\u610f: \u53ea\u80fd\u5220\u9664\u81ea\u5df1\u7684\u4f20\u9001\u70b9"));
			}
			set(49, ItemUtil.named(Items.BARRIER, "\u00a7c\u8fd4\u56de"));
			set(52, ItemUtil.named(Items.COMPASS, "\u00a75\u00a7l\u968f\u673a\u4f20\u9001",
				"\u00a77\u6d88\u8017 \u00a7e10 \u00a77\u70b9\u6570", "\u00a77\u4f18\u5148\u5728\u672a\u63a2\u7d22\u533a\u5757\u4f20\u9001", "\u00a7a\u70b9\u51fb\u968f\u673a\u4f20\u9001"));
			if (page + 1 < totalPages) {
				set(53, ItemUtil.named(Items.ARROW, "\u00a7a\u4e0b\u4e00\u9875", "\u00a77\u7b2c" + (page + 2) + "\u9875"));
			}
			fillEmpty(button(" "));
		}

		@Override
		public void onClick(int slot, int button, ContainerInput input) {
			if (slot == 49) {
				openMain(player);
				return;
			}
			if (slot == 45 && page > 0) {
				openTeleportList(player, page - 1, deleteMode);
				return;
			}
			if (slot == 46) {
				openTeleportList(player, page, !deleteMode);
				return;
			}
			if (slot == 52) {
				randomTeleport(player);
				return;
			}
			if (slot == 53) {
				openTeleportList(player, page + 1, deleteMode);
				return;
			}
			if (slot < 0 || slot >= PAGE_SIZE) {
				return;
			}
			int index = page * PAGE_SIZE + slot;
			if (index < 0 || index >= warps.size()) {
				return;
			}
			WarpPoint warp = warps.get(index);
			boolean claimEntry = warp.getId().equals("__claim__");
			boolean own = warp.getOwner().equals(player.getUUID());
			if (claimEntry) {
				if (deleteMode) {
					player.sendSystemMessage(Text.legacy("\u00a7c\u8bf7\u5728\u9886\u5730\u7ba1\u7406\u754c\u9762\u5220\u9664\u9886\u5730"));
				} else {
					ServerLevel level = TeleportUtil.level(warp.getDimension());
					if (level == null) {
						player.sendSystemMessage(Text.legacy("\u00a7c\u9886\u5730\u6240\u5728\u4e16\u754c\u4e0d\u53ef\u7528"));
						return;
					}
					player.closeContainer();
					if (TeleportUtil.teleport(player, level, warp.getX(), warp.getY(), warp.getZ(), player.getYRot(), player.getXRot())) {
						player.sendSystemMessage(Text.legacy("\u00a7e[Funstart] \u00a7a\u5df2\u4f20\u9001\u5230\u9886\u5730, \u00a7a\u514d\u8d39"));
					} else {
						player.sendSystemMessage(Text.legacy("\u00a7c\u4f20\u9001\u5931\u8d25"));
					}
				}
				return;
			}
			if (deleteMode) {
				FunstartMod mod = FunstartMod.getInstance();
				if (!own) {
					PlayerData data = mod.getPlayerDataManager().get(player);
					data.getAcceptedShares().remove(warp.getId());
					mod.getPlayerDataManager().save(player);
					player.sendSystemMessage(Text.legacy("\u00a7e[Funstart] \u00a7a\u5df2\u79fb\u9664\u5206\u4eab\u4f20\u9001\u70b9 \u00a7b" + warp.getName()));
				} else {
					mod.getWarpManager().deleteWarp(warp.getId(), player.getUUID());
					mod.getPlayerDataManager().cleanAcceptedShares(warp.getId());
					player.sendSystemMessage(Text.legacy("\u00a7e[Funstart] \u00a7a\u5df2\u5220\u9664\u4f20\u9001\u70b9 \u00a7b" + warp.getName()));
				}
				openTeleportList(player, page, deleteMode);
				return;
			}
			teleport(player, warp);
		}
	}

	private static final class ShareSelectView extends GuiView {
		private final List<WarpPoint> warps;

		private ShareSelectView(ServerPlayer player) {
			super(player, 6);
			warps = FunstartMod.getInstance().getWarpManager().getOwnWarps(player.getUUID());
		}

		@Override
		protected Component title() {
			return Text.legacy("\u00a76\u9009\u62e9\u8981\u5206\u4eab\u7684\u4f20\u9001\u70b9");
		}

		@Override
		protected void build() {
			for (int i = 0; i < Math.min(45, warps.size()); i++) {
				WarpPoint warp = warps.get(i);
				set(i, ItemUtil.named(warpIcon(warp), "\u00a7b" + warp.getName(),
					List.of("\u00a77\u4e16\u754c: \u00a7f" + dimensionName(warp.getDimension()),
						"\u00a77\u5750\u6807: \u00a7f" + (int) warp.getX() + ", " + (int) warp.getY() + ", " + (int) warp.getZ(),
						"\u00a7e\u70b9\u51fb\u9009\u62e9\u5206\u4eab")));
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
			if (slot >= 0 && slot < 45 && slot < warps.size()) {
				openShareTarget(player, warps.get(slot).getId());
			}
		}
	}

	private static final class ShareTargetView extends GuiView {
		private final String warpId;
		private final List<ServerPlayer> online;

		private ShareTargetView(ServerPlayer player, String warpId) {
			super(player, 6);
			this.warpId = warpId;
			this.online = new ArrayList<>(player.level().getServer().getPlayerList().getPlayers());
			this.online.remove(player);
		}

		@Override
		protected Component title() {
			return Text.legacy("\u00a76\u9009\u62e9\u8981\u5206\u4eab\u7684\u73a9\u5bb6");
		}

		@Override
		protected void build() {
			for (int i = 0; i < Math.min(45, online.size()); i++) {
				ServerPlayer target = online.get(i);
				set(i, ItemUtil.playerHead(target, "\u00a7b" + target.getGameProfile().name(), List.of()));
			}
			set(49, ItemUtil.named(Items.BARRIER, "\u00a7c\u8fd4\u56de"));
			fillEmpty(button(" "));
		}

		@Override
		public void onClick(int slot, int button, ContainerInput input) {
			if (slot == 49) {
				openShareSelection(player);
				return;
			}
			if (slot < 0 || slot >= 45 || slot >= online.size()) {
				return;
			}
			FunstartMod mod = FunstartMod.getInstance();
			WarpPoint warp = mod.getWarpManager().getWarp(warpId);
			if (warp == null) {
				player.sendSystemMessage(Text.legacy("\u00a7c\u8be5\u4f20\u9001\u70b9\u5df2\u4e0d\u5b58\u5728"));
				player.closeContainer();
				return;
			}
			ServerPlayer target = online.get(slot);
			mod.getWarpManager().sendShareRequest(player.getUUID(), target.getUUID(), warpId);
			player.closeContainer();
			player.sendSystemMessage(Text.legacy("\u00a7e[Funstart] \u00a7a\u5df2\u5411 \u00a7b" + target.getGameProfile().name()
				+ " \u00a7a\u5206\u4eab\u4f20\u9001\u70b9 \u00a7b" + warp.getName()));
			target.sendSystemMessage(Text.legacy("\u00a7e[Funstart] \u00a7b" + player.getGameProfile().name()
				+ " \u00a7a\u5411\u4f60\u5206\u4eab\u4e86\u4f20\u9001\u70b9 \u00a7b" + warp.getName()));
			openPendingShares(target);
		}
	}

	private static final class PendingSharesView extends GuiView {
		private final List<WarpManager.ShareRequest> pending;

		private PendingSharesView(ServerPlayer player) {
			super(player, 6);
			pending = FunstartMod.getInstance().getWarpManager().getPendingShares(player.getUUID());
		}

		@Override
		protected Component title() {
			return Text.legacy("\u00a7d\u5f85\u5904\u7406\u7684\u5206\u4eab\u8bf7\u6c42");
		}

		@Override
		protected void build() {
			int slot = 0;
			for (WarpManager.ShareRequest request : pending) {
				if (slot + 3 > 54) {
					break;
				}
				WarpPoint warp = FunstartMod.getInstance().getWarpManager().getWarp(request.warpId());
				String warpName = warp == null ? "\u00a7c\u5df2\u5220\u9664" : warp.getName();
				String fromName = PlayerNames.name(request.from());
				set(slot++, ItemUtil.playerHead(request.from(), "\u00a7b" + fromName, List.of("\u00a77\u4f20\u9001\u70b9: \u00a7f" + warpName)));
				set(slot++, ItemUtil.named(Items.CONCRETE.lime(), "\u00a7a\u00a7l\u63a5\u53d7",
					"\u00a77\u70b9\u51fb\u63a5\u53d7 \u00a7b" + fromName + " \u00a77\u7684\u5206\u4eab"));
				set(slot++, ItemUtil.named(Items.CONCRETE.red(), "\u00a7c\u00a7l\u62d2\u7edd",
					"\u00a77\u70b9\u51fb\u62d2\u7edd \u00a7b" + fromName + " \u00a77\u7684\u5206\u4eab"));
			}
			set(49, ItemUtil.named(Items.BARRIER, "\u00a7c\u8fd4\u56de"));
			fillEmpty(button(" "));
		}

		@Override
		public void onClick(int slot, int button, ContainerInput input) {
			if (slot == 49) {
				player.closeContainer();
				return;
			}
			int index = slot / 3;
			int sub = slot % 3;
			if (index >= pending.size()) {
				return;
			}
			WarpManager.ShareRequest request = pending.get(index);
			UUID from = request.from();
			if (sub == 1) {
				accept(player, from);
			} else if (sub == 2) {
				deny(player, from);
			}
		}

		private static void accept(ServerPlayer player, UUID from) {
			FunstartMod mod = FunstartMod.getInstance();
			WarpManager.ShareRequest request = mod.getWarpManager().acceptShare(player.getUUID(), from);
			if (request == null) {
				player.sendSystemMessage(Text.legacy("\u00a7c\u8be5\u5206\u4eab\u8bf7\u6c42\u5df2\u5931\u6548"));
				openPendingShares(player);
				return;
			}
			WarpPoint warp = mod.getWarpManager().getWarp(request.warpId());
			if (warp == null) {
				player.sendSystemMessage(Text.legacy("\u00a7c\u8be5\u4f20\u9001\u70b9\u5df2\u4e0d\u5b58\u5728"));
				openPendingShares(player);
				return;
			}
			PlayerData data = mod.getPlayerDataManager().get(player);
			data.getAcceptedShares().add(warp.getId());
			mod.getPlayerDataManager().save(player);
			player.sendSystemMessage(Text.legacy("\u00a7e[Funstart] \u00a7a\u5df2\u63a5\u53d7 \u00a7b" + PlayerNames.name(from)
				+ " \u00a7a\u7684\u4f20\u9001\u70b9 \u00a7b" + warp.getName()));
			ServerPlayer sender = mod.server().getPlayerList().getPlayer(from);
			if (sender != null) {
				sender.sendSystemMessage(Text.legacy("\u00a7e[Funstart] \u00a7b" + player.getGameProfile().name()
					+ " \u00a7a\u5df2\u63a5\u53d7\u4f60\u5206\u4eab\u7684\u4f20\u9001\u70b9 \u00a7b" + warp.getName()));
			}
			openPendingShares(player);
		}

		private static void deny(ServerPlayer player, UUID from) {
			FunstartMod mod = FunstartMod.getInstance();
			mod.getWarpManager().denyShare(player.getUUID(), from);
			player.sendSystemMessage(Text.legacy("\u00a7c\u5df2\u62d2\u7edd \u00a7b" + PlayerNames.name(from) + " \u00a7c\u7684\u5206\u4eab\u8bf7\u6c42"));
			ServerPlayer sender = mod.server().getPlayerList().getPlayer(from);
			if (sender != null) {
				sender.sendSystemMessage(Text.legacy("\u00a7e[Funstart] \u00a7b" + player.getGameProfile().name() + " \u00a7c\u5df2\u62d2\u7edd\u4f60\u7684\u5206\u4eab\u8bf7\u6c42"));
			}
			openPendingShares(player);
		}
	}

	private static final class CreateConfirmView extends GuiView {
		private final String warpName;

		private CreateConfirmView(ServerPlayer player, String warpName) {
			super(player, 1);
			this.warpName = warpName;
		}

		@Override
		protected Component title() {
			return Text.legacy("\u00a76\u786e\u8ba4\u521b\u5efa\u4f20\u9001\u70b9");
		}

		@Override
		protected void build() {
			set(2, ItemUtil.named(Items.CONCRETE.green(), "\u00a7a\u00a7l\u786e\u8ba4", "\u00a77\u521b\u5efa\u4f20\u9001\u70b9 \u00a7b" + warpName));
			set(4, ItemUtil.named(Items.CONCRETE.yellow(), "\u00a7e\u00a7l\u4fee\u6539", "\u00a77\u91cd\u65b0\u8f93\u5165\u4f20\u9001\u70b9\u540d\u79f0"));
			set(6, ItemUtil.named(Items.CONCRETE.red(), "\u00a7c\u00a7l\u53d6\u6d88", "\u00a77\u53d6\u6d88\u521b\u5efa\u4f20\u9001\u70b9"));
			set(8, ItemUtil.named(Items.BARRIER, "\u00a7c\u5173\u95ed"));
			fillEmpty(button(" "));
		}

		@Override
		public void onClick(int slot, int button, ContainerInput input) {
			FunstartMod mod = FunstartMod.getInstance();
			if (slot == 2) {
				if (warpName.isEmpty()) {
					player.sendSystemMessage(Text.legacy("\u00a7c\u4f20\u9001\u70b9\u540d\u79f0\u65e0\u6548"));
					player.closeContainer();
					return;
				}
				if (mod.getWarpManager().warpExists(warpName, player.getUUID())) {
					player.sendSystemMessage(Text.legacy("\u00a7c\u5df2\u5b58\u5728\u540c\u540d\u4f20\u9001\u70b9"));
					openCreateConfirm(player, warpName);
					return;
				}
				mod.getWarpManager().createWarp(warpName, player.getUUID(), player);
				mod.getPendingWarps().remove(player.getUUID());
				player.sendSystemMessage(Text.legacy("\u00a7e[Funstart] \u00a7a\u5df2\u521b\u5efa\u4f20\u9001\u70b9 \u00a7b" + warpName));
				player.closeContainer();
			} else if (slot == 4) {
				player.closeContainer();
				mod.startWarpCreation(player);
			} else if (slot == 6 || slot == 8) {
				mod.getPendingWarps().remove(player.getUUID());
				player.sendSystemMessage(Text.legacy("\u00a7c\u5df2\u53d6\u6d88\u521b\u5efa\u4f20\u9001\u70b9"));
				player.closeContainer();
			}
		}
	}
}
