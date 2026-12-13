package moe.hinakusoft.funstart.gui;

import moe.hinakusoft.funstart.util.ItemUtil;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import java.util.List;

public abstract class GuiView {
	protected final ServerPlayer player;
	protected final SimpleContainer container;
	protected final int rows;
	private FunstartMenu menu;

	protected GuiView(ServerPlayer player, int rows) {
		this.player = player;
		this.rows = Math.max(1, Math.min(6, rows));
		this.container = new SimpleContainer(this.rows * 9);
		build();
	}

	protected abstract Component title();

	protected abstract void build();

	public void onClick(int slot, int button, ContainerInput input) {
	}

	public void open() {
		if (player.containerMenu != player.inventoryMenu) {
			player.closeContainer();
		}
		player.openMenu(new SimpleMenuProvider((syncId, inventory, p) -> {
			menu = new FunstartMenu(menuType(rows), syncId, inventory, container, rows, player, this);
			return menu;
		}, title()));
	}

	public void close() {
		player.closeContainer();
	}

	protected void set(int slot, ItemStack stack) {
		if (slot >= 0 && slot < container.getContainerSize()) {
			container.setItem(slot, stack);
		}
	}

	protected ItemStack get(int slot) {
		return slot >= 0 && slot < container.getContainerSize() ? container.getItem(slot) : ItemStack.EMPTY;
	}

	protected void fillEmpty(ItemStack filler) {
		for (int i = 0; i < container.getContainerSize(); i++) {
			if (container.getItem(i).isEmpty()) {
				container.setItem(i, filler.copy());
			}
		}
	}

	protected void border(ItemStack filler) {
		ItemStack item = filler.copy();
		int size = rows * 9;
		for (int i = 0; i < size; i++) {
			int row = i / 9;
			int col = i % 9;
			if (row == 0 || row == rows - 1 || col == 0 || col == 8) {
				if (container.getItem(i).isEmpty()) {
					container.setItem(i, item.copy());
				}
			}
		}
	}

	protected ItemStack button(String name, String... lore) {
		return ItemUtil.named(Items.STAINED_GLASS_PANE.gray(), name, List.of(lore));
	}

	protected ItemStack barrier(String name, String... lore) {
		return ItemUtil.named(Items.BARRIER, name, List.of(lore));
	}

	protected void refresh() {
		container.setChanged();
		if (menu != null && player.containerMenu == menu) {
			menu.broadcastFullState();
		}
	}

	private static MenuType<ChestMenu> menuType(int rows) {
		return switch (rows) {
			case 1 -> MenuType.GENERIC_9x1;
			case 2 -> MenuType.GENERIC_9x2;
			case 3 -> MenuType.GENERIC_9x3;
			case 4 -> MenuType.GENERIC_9x4;
			case 5 -> MenuType.GENERIC_9x5;
			default -> MenuType.GENERIC_9x6;
		};
	}
}

