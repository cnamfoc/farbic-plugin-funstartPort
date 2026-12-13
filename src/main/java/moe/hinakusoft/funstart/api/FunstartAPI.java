package moe.hinakusoft.funstart.api;

import moe.hinakusoft.funstart.FunstartMod;
import moe.hinakusoft.funstart.custom.CustomItem;
import moe.hinakusoft.funstart.custom.CustomItemManager;
import moe.hinakusoft.funstart.custom.FSTFood;
import moe.hinakusoft.funstart.manager.ClaimManager;
import moe.hinakusoft.funstart.manager.FSTActionBar;
import moe.hinakusoft.funstart.manager.MarketManager;
import moe.hinakusoft.funstart.manager.PlayerDataManager;
import moe.hinakusoft.funstart.manager.RankManager;
import moe.hinakusoft.funstart.manager.TpaManager;
import moe.hinakusoft.funstart.manager.WarpManager;
import moe.hinakusoft.funstart.model.PlayerData;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;

public final class FunstartAPI {
	private static FunstartMod mod;

	private FunstartAPI() {
	}

	public static void init(FunstartMod instance) {
		mod = instance;
	}

	public static FunstartMod getMod() {
		return mod;
	}

	public static PlayerDataManager getPlayerDataManager() {
		return mod.getPlayerDataManager();
	}

	public static TpaManager getTpaManager() {
		return mod.getTpaManager();
	}

	public static WarpManager getWarpManager() {
		return mod.getWarpManager();
	}

	public static ClaimManager getClaimManager() {
		return mod.getClaimManager();
	}

	public static CustomItemManager getCustomItemManager() {
		return mod.getCustomItemManager();
	}

	public static FSTActionBar getActionBar() {
		return mod.getActionBar();
	}

	public static MarketManager getMarketManager() {
		return mod.getMarketManager();
	}

	public static RankManager getRankManager() {
		return mod.getRankManager();
	}

	public static double getPoints(ServerPlayer player) {
		return mod.getPlayerDataManager().get(player).getPoints();
	}

	public static void addPoints(ServerPlayer player, double amount) {
		mod.getPlayerDataManager().get(player).addPoints(amount);
	}

	public static boolean deductPoints(ServerPlayer player, double amount) {
		PlayerData data = mod.getPlayerDataManager().get(player);
		return data.getPoints() >= amount && data.deductPoints(amount);
	}

	public static void registerFoodHandler(FoodHandler handler) {
		mod.getFstFood().registerHandler(handler);
	}

	public static boolean tagAsFSTFood(ItemStack item, String type) {
		FSTFood.tagItem(item, type);
		return true;
	}

	public static boolean isFSTFood(ItemStack item) {
		return mod.getFstFood().isItem(item);
	}

	public static void registerCustomItem(CustomItem item) {
		mod.getCustomItemManager().register(item);
	}
}
