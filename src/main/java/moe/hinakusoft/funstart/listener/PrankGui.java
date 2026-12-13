package moe.hinakusoft.funstart.listener;

import moe.hinakusoft.funstart.FunstartMod;
import moe.hinakusoft.funstart.gui.GuiView;
import moe.hinakusoft.funstart.manager.ClaimManager;
import moe.hinakusoft.funstart.util.ItemUtil;
import moe.hinakusoft.funstart.util.Text;
import moe.hinakusoft.funstart.util.TickScheduler;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.LightningBolt;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public final class PrankGui {
	private static final Set<UUID> INVISIBLE = ConcurrentHashMap.newKeySet();
	private static boolean started;

	private PrankGui() {
	}

	public static void startTasks() {
		if (started) {
			return;
		}
		started = true;
		TickScheduler.runTimer(20L, () -> {
			if (FunstartMod.getInstance().server() == null) {
				return;
			}
			for (UUID uuid : INVISIBLE) {
				ServerPlayer player = FunstartMod.getInstance().server().getPlayerList().getPlayer(uuid);
				if (player != null) {
					player.sendOverlayMessage(Text.legacy("\u00a77[\u00a78\u9690\u8eab\u4e2d\u00a77]"));
				}
			}
		});
	}

	public static void cleanup(ServerPlayer player) {
		if (INVISIBLE.remove(player.getUUID())) {
			player.removeEffect(MobEffects.INVISIBILITY);
		}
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
			return Text.legacy("\u00a75\u00a7l\u6076\u641e\u9762\u677f");
		}

		@Override
		protected void build() {
			boolean invisible = INVISIBLE.contains(player.getUUID());
			set(10, ItemUtil.named(invisible ? Items.GLASS : Items.TINTED_GLASS,
				(invisible ? "\u00a7a" : "\u00a77") + "\u00a7l\u5b8c\u5168\u9690\u8eab",
				invisible ? "\u00a77\u72b6\u6001: \u00a7a\u5df2\u5f00\u542f" : "\u00a77\u72b6\u6001: \u00a7c\u5df2\u5173\u95ed",
				"\u00a7e\u70b9\u51fb" + (invisible ? "\u5173\u95ed" : "\u5f00\u542f")));
			set(12, ItemUtil.named(Items.LIGHTNING_ROD.asList().get(0), "\u00a7e\u00a7l\u5288\u4e2a\u96f7\u5427", "\u00a77\u5728\u539f\u5730\u653e\u4e00\u9053\u95ea\u7535"));
			set(14, ItemUtil.named(Items.TNT, "\u00a7c\u00a7l\u865a\u5047\u7206\u70b8", "\u00a77\u4ea7\u751f\u65e0\u4f24\u5bb3\u7684\u7206\u70b8\u7279\u6548"));
			set(16, ItemUtil.named(Items.ENDER_CHEST, "\u00a76\u00a7l\u79fb\u52a8\u7269\u54c1\u680f", "\u00a77\u67e5\u770b\u5176\u4ed6\u73a9\u5bb6\u7684\u80cc\u5305"));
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
				case 10 -> toggleInvisibility(player);
				case 12 -> {
					ServerLevel level = player.level();
					LightningBolt bolt = EntityTypes.LIGHTNING_BOLT.spawn(level, player.blockPosition(), EntitySpawnReason.COMMAND);
					if (bolt != null) {
						bolt.setCause(player);
					}
					player.closeContainer();
				}
				case 14 -> {
					ServerLevel level = player.level();
					level.explode(null, player.getX(), player.getY(), player.getZ(), 0f, Level.ExplosionInteraction.NONE);
					player.closeContainer();
				}
				case 16 -> new InventorySelectView(player).open();
				case 26 -> player.closeContainer();
				default -> {
				}
			}
		}

		private static void toggleInvisibility(ServerPlayer player) {
			UUID uuid = player.getUUID();
			if (INVISIBLE.contains(uuid)) {
				INVISIBLE.remove(uuid);
				player.removeEffect(MobEffects.INVISIBILITY);
			} else {
				INVISIBLE.add(uuid);
				player.addEffect(new MobEffectInstance(MobEffects.INVISIBILITY,
					MobEffectInstance.INFINITE_DURATION, 0, false, false));
				player.sendOverlayMessage(Text.legacy("\u00a77[\u00a78\u9690\u8eab\u4e2dawa\u00a77]"));
			}
			openMain(player);
		}
	}

	private static final class InventorySelectView extends GuiView {
		private final List<ServerPlayer> online;

		private InventorySelectView(ServerPlayer player) {
			super(player, 6);
			online = new ArrayList<>(player.level().getServer().getPlayerList().getPlayers());
			online.remove(player);
		}

		@Override
		protected Component title() {
			return Text.legacy("\u00a76\u9009\u62e9\u73a9\u5bb6\u67e5\u770b\u7269\u54c1\u680f");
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
			new InventoryView(player, online.get(slot)).open();
		}
	}

	private static final class InventoryView extends GuiView {
		private final ServerPlayer target;

		private InventoryView(ServerPlayer player, ServerPlayer target) {
			super(player, 6);
			this.target = target;
		}

		@Override
		protected Component title() {
			return Text.legacy("\u00a76" + target.getGameProfile().name() + " \u7684\u7269\u54c1\u680f");
		}

		@Override
		protected void build() {
			var inventory = target.getInventory();
			for (int i = 0; i < 9; i++) {
				ItemStack stack = inventory.getItem(i);
				if (!stack.isEmpty()) {
					set(i, stack.copy());
				}
			}
			for (int i = 9; i < 36; i++) {
				ItemStack stack = inventory.getItem(i);
				if (!stack.isEmpty()) {
					set(i + 9, stack.copy());
				}
			}
			set(36, target.getItemBySlot(net.minecraft.world.entity.EquipmentSlot.HEAD).copy());
			set(37, target.getItemBySlot(net.minecraft.world.entity.EquipmentSlot.CHEST).copy());
			set(38, target.getItemBySlot(net.minecraft.world.entity.EquipmentSlot.LEGS).copy());
			set(39, target.getItemBySlot(net.minecraft.world.entity.EquipmentSlot.FEET).copy());
			set(40, target.getItemBySlot(net.minecraft.world.entity.EquipmentSlot.OFFHAND).copy());
			set(45, ItemUtil.named(Items.DIAMOND_HELMET, "\u00a7b\u5934\u76d4"));
			set(46, ItemUtil.named(Items.DIAMOND_CHESTPLATE, "\u00a7b\u80f8\u7532"));
			set(47, ItemUtil.named(Items.DIAMOND_LEGGINGS, "\u00a7b\u62a4\u817f"));
			set(48, ItemUtil.named(Items.DIAMOND_BOOTS, "\u00a7b\u9774\u5b50"));
			set(49, ItemUtil.named(Items.SHIELD, "\u00a7f\u526f\u624b"));
			set(53, ItemUtil.named(Items.BARRIER, "\u00a7c\u5173\u95ed"));
			ItemStack label = ItemUtil.named(Items.STAINED_GLASS_PANE.gray(), "\u00a77\u7a7a\u69fd\u4f4d");
			fillEmpty(label);
		}

		@Override
		public void onClick(int slot, int button, ContainerInput input) {
			if (slot == 53) {
				player.closeContainer();
			}
		}
	}
}
