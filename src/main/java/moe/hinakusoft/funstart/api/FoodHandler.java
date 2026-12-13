package moe.hinakusoft.funstart.api;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;

public interface FoodHandler {
	String getId();

	int getChargeTicks();

	void onEat(ServerPlayer player, ItemStack item);
}
