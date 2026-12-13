package moe.hinakusoft.funstart.custom;

import moe.hinakusoft.funstart.FunstartMod;
import moe.hinakusoft.funstart.util.TickScheduler;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.List;

public class CustomItemManager {
	private final List<CustomItem> items = new ArrayList<>();
	private boolean started;

	public void register(CustomItem item) {
		items.add(item);
	}

	public void start() {
		if (started) {
			return;
		}
		started = true;
		TickScheduler.runTimer(1L, this::tick);
	}

	private void tick() {
		MinecraftServer server = FunstartMod.getInstance().server();
		if (server == null || items.isEmpty()) {
			return;
		}
		for (ServerPlayer player : server.getPlayerList().getPlayers()) {
			ItemStack held = player.getMainHandItem();
			if (held.isEmpty()) {
				continue;
			}
			for (CustomItem item : items) {
				if (item.isItem(held)) {
					item.onTick(player, held);
				}
			}
		}
	}

	public void stop() {
	}
}
