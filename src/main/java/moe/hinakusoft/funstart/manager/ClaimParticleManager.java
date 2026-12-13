package moe.hinakusoft.funstart.manager;

import moe.hinakusoft.funstart.FunstartMod;
import moe.hinakusoft.funstart.model.ClaimRegion;
import moe.hinakusoft.funstart.util.TickScheduler;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;

import java.util.List;
import java.util.UUID;

public class ClaimParticleManager {
	private boolean started;

	public void start() {
		if (started) {
			return;
		}
		started = true;
		TickScheduler.runTimer(15L, this::tick);
	}

	public void stop() {
	}

	private void tick() {
		MinecraftServer server = FunstartMod.getInstance().server();
		if (server == null) {
			return;
		}
		ClaimManager manager = FunstartMod.getInstance().getClaimManager();
		if (manager == null) {
			return;
		}
		List<ClaimRegion> claims = manager.getAllClaims();
		for (ServerPlayer player : server.getPlayerList().getPlayers()) {
			String dimension = player.level().dimension().identifier().toString();
			for (ClaimRegion claim : claims) {
				if (!dimension.equals(claim.getDimension())) {
					continue;
				}
				double cx = (claim.getX1() + claim.getX2()) / 2.0;
				double cz = (claim.getZ1() + claim.getZ2()) / 2.0;
				double dx = player.getX() - cx;
				double dz = player.getZ() - cz;
				if (dx * dx + dz * dz > 2500.0) {
					continue;
				}
				boolean owner = claim.getOwner().equals(player.getUUID());
				showBorders(player, claim, owner);
			}
			UUID uuid = player.getUUID();
			ClaimManager.ClaimSessionData session = manager.getSession(uuid);
			if (session != null && session.firstSet && session.secondCornerSet && session.breakDimension != null
				&& session.breakDimension.equals(session.firstDimension)) {
				showSessionPreview(player, session);
			}
		}
	}

	private void showBorders(ServerPlayer player, ClaimRegion claim, boolean owner) {
		int x1 = Math.min(claim.getX1(), claim.getX2());
		int x2 = Math.max(claim.getX1(), claim.getX2());
		int y1 = Math.min(claim.getY1(), claim.getY2());
		int y2 = Math.max(claim.getY1(), claim.getY2());
		int z1 = Math.min(claim.getZ1(), claim.getZ2());
		int z2 = Math.max(claim.getZ1(), claim.getZ2());
		if (owner) {
			showRectangle(player, x1, z1, x2, z2, y1);
			showRectangle(player, x1, z1, x2, z2, y2);
		} else {
			showRectangleSmoke(player, x1, z1, x2, z2, y1);
			showRectangleSmoke(player, x1, z1, x2, z2, y2);
		}
	}

	private void showRectangle(ServerPlayer player, int x1, int z1, int x2, int z2, int y) {
		ServerLevel level = player.level();
		for (int x = x1; x <= x2; x += 2) {
			level.sendParticles(player, ParticleTypes.HAPPY_VILLAGER, true, false, x + 0.5, y + 0.5, z1 + 0.5, 1, 0, 0, 0, 0);
			level.sendParticles(player, ParticleTypes.HAPPY_VILLAGER, true, false, x + 0.5, y + 0.5, z2 + 0.5, 1, 0, 0, 0, 0);
		}
		for (int z = z1 + 1; z < z2; z += 2) {
			level.sendParticles(player, ParticleTypes.HAPPY_VILLAGER, true, false, x1 + 0.5, y + 0.5, z + 0.5, 1, 0, 0, 0, 0);
			level.sendParticles(player, ParticleTypes.HAPPY_VILLAGER, true, false, x2 + 0.5, y + 0.5, z + 0.5, 1, 0, 0, 0, 0);
		}
	}

	private void showRectangleSmoke(ServerPlayer player, int x1, int z1, int x2, int z2, int y) {
		ServerLevel level = player.level();
		for (int x = x1; x <= x2; x += 2) {
			level.sendParticles(player, ParticleTypes.WHITE_SMOKE, true, false, x + 0.5, y + 0.5, z1 + 0.5, 1, 0, 0, 0, 0);
			level.sendParticles(player, ParticleTypes.WHITE_SMOKE, true, false, x + 0.5, y + 0.5, z2 + 0.5, 1, 0, 0, 0, 0);
		}
		for (int z = z1 + 1; z < z2; z += 2) {
			level.sendParticles(player, ParticleTypes.WHITE_SMOKE, true, false, x1 + 0.5, y + 0.5, z + 0.5, 1, 0, 0, 0, 0);
			level.sendParticles(player, ParticleTypes.WHITE_SMOKE, true, false, x2 + 0.5, y + 0.5, z + 0.5, 1, 0, 0, 0, 0);
		}
	}

	private void showSessionPreview(ServerPlayer player, ClaimManager.ClaimSessionData session) {
		int x1 = Math.min(session.x1, session.x2);
		int x2 = Math.max(session.x1, session.x2);
		int y1 = Math.min(session.y1, session.y2);
		int y2 = Math.max(session.y1, session.y2);
		int z1 = Math.min(session.z1, session.z2);
		int z2 = Math.max(session.z1, session.z2);
		ServerLevel level = player.level();
		for (int x = x1; x <= x2; x += 2) {
			for (int y : new int[]{y1, y2}) {
				level.sendParticles(player, ParticleTypes.WHITE_SMOKE, true, false, x + 0.5, y + 0.5, z1 + 0.5, 1, 0, 0, 0, 0);
				level.sendParticles(player, ParticleTypes.WHITE_SMOKE, true, false, x + 0.5, y + 0.5, z2 + 0.5, 1, 0, 0, 0, 0);
			}
		}
		for (int z = z1 + 1; z < z2; z += 2) {
			for (int y : new int[]{y1, y2}) {
				level.sendParticles(player, ParticleTypes.WHITE_SMOKE, true, false, x1 + 0.5, y + 0.5, z + 0.5, 1, 0, 0, 0, 0);
				level.sendParticles(player, ParticleTypes.WHITE_SMOKE, true, false, x2 + 0.5, y + 0.5, z + 0.5, 1, 0, 0, 0, 0);
			}
		}
		for (int y = y1 + 1; y < y2; y += 2) {
			level.sendParticles(player, ParticleTypes.WHITE_SMOKE, true, false, x1 + 0.5, y + 0.5, z1 + 0.5, 1, 0, 0, 0, 0);
			level.sendParticles(player, ParticleTypes.WHITE_SMOKE, true, false, x1 + 0.5, y + 0.5, z2 + 0.5, 1, 0, 0, 0, 0);
			level.sendParticles(player, ParticleTypes.WHITE_SMOKE, true, false, x2 + 0.5, y + 0.5, z1 + 0.5, 1, 0, 0, 0, 0);
			level.sendParticles(player, ParticleTypes.WHITE_SMOKE, true, false, x2 + 0.5, y + 0.5, z2 + 0.5, 1, 0, 0, 0, 0);
		}
	}
}
