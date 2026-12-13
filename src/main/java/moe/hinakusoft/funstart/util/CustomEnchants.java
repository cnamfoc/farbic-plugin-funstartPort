package moe.hinakusoft.funstart.util;

import moe.hinakusoft.funstart.model.CustomEnchantment;
import net.minecraft.world.item.ItemStack;

public final class CustomEnchants {
	private CustomEnchants() {
	}

	public static String key(CustomEnchantment enchantment) {
		return "funstart:ce_" + enchantment.getKey();
	}

	public static int getLevel(ItemStack stack, CustomEnchantment enchantment) {
		return ItemUtil.getCustomInt(stack, key(enchantment), 0);
	}

	public static void setLevel(ItemStack stack, CustomEnchantment enchantment, int level) {
		if (level <= 0) {
			ItemUtil.removeCustom(stack, key(enchantment));
		} else {
			ItemUtil.setCustom(stack, key(enchantment), level);
		}
	}

	public static int getHighestLevel(net.minecraft.world.entity.LivingEntity entity, CustomEnchantment enchantment) {
		int level = 0;
		level = Math.max(level, getLevel(entity.getMainHandItem(), enchantment));
		level = Math.max(level, getLevel(entity.getItemBySlot(net.minecraft.world.entity.EquipmentSlot.OFFHAND), enchantment));
		level = Math.max(level, getLevel(entity.getItemBySlot(net.minecraft.world.entity.EquipmentSlot.HEAD), enchantment));
		level = Math.max(level, getLevel(entity.getItemBySlot(net.minecraft.world.entity.EquipmentSlot.CHEST), enchantment));
		level = Math.max(level, getLevel(entity.getItemBySlot(net.minecraft.world.entity.EquipmentSlot.LEGS), enchantment));
		level = Math.max(level, getLevel(entity.getItemBySlot(net.minecraft.world.entity.EquipmentSlot.FEET), enchantment));
		return level;
	}
}
