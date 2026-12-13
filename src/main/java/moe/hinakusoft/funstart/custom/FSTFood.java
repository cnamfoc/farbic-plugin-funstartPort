package moe.hinakusoft.funstart.custom;

import moe.hinakusoft.funstart.api.FoodHandler;
import moe.hinakusoft.funstart.util.ItemUtil;
import moe.hinakusoft.funstart.util.Text;
import net.minecraft.world.InteractionResult;
import net.minecraft.server.level.ServerPlayer;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.fabricmc.fabric.api.event.player.UseItemCallback;
import net.minecraft.world.item.ItemStack;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public class FSTFood extends CustomItem {
	public static final String KEY = "funstart:fst_food";
	public static final String TYPE_KEY = "funstart:fst_food_type";

	private final Map<String, FoodHandler> handlers = new ConcurrentHashMap<>();
	private final Map<UUID, ChargeData> charging = new ConcurrentHashMap<>();
	private FoodHandler defaultHandler;

	public static void registerEvents() {
		UseItemCallback.EVENT.register((player, level, hand) -> isFstFood(player.getItemInHand(hand))
			? InteractionResult.FAIL : InteractionResult.PASS);
		UseBlockCallback.EVENT.register((player, level, hand, hit) -> isFstFood(player.getItemInHand(hand))
			? InteractionResult.FAIL : InteractionResult.PASS);
	}

	public void registerHandler(FoodHandler handler) {
		handlers.put(handler.getId(), handler);
	}

	public void setDefaultHandler(FoodHandler handler) {
		defaultHandler = handler;
		handlers.put(handler.getId(), handler);
	}

	public static void tagItem(ItemStack item, String type) {
		ItemUtil.setCustom(item, KEY, true);
		if (type != null && !type.isEmpty()) {
			ItemUtil.setCustom(item, TYPE_KEY, type);
		}
	}

	public static boolean isFstFood(ItemStack item) {
		return ItemUtil.hasCustom(item, KEY);
	}

	@Override
	public boolean isItem(ItemStack item) {
		return ItemUtil.hasCustom(item, KEY);
	}

	@Override
	public void onTick(ServerPlayer player, ItemStack item) {
		if (!player.isShiftKeyDown()) {
			cancelCharge(player);
			return;
		}
		String type = ItemUtil.getCustomString(item, TYPE_KEY, "food");
		long now = System.currentTimeMillis();
		ChargeData data = charging.get(player.getUUID());
		if (data == null || !data.type.equals(type) || now - data.lastSeen > 250L) {
			data = new ChargeData(type, handlers.containsKey(type) ? handlers.get(type).getChargeTicks() : 50);
			charging.put(player.getUUID(), data);
		}
		data.lastSeen = now;
		data.ticks++;
		int progress = Math.min(data.ticks * 100 / Math.max(1, data.maxTicks), 100);
		player.sendOverlayMessage(Text.legacy("\u00a76\u98df\u7528" + stripColor(item.getHoverName().getString())
			+ "\u4e2d " + bar(progress) + " \u00a77" + progress + "%"));
		if (data.ticks >= data.maxTicks) {
			consume(player, item, type);
			cancelCharge(player);
		}
	}

	private void consume(ServerPlayer player, ItemStack item, String type) {
		if (item.isEmpty()) {
			return;
		}
		item.shrink(1);
		FoodHandler handler = handlers.get(type);
		if (handler == null) {
			handler = defaultHandler;
		}
		if (handler != null) {
			handler.onEat(player, item);
		}
		player.containerMenu.broadcastChanges();
	}

	private void cancelCharge(ServerPlayer player) {
		if (charging.remove(player.getUUID()) != null) {
			player.sendOverlayMessage(Text.legacy(""));
		}
	}

	private static String bar(int percent) {
		int filled = percent / 10;
		StringBuilder builder = new StringBuilder("\u00a7a");
		for (int i = 0; i < filled; i++) {
			builder.append('\u2588');
		}
		builder.append("\u00a77");
		for (int i = filled; i < 10; i++) {
			builder.append('\u2588');
		}
		return builder.toString();
	}

	private static String stripColor(String value) {
		return value.replaceAll("\u00a7[0-9a-fk-or]", "");
	}

	private static final class ChargeData {
		private final String type;
		private final int maxTicks;
		private int ticks;
		private long lastSeen = System.currentTimeMillis();

		private ChargeData(String type, int maxTicks) {
			this.type = type;
			this.maxTicks = Math.max(1, maxTicks);
		}
	}
}
