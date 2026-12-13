package moe.hinakusoft.funstart.custom;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;

public abstract class CustomItem {
	public abstract boolean isItem(ItemStack item);

	public abstract void onTick(ServerPlayer player, ItemStack item);
}
