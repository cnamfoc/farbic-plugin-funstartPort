package moe.hinakusoft.funstart.manager;

import moe.hinakusoft.funstart.FunstartMod;
import moe.hinakusoft.funstart.model.ItemStackData;
import moe.hinakusoft.funstart.model.MarketItem;
import moe.hinakusoft.funstart.util.ItemUtil;
import moe.hinakusoft.funstart.util.JsonStore;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.UUID;

public class MarketManager {
	private static final class MarketData {
		private List<MarketItem> items = new ArrayList<>();
		private Map<String, Double> pendingPoints = new HashMap<>();
		private Map<String, List<ItemStackData>> pendingItems = new HashMap<>();
		private Map<String, Double> lastTradePrice = new HashMap<>();
	}

	private final Path file;
	private final List<MarketItem> items = new ArrayList<>();
	private final Map<UUID, Double> pendingPoints = new HashMap<>();
	private final Map<UUID, List<ItemStackData>> pendingItems = new HashMap<>();
	private final Map<String, Double> lastTradePrice = new HashMap<>();

	public MarketManager(Path dataDirectory) {
		file = dataDirectory.resolve("market.json");
		MarketData data = JsonStore.read(file, MarketData.class);
		if (data != null) {
			if (data.items != null) {
				for (MarketItem item : data.items) {
					item.normalize();
					items.add(item);
				}
			}
			if (data.pendingPoints != null) {
				for (Map.Entry<String, Double> entry : data.pendingPoints.entrySet()) {
					pendingPoints.put(UUID.fromString(entry.getKey()), entry.getValue());
				}
			}
			if (data.pendingItems != null) {
				for (Map.Entry<String, List<ItemStackData>> entry : data.pendingItems.entrySet()) {
					pendingItems.put(UUID.fromString(entry.getKey()), entry.getValue());
				}
			}
			if (data.lastTradePrice != null) {
				lastTradePrice.putAll(data.lastTradePrice);
			}
		}
	}

	public void save() {
		MarketData data = new MarketData();
		data.items = items;
		for (Map.Entry<UUID, Double> entry : pendingPoints.entrySet()) {
			data.pendingPoints.put(entry.getKey().toString(), entry.getValue());
		}
		for (Map.Entry<UUID, List<ItemStackData>> entry : pendingItems.entrySet()) {
			data.pendingItems.put(entry.getKey().toString(), entry.getValue());
		}
		data.lastTradePrice = lastTradePrice;
		JsonStore.write(file, data);
	}

	public void addItem(MarketItem item) {
		items.add(item);
		save();
	}

	public void removeItem(MarketItem item) {
		items.remove(item);
		save();
	}

	public List<MarketItem> getItems() {
		return items;
	}

	public List<MarketItem> getOpShopItems() {
		List<MarketItem> result = new ArrayList<>();
		for (MarketItem item : items) {
			if (item.getType() == MarketItem.Type.OP_SHOP) {
				result.add(item);
			}
		}
		return result;
	}

	public List<MarketItem> getPlayerListings() {
		List<MarketItem> result = new ArrayList<>();
		for (MarketItem item : items) {
			if (item.getType() == MarketItem.Type.PLAYER_LISTING) {
				result.add(item);
			}
		}
		return result;
	}

	public MarketItem getItemBySlot(int slot) {
		return slot >= 0 && slot < items.size() ? items.get(slot) : null;
	}

	public void tickRestocks() {
		boolean changed = false;
		for (MarketItem item : items) {
			if (item.needsRestock()) {
				item.applyRestock();
				changed = true;
			}
		}
		Iterator<MarketItem> iterator = items.iterator();
		while (iterator.hasNext()) {
			MarketItem item = iterator.next();
			if (item.getType() == MarketItem.Type.PLAYER_LISTING && item.isExpired()) {
				if (item.getStock() > 0) {
					addPendingItem(item.getSellerId(), new ItemStackData(
						item.getItemData().toItemStack().copyWithCount(item.getStock())));
				}
				iterator.remove();
				changed = true;
			}
		}
		if (changed) {
			save();
		}
	}

	public boolean hasPendingRewards(UUID playerId) {
		return pendingPoints.getOrDefault(playerId, 0.0) > 0
			|| !pendingItems.getOrDefault(playerId, List.of()).isEmpty();
	}

	public double getPendingPointsTotal(UUID playerId) {
		return pendingPoints.getOrDefault(playerId, 0.0);
	}

	public void addPendingPoints(UUID playerId, double amount) {
		pendingPoints.merge(playerId, amount, Double::sum);
		save();
	}

	public double claimPendingPoints(UUID playerId) {
		double amount = pendingPoints.remove(playerId);
		if (amount > 0) {
			save();
		}
		return amount;
	}

	public List<ItemStackData> getPendingItems(UUID playerId) {
		return pendingItems.getOrDefault(playerId, new ArrayList<>());
	}

	public void addPendingItem(UUID sellerId, ItemStackData itemData) {
		pendingItems.computeIfAbsent(sellerId, ignored -> new ArrayList<>()).add(itemData);
		save();
	}

	public ItemStackData claimOnePendingItem(UUID playerId) {
		List<ItemStackData> list = pendingItems.get(playerId);
		if (list == null || list.isEmpty()) {
			return null;
		}
		ItemStackData data = list.remove(0);
		if (list.isEmpty()) {
			pendingItems.remove(playerId);
		}
		save();
		return data;
	}

	public int getPendingItemCount(UUID playerId) {
		return pendingItems.getOrDefault(playerId, List.of()).size();
	}

	public static String itemKey(ItemStackData data) {
		return ItemUtil.key(data.toItemStack());
	}

	public String getMarketPriceInfo(String key) {
		double total = 0;
		int count = 0;
		for (MarketItem item : items) {
			if (itemKey(item.getItemData()).equals(key) && item.getStock() > 0) {
				total += item.getCurrentPrice();
				count++;
			}
		}
		if (count == 0) {
			return "\u00a77\u6682\u65e0\u5e02\u573a\u4ef7";
		}
		return String.format("\u00a77\u5e02\u573a\u5747\u4ef7: \u00a7e%.1f \u00a77\u70b9\u6570", total / count);
	}

	public double getLastTradePrice(String key) {
		return lastTradePrice.getOrDefault(key, -1.0);
	}

	public void recordTrade(String key, double price) {
		lastTradePrice.put(key, price);
	}

	public void delistPlayerListing(MarketItem item) {
		if (item.getStock() > 0) {
			addPendingItem(item.getSellerId(), new ItemStackData(
				item.getItemData().toItemStack().copyWithCount(item.getStock())));
		}
		removeItem(item);
	}

	@SuppressWarnings("unused")
	private String debugItem(ItemStackData data) {
		return ItemUtil.itemName(data.toItemStack());
	}
}
