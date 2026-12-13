package moe.hinakusoft.funstart.manager;

import moe.hinakusoft.funstart.FunstartMod;
import moe.hinakusoft.funstart.custom.FSTFood;
import moe.hinakusoft.funstart.model.PlayerData;
import moe.hinakusoft.funstart.util.ItemUtil;
import moe.hinakusoft.funstart.util.JsonStore;
import net.minecraft.core.component.DataComponents;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

public class RewardBagManager {
	public record RewardBag(String id, String displayName, List<ItemStack> items, double points) {
	}

	public enum ClaimResult {
		SUCCESS,
		ALREADY_CLAIMED,
		NO_SPACE,
		NOT_FOUND
	}

	private static final class ClaimRecord {
		private String playerName = "";
		private Set<String> bagIds = new HashSet<>();
	}

	private final Path file;
	private final Map<String, RewardBag> bags = new HashMap<>();
	private final Map<UUID, ClaimRecord> claims = new HashMap<>();

	public RewardBagManager(Path dataDirectory) {
		file = dataDirectory.resolve("reward-bags.json");
		Map<String, ClaimRecord> loaded = JsonStore.read(file, new com.google.gson.reflect.TypeToken<Map<String, ClaimRecord>>() {
		}.getType());
		if (loaded != null) {
			for (Map.Entry<String, ClaimRecord> entry : loaded.entrySet()) {
				try {
					claims.put(UUID.fromString(entry.getKey()), entry.getValue());
				} catch (IllegalArgumentException ignored) {
				}
			}
		}
	}

	private void ensureBags() {
		if (!bags.isEmpty()) {
			return;
		}
		bags.put("firstReward", new RewardBag("firstReward", "\u65b0\u624b\u793c\u5305",
			List.of(
				new ItemStack(Items.COPPER_INGOT, 3),
				new ItemStack(Items.COOKED_COD, 3),
				new ItemStack(Items.STONE, 5),
				new ItemStack(Items.DARK_OAK_SAPLING, 4),
				createCandy()
			), 300.0));
	}

	private ItemStack createCandy() {
		ItemStack item = new ItemStack(Items.SPIDER_EYE);
		item.set(DataComponents.ENCHANTMENT_GLINT_OVERRIDE, true);
		ItemUtil.named(item, "\u00a7r\u00a7a\u7cd6\u00a7f", List.of("\u00a7f\u8fd9\u662f\u4e00\u9897\u666e\u901a\u7684\u7cd6"));
		FSTFood.tagItem(item, "candy");
		return item;
	}

	public RewardBag getBag(String id) {
		ensureBags();
		return bags.get(id);
	}

	public boolean isClaimed(UUID uuid, String bagId) {
		ClaimRecord record = claims.get(uuid);
		return record != null && record.bagIds.contains(bagId);
	}

	public ClaimResult claim(ServerPlayer player, String bagId) {
		ensureBags();
		RewardBag bag = bags.get(bagId);
		if (bag == null) {
			return ClaimResult.NOT_FOUND;
		}
		UUID uuid = player.getUUID();
		if (isClaimed(uuid, bagId)) {
			return ClaimResult.ALREADY_CLAIMED;
		}
		int freeSlots = 0;
		var inventory = player.getInventory();
		for (int i = 0; i < 36; i++) {
			if (inventory.getItem(i).isEmpty()) {
				freeSlots++;
			}
		}
		int neededSlots = 0;
		for (ItemStack bagItem : bag.items()) {
			int max = Math.max(1, bagItem.getOrDefault(DataComponents.MAX_STACK_SIZE, bagItem.getItem().getDefaultMaxStackSize()));
			neededSlots += (bagItem.getCount() + max - 1) / max;
		}
		if (freeSlots < neededSlots) {
			return ClaimResult.NO_SPACE;
		}
		for (ItemStack bagItem : bag.items()) {
			ItemStack give = bagItem.copy();
			if (!inventory.add(give)) {
				net.minecraft.world.entity.item.ItemEntity entity = new net.minecraft.world.entity.item.ItemEntity(
					player.level(), player.getX(), player.getY(), player.getZ(), give);
				player.level().addFreshEntity(entity);
			}
		}
		if (bag.points() > 0) {
			PlayerData data = FunstartMod.getInstance().getPlayerDataManager().get(player);
			data.addPoints(bag.points());
			FunstartMod.getInstance().getPlayerDataManager().save(player);
		}
		claims.computeIfAbsent(uuid, ignored -> new ClaimRecord()).bagIds.add(bagId);
		claims.get(uuid).playerName = player.getGameProfile().name();
		save();
		return ClaimResult.SUCCESS;
	}

	public void save() {
		Map<String, ClaimRecord> out = new HashMap<>();
		for (Map.Entry<UUID, ClaimRecord> entry : claims.entrySet()) {
			out.put(entry.getKey().toString(), entry.getValue());
		}
		JsonStore.write(file, out);
	}
}
