package moe.hinakusoft.funstart.model;

import moe.hinakusoft.funstart.util.ItemUtil;
import net.minecraft.world.item.ItemStack;

public class ItemStackData {
	private String snbt = "";

	public ItemStackData() {
	}

	public ItemStackData(ItemStack stack) {
		snbt = ItemUtil.encode(stack);
	}

	public ItemStack toItemStack() {
		return ItemUtil.decode(snbt);
	}

	public String getSnbt() {
		return snbt;
	}
}
