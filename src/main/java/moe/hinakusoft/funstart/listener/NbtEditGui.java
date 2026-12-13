package moe.hinakusoft.funstart.listener;

import moe.hinakusoft.funstart.FunstartMod;
import moe.hinakusoft.funstart.FunstartMod.PendingChatType;
import moe.hinakusoft.funstart.gui.GuiView;
import moe.hinakusoft.funstart.util.ItemUtil;
import moe.hinakusoft.funstart.util.Text;
import net.minecraft.nbt.CompoundTag;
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

public final class NbtEditGui {
	private static final String ROOT = "funstart:tags";
	private static final int PER_PAGE = 36;
	private static final Map<UUID, String> PENDING_KEYS = new ConcurrentHashMap<>();

	private NbtEditGui() {
	}

	public static Map<UUID, String> pendingKeys() {
		return PENDING_KEYS;
	}

	public static void open(ServerPlayer player) {
		open(player, 0);
	}

	public static void open(ServerPlayer player, int page) {
		new NbtView(player, page).open();
	}

	public static List<String> tags(ItemStack stack) {
		CompoundTag root = ItemUtil.customTag(stack).getCompoundOrEmpty(ROOT);
		return new ArrayList<>(root.keySet());
	}

	public static String value(ItemStack stack, String key) {
		return ItemUtil.customTag(stack).getCompoundOrEmpty(ROOT).getStringOr(key, "");
	}

	public static void removeTag(ItemStack stack, String key) {
		ItemUtil.updateCustom(stack, tag -> {
			CompoundTag root = tag.getCompoundOrEmpty(ROOT);
			root.remove(key);
			if (root.isEmpty()) {
				tag.remove(ROOT);
			} else {
				tag.put(ROOT, root);
			}
		});
	}

	public static void addTag(ItemStack stack, String key, String value) {
		ItemUtil.updateCustom(stack, tag -> {
			CompoundTag root = tag.getCompoundOrEmpty(ROOT);
			root.putString(key, value);
			tag.put(ROOT, root);
		});
	}

	private static final class NbtView extends GuiView {
		private final int page;

		private NbtView(ServerPlayer player, int page) {
			super(player, 6);
			this.page = Math.max(0, page);
		}

		@Override
		protected Component title() {
			return Text.legacy("\u00a7b\u00a7lNBT \u4fee\u6539");
		}

		@Override
		protected void build() {
			ItemStack held = player.getMainHandItem();
			if (held.isEmpty()) {
				set(4, ItemUtil.named(Items.BARRIER, "\u00a7c\u8bf7\u624b\u6301\u7269\u54c1\u540e\u91cd\u8bd5"));
			} else {
				set(4, held.copy());
			}
			List<String> keys = held.isEmpty() ? List.of() : tags(held);
			int totalPages = Math.max(1, (keys.size() + PER_PAGE - 1) / PER_PAGE);
			int current = Math.min(page, totalPages - 1);
			int start = current * PER_PAGE;
			for (int i = 0; i < PER_PAGE && start + i < keys.size(); i++) {
				String key = keys.get(start + i);
				set(9 + i, ItemUtil.named(Items.NAME_TAG, "\u00a7b" + key,
					List.of("\u00a77\u503c: \u00a7f" + value(held, key), "", "\u00a7c\u70b9\u51fb\u79fb\u9664\u6b64\u6807\u7b7e")));
			}
			set(48, current > 0 ? ItemUtil.named(Items.ARROW, "\u00a7e\u4e0a\u4e00\u9875") : ItemUtil.named(Items.STAINED_GLASS_PANE.gray(), " "));
			set(49, ItemUtil.named(Items.BOOK, "\u00a77\u7b2c \u00a7e" + (current + 1) + " \u00a77\u9875 / \u00a7e" + totalPages + " \u00a77\u9875",
				"\u00a77\u6807\u7b7e\u6570: \u00a7e" + keys.size()));
			set(50, current + 1 < totalPages ? ItemUtil.named(Items.ARROW, "\u00a7e\u4e0b\u4e00\u9875") : ItemUtil.named(Items.STAINED_GLASS_PANE.gray(), " "));
			set(51, ItemUtil.named(Items.DYE.lime(), "\u00a7a\u00a7l\u6dfb\u52a0\u6807\u7b7e",
				"\u00a77\u70b9\u51fb\u540e\u5728\u804a\u5929\u6846\u8f93\u5165\u6807\u7b7e\u540d", "\u00a77\u7136\u540e\u8f93\u5165\u6807\u7b7e\u503c"));
			set(53, ItemUtil.named(Items.BARRIER, "\u00a7c\u5173\u95ed"));
			fillEmpty(button(" "));
		}

		@Override
		public void onClick(int slot, int button, ContainerInput input) {
			int totalPages = Math.max(1, (tags(player.getMainHandItem()).size() + PER_PAGE - 1) / PER_PAGE);
			int current = Math.min(page, totalPages - 1);
			if (slot == 48 && current > 0) {
				NbtEditGui.open(player, current - 1);
				return;
			}
			if (slot == 50) {
				NbtEditGui.open(player, current + 1);
				return;
			}
			if (slot == 53) {
				player.closeContainer();
				return;
			}
			if (slot == 51) {
				player.closeContainer();
				PENDING_KEYS.remove(player.getUUID());
				FunstartMod.getInstance().addPendingChatAction(player.getUUID(), PendingChatType.NBT_ADD_KEY, null);
				player.sendSystemMessage(Text.legacy("\u00a7b[NBT] \u00a7a\u8bf7\u8f93\u5165\u6807\u7b7e\u540d (\u5b57\u6bcd\u6570\u5b57\u4e0b\u5212\u7ebf, 1-32\u5b57\u7b26):"));
				return;
			}
			ItemStack held = player.getMainHandItem();
			if (held.isEmpty()) {
				player.sendSystemMessage(Text.legacy("\u00a7c\u624b\u6301\u7269\u54c1\u4e0d\u80fd\u4e3a\u7a7a"));
				player.closeContainer();
				return;
			}
			if (slot < 9 || slot >= 9 + PER_PAGE) {
				return;
			}
			List<String> keys = tags(held);
			int index = current * PER_PAGE + (slot - 9);
			if (index < 0 || index >= keys.size()) {
				return;
			}
			String key = keys.get(index);
			removeTag(held, key);
			player.containerMenu.broadcastChanges();
			player.sendSystemMessage(Text.legacy("\u00a7b[NBT] \u00a7a\u5df2\u79fb\u9664\u6807\u7b7e: \u00a7e" + key));
			NbtEditGui.open(player, current);
		}
	}
}
