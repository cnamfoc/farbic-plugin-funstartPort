package moe.hinakusoft.funstart.custom.handler;

import moe.hinakusoft.funstart.api.FoodHandler;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.item.ItemStack;

public class MeatStewFood implements FoodHandler {
	@Override
	public String getId() {
		return "stew";
	}

	@Override
	public int getChargeTicks() {
		return 40;
	}

	@Override
	public void onEat(ServerPlayer player, ItemStack item) {
		player.addEffect(new MobEffectInstance(MobEffects.RESISTANCE, 400, 1, true, false));
		player.addEffect(new MobEffectInstance(MobEffects.SPEED, 100, 0, true, false));
		player.getFoodData().setFoodLevel(Math.min(20, player.getFoodData().getFoodLevel() + 16));
		player.getFoodData().setSaturation(Math.min(20.0f, player.getFoodData().getSaturationLevel() + 16.0f));
		player.level().playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.GENERIC_EAT, SoundSource.PLAYERS, 1.0f, 1.0f);
	}
}
