package moe.hinakusoft.funstart.util;

import com.mojang.serialization.DynamicOps;
import moe.hinakusoft.funstart.FunstartMod;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.nbt.Tag;
import net.minecraft.nbt.TagParser;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.RegistryOps;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.item.component.ItemLore;
import net.minecraft.world.item.component.ResolvableProfile;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

public final class ItemUtil {
	private ItemUtil() {
	}

	public static ItemStack make(Item item) {
		return new ItemStack(item);
	}

	public static ItemStack make(Item item, int count) {
		return new ItemStack(item, count);
	}

	public static ItemStack named(Item item, String name, String... lore) {
		return named(new ItemStack(item), name, lore);
	}

	public static ItemStack named(Item item, String name, List<String> lore) {
		return named(new ItemStack(item), name, lore);
	}

	public static ItemStack named(ItemStack stack, String name, String... lore) {
		return named(stack, name, List.of(lore));
	}

	public static ItemStack named(ItemStack stack, String name, List<String> lore) {
		if (name != null) {
			stack.set(DataComponents.CUSTOM_NAME, Text.legacy(name));
		}
		if (lore != null && !lore.isEmpty()) {
			List<Component> lines = new ArrayList<>(lore.size());
			for (String line : lore) {
				lines.add(Text.legacy(line));
			}
			stack.set(DataComponents.LORE, new ItemLore(lines));
		}
		return stack;
	}

	public static ItemStack glint(ItemStack stack) {
		stack.set(DataComponents.ENCHANTMENT_GLINT_OVERRIDE, true);
		return stack;
	}

	public static boolean isEmpty(ItemStack stack) {
		return stack == null || stack.isEmpty();
	}

	public static ItemStack one(ItemStack stack) {
		ItemStack copy = stack.copy();
		copy.setCount(1);
		return copy;
	}

	public static List<Component> lore(ItemStack stack) {
		ItemLore lore = stack.get(DataComponents.LORE);
		return lore == null ? new ArrayList<>() : new ArrayList<>(lore.lines());
	}

	public static ItemStack playerHead(net.minecraft.server.level.ServerPlayer player, String name, List<String> lore) {
		ItemStack head = new ItemStack(Items.PLAYER_HEAD);
		head.set(DataComponents.PROFILE, ResolvableProfile.createResolved(player.getGameProfile()));
		return named(head, name, lore);
	}

	public static ItemStack playerHead(java.util.UUID uuid, String name, List<String> lore) {
		ItemStack head = new ItemStack(Items.PLAYER_HEAD);
		head.set(DataComponents.PROFILE, ResolvableProfile.createUnresolved(uuid));
		return named(head, name, lore);
	}

	public static ItemStack appendLore(ItemStack stack, List<String> lines) {
		List<Component> existing = lore(stack);
		for (String line : lines) {
			existing.add(Text.legacy(line));
		}
		stack.set(DataComponents.LORE, new ItemLore(existing));
		return stack;
	}

	public static CompoundTag customTag(ItemStack stack) {
		CustomData data = stack.get(DataComponents.CUSTOM_DATA);
		return data == null ? new CompoundTag() : data.copyTag();
	}

	public static void updateCustom(ItemStack stack, Consumer<CompoundTag> editor) {
		CustomData.update(DataComponents.CUSTOM_DATA, stack, editor);
	}

	public static boolean hasCustom(ItemStack stack, String key) {
		if (isEmpty(stack)) {
			return false;
		}
		CustomData data = stack.get(DataComponents.CUSTOM_DATA);
		return data != null && data.copyTag().getBooleanOr(key, false);
	}

	public static String getCustomString(ItemStack stack, String key, String fallback) {
		if (isEmpty(stack)) {
			return fallback;
		}
		CustomData data = stack.get(DataComponents.CUSTOM_DATA);
		return data == null ? fallback : data.copyTag().getStringOr(key, fallback);
	}

	public static int getCustomInt(ItemStack stack, String key, int fallback) {
		if (isEmpty(stack)) {
			return fallback;
		}
		CustomData data = stack.get(DataComponents.CUSTOM_DATA);
		return data == null ? fallback : data.copyTag().getIntOr(key, fallback);
	}

	public static void setCustom(ItemStack stack, String key, boolean value) {
		updateCustom(stack, tag -> tag.putBoolean(key, value));
	}

	public static void setCustom(ItemStack stack, String key, String value) {
		updateCustom(stack, tag -> tag.putString(key, value));
	}

	public static void setCustom(ItemStack stack, String key, int value) {
		updateCustom(stack, tag -> tag.putInt(key, value));
	}

	public static void removeCustom(ItemStack stack, String key) {
		updateCustom(stack, tag -> tag.remove(key));
	}

	public static String itemName(ItemStack stack) {
		if (isEmpty(stack)) {
			return "\u7a7a";
		}
		return stack.getHoverName().getString();
	}

	public static String key(ItemStack stack) {
		if (isEmpty(stack)) {
			return "";
		}
		return encode(stack.copyWithCount(1));
	}

	public static String encode(ItemStack stack) {
		if (isEmpty(stack)) {
			return "";
		}
		try {
			DynamicOps<Tag> ops = ops();
			return ItemStack.CODEC.encodeStart(ops, stack).getOrThrow().toString();
		} catch (Exception e) {
			FunstartMod.LOGGER.warn("Failed to encode item stack", e);
			return "";
		}
	}

	public static ItemStack decode(String snbt) {
		if (snbt == null || snbt.isEmpty()) {
			return ItemStack.EMPTY;
		}
		try {
			CompoundTag tag = TagParser.parseCompoundFully(snbt);
			DynamicOps<Tag> ops = ops();
			return ItemStack.CODEC.parse(ops, tag).result().orElseGet(() -> new ItemStack(Items.STONE));
		} catch (Exception e) {
			FunstartMod.LOGGER.warn("Failed to decode item stack", e);
			return new ItemStack(Items.STONE);
		}
	}

	private static DynamicOps<Tag> ops() {
		MinecraftServer server = FunstartMod.getInstance() == null ? null : FunstartMod.getInstance().server();
		if (server == null) {
			return NbtOps.INSTANCE;
		}
		return RegistryOps.create(NbtOps.INSTANCE, server.registryAccess());
	}
}
