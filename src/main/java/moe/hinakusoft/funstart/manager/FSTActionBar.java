package moe.hinakusoft.funstart.manager;

import moe.hinakusoft.funstart.FunstartMod;
import moe.hinakusoft.funstart.util.Text;
import moe.hinakusoft.funstart.util.TickScheduler;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public class FSTActionBar {
	private static final int DISPLAY_TICKS = 40;
	private static final int INTERVAL = 5;

	private final Map<UUID, List<BarMessage>> messages = new ConcurrentHashMap<>();
	private boolean started;

	public void start() {
		if (started) {
			return;
		}
		started = true;
		TickScheduler.runTimer(INTERVAL, this::tick);
	}

	private void tick() {
		MinecraftServer server = FunstartMod.getInstance().server();
		if (server == null) {
			return;
		}
		for (ServerPlayer player : server.getPlayerList().getPlayers()) {
			List<BarMessage> list = messages.get(player.getUUID());
			if (list == null || list.isEmpty()) {
				continue;
			}
			MutableComponent result;
			synchronized (list) {
				Iterator<BarMessage> iterator = list.iterator();
				while (iterator.hasNext()) {
					BarMessage message = iterator.next();
					message.ticks -= INTERVAL;
					if (message.ticks <= 0) {
						iterator.remove();
					}
				}
				if (list.isEmpty()) {
					continue;
				}
				result = Text.legacy("");
				boolean first = true;
				for (BarMessage message : list) {
					if (!first) {
						result.append(Text.legacy(" \u00a78| \u00a7r"));
					}
					first = false;
					result.append(Text.legacy(message.text));
					if (message.count > 1) {
						result.append(Text.legacy(" \u00a77(x" + message.count + ")"));
					}
				}
			}
			player.sendOverlayMessage(result);
		}
	}

	public void add(ServerPlayer player, String text) {
		List<BarMessage> list = messages.computeIfAbsent(player.getUUID(), ignored -> new ArrayList<>());
		synchronized (list) {
			for (BarMessage message : list) {
				if (message.text.equals(text)) {
					message.ticks = DISPLAY_TICKS;
					message.count++;
					return;
				}
			}
			list.add(new BarMessage(text));
		}
	}

	public void clear() {
		messages.clear();
	}

	private static final class BarMessage {
		private final String text;
		private int ticks = DISPLAY_TICKS;
		private int count = 1;

		private BarMessage(String text) {
			this.text = text;
		}
	}
}
