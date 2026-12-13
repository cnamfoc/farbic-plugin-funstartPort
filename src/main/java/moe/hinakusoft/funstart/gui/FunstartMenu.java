package moe.hinakusoft.funstart.gui;

import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.SimpleContainer;

public class FunstartMenu extends ChestMenu {
	private final ServerPlayer owner;
	private final GuiView view;

	public FunstartMenu(MenuType<?> type, int syncId, Inventory playerInventory, SimpleContainer container,
						int rows, ServerPlayer owner, GuiView view) {
		super(type, syncId, playerInventory, container, rows);
		this.owner = owner;
		this.view = view;
	}

	@Override
	public void clicked(int slotId, int button, ContainerInput input, Player player) {
		if (player == owner && player instanceof ServerPlayer serverPlayer) {
			try {
				view.onClick(slotId, button, input);
			} finally {
				if (player.containerMenu == this) {
					broadcastFullState();
				}
			}
			return;
		}
		super.clicked(slotId, button, input, player);
	}

	@Override
	public ItemStack quickMoveStack(Player player, int index) {
		return ItemStack.EMPTY;
	}

	@Override
	public boolean stillValid(Player player) {
		return player == owner && !owner.isRemoved();
	}

	public GuiView view() {
		return view;
	}
}
