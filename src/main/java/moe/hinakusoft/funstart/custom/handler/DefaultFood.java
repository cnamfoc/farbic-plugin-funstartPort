package moe.hinakusoft.funstart.custom.handler;

import moe.hinakusoft.funstart.api.FoodHandler;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.item.ItemStack;

public class DefaultFood implements FoodHandler {
	@Override
	public String getId() {
		return "food";
	}

	@Override
	public int getChargeTicks() {
		return 50;
	}

	@Override
	public void onEat(ServerPlayer player, ItemStack item) {
		player.getFoodData().setFoodLevel(Math.min(20, player.getFoodData().getFoodLevel() + 6));
		player.getFoodData().setSaturation(Math.min(20.0f, player.getFoodData().getSaturationLevel() + 6.0f));
		player.level().playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.GENERIC_EAT, SoundSource.PLAYERS, 1.0f, 1.0f);
	}
}
