package moe.hinakusoft.funstart.util;

import moe.hinakusoft.funstart.model.CustomEnchantment;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.ItemLore;

import java.util.ArrayList;
import java.util.List;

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
		updateLore(stack);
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

	public static void updateLore(ItemStack stack) {
		List<Component> existing = ItemUtil.lore(stack);
		existing.removeIf(component -> {
			String line = component.getString();
			if (line.matches("-+")) {
				return true;
			}
			for (CustomEnchantment enchantment : CustomEnchantment.VALUES) {
				if (line.contains(enchantment.getDisplayName())) {
					return true;
				}
			}
			return false;
		});
		List<Component> lines = new ArrayList<>();
		for (CustomEnchantment enchantment : CustomEnchantment.VALUES) {
			int level = getLevel(stack, enchantment);
			if (level > 0) {
				lines.add(Text.legacy("\u00a77\u00a7d" + enchantment.getDisplayName() + " " + roman(level)));
			}
		}
		if (!lines.isEmpty()) {
			existing.add(Text.legacy("\u00a77\u00a7m--------------------------"));
			existing.addAll(lines);
		}
		if (existing.isEmpty()) {
			stack.remove(DataComponents.LORE);
		} else {
			stack.set(DataComponents.LORE, new ItemLore(existing));
		}
	}

	public static String roman(int value) {
		return switch (value) {
			case 1 -> "I";
			case 2 -> "II";
			case 3 -> "III";
			case 4 -> "IV";
			case 5 -> "V";
			case 6 -> "VI";
			case 7 -> "VII";
			case 8 -> "VIII";
			case 9 -> "IX";
			case 10 -> "X";
			default -> String.valueOf(value);
		};
	}
}
