package moe.hinakusoft.funstart.custom.handler;

import moe.hinakusoft.funstart.api.FoodHandler;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.item.ItemStack;

public class CandyFood implements FoodHandler {
	@Override
	public String getId() {
		return "candy";
	}

	@Override
	public int getChargeTicks() {
		return 34;
	}

	@Override
	public void onEat(ServerPlayer player, ItemStack item) {
		player.addEffect(new MobEffectInstance(MobEffects.POISON, 600, 1, true, false));
		player.addEffect(new MobEffectInstance(MobEffects.INSTANT_DAMAGE, 1, 0, true, false));
		player.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 300, 0, true, false));
		player.addEffect(new MobEffectInstance(MobEffects.NAUSEA, 300, 1, true, false));
		player.level().playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.GENERIC_EAT, SoundSource.PLAYERS, 1.0f, 1.0f);
	}
}
