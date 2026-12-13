package moe.hinakusoft.funstart.model;

import java.util.UUID;

public class MarketItem {
	public enum Type {
		OP_SHOP,
		PLAYER_LISTING
	}

	private Type type = Type.OP_SHOP;
	private UUID sellerId = new UUID(0, 0);
	private String sellerName = "";
	private ItemStackData itemData = new ItemStackData();
	private double basePrice;
	private double currentPrice;
	private int stock;
	private int maxStock;
	private int priceUpCount;
	private int priceDownCount;
	private double ifBuyAllRestoreUp;
	private double ifNotBuyAllRestoreDown;
	private long restoreInterval;
	private long lastRestoreTime;
	private long expireTime;
	private long listedTime;
	private int originalQuantity;
	private int soldQuantity;
	private double feePercent = 5.0;

	public MarketItem() {
	}

	public static MarketItem createOpShop(ItemStackData itemData, double baseValue, int dailyCount,
										  double buyAllUp, double notBuyAllDown, long restoreIntervalHours) {
		MarketItem item = new MarketItem();
		item.type = Type.OP_SHOP;
		item.sellerId = new UUID(0, 0);
		item.sellerName = "\u670d\u52a1\u5668\u5546\u5e97";
		item.itemData = itemData;
		item.basePrice = baseValue;
		item.currentPrice = baseValue;
		item.stock = dailyCount;
		item.maxStock = dailyCount;
		item.ifBuyAllRestoreUp = buyAllUp;
		item.ifNotBuyAllRestoreDown = notBuyAllDown;
		item.restoreInterval = restoreIntervalHours * 3_600_000L;
		item.lastRestoreTime = System.currentTimeMillis();
		item.listedTime = item.lastRestoreTime;
		return item;
	}

	public static MarketItem createPlayerListing(UUID sellerId, String sellerName, ItemStackData itemData,
												 double pricePerUnit, int quantity, long durationHours, double feePercent) {
		MarketItem item = new MarketItem();
		item.type = Type.PLAYER_LISTING;
		item.sellerId = sellerId;
		item.sellerName = sellerName;
		item.itemData = itemData;
		item.basePrice = pricePerUnit;
		item.currentPrice = pricePerUnit;
		item.stock = quantity;
		item.maxStock = quantity;
		item.originalQuantity = quantity;
		item.soldQuantity = 0;
		item.feePercent = feePercent;
		item.listedTime = System.currentTimeMillis();
		if (durationHours > 0) {
			item.expireTime = item.listedTime + durationHours * 3_600_000L;
		}
		return item;
	}

	public void applyRestock() {
		if (type != Type.OP_SHOP) {
			return;
		}
		if (stock <= 0 && priceDownCount < 3) {
			currentPrice = currentPrice * (1 + ifBuyAllRestoreUp / 100.0);
			priceUpCount++;
		} else if (stock > 0 && priceUpCount < 3) {
			currentPrice = currentPrice * (1 - ifNotBuyAllRestoreDown / 100.0);
			if (currentPrice < basePrice * 0.1) {
				currentPrice = basePrice * 0.1;
			}
			priceDownCount++;
		}
		stock = maxStock;
		lastRestoreTime = System.currentTimeMillis();
	}

	public boolean needsRestock() {
		return type == Type.OP_SHOP && restoreInterval > 0
			&& System.currentTimeMillis() - lastRestoreTime >= restoreInterval;
	}

	public boolean isExpired() {
		return type == Type.PLAYER_LISTING && expireTime > 0 && System.currentTimeMillis() >= expireTime;
	}

	public void normalize() {
		if (type == null) {
			type = Type.OP_SHOP;
		}
		if (sellerId == null) {
			sellerId = new UUID(0, 0);
		}
		if (sellerName == null) {
			sellerName = "";
		}
		if (itemData == null) {
			itemData = new ItemStackData();
		}
	}

	public Type getType() {
		return type;
	}

	public UUID getSellerId() {
		return sellerId;
	}

	public String getSellerName() {
		return sellerName;
	}

	public ItemStackData getItemData() {
		return itemData;
	}

	public double getBasePrice() {
		return basePrice;
	}

	public double getCurrentPrice() {
		return currentPrice;
	}

	public int getStock() {
		return stock;
	}

	public void setStock(int stock) {
		this.stock = stock;
	}

	public int getMaxStock() {
		return maxStock;
	}

	public int getPriceUpCount() {
		return priceUpCount;
	}

	public int getPriceDownCount() {
		return priceDownCount;
	}

	public double getIfBuyAllRestoreUp() {
		return ifBuyAllRestoreUp;
	}

	public double getIfNotBuyAllRestoreDown() {
		return ifNotBuyAllRestoreDown;
	}

	public long getRestoreInterval() {
		return restoreInterval;
	}

	public long getLastRestoreTime() {
		return lastRestoreTime;
	}

	public long getExpireTime() {
		return expireTime;
	}

	public long getListedTime() {
		return listedTime;
	}

	public double getFeePercent() {
		return feePercent;
	}

	public int getOriginalQuantity() {
		return originalQuantity;
	}

	public int getSoldQuantity() {
		return soldQuantity;
	}

	public void setSoldQuantity(int soldQuantity) {
		this.soldQuantity = soldQuantity;
	}
}
