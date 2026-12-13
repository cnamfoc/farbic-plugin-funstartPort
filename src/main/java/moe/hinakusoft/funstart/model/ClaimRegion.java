package moe.hinakusoft.funstart.model;

import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

public class ClaimRegion {
	private UUID owner;
	private String dimension;
	private int x1;
	private int y1;
	private int z1;
	private int x2;
	private int y2;
	private int z2;
	private Set<UUID> trustedPlayers = new HashSet<>();
	private boolean allowTnt;
	private boolean allowCreeper;
	private boolean allowExplosiveThrow = true;

	public ClaimRegion() {
	}

	public ClaimRegion(UUID owner, String dimension, int x1, int y1, int z1, int x2, int y2, int z2) {
		this.owner = owner;
		this.dimension = dimension;
		this.x1 = Math.min(x1, x2);
		this.y1 = Math.min(y1, y2);
		this.z1 = Math.min(z1, z2);
		this.x2 = Math.max(x1, x2);
		this.y2 = Math.max(y1, y2);
		this.z2 = Math.max(z1, z2);
	}

	public boolean contains(String dimension, int x, int y, int z) {
		if (!this.dimension.equals(dimension)) {
			return false;
		}
		return x >= x1 && x <= x2 && y >= y1 && y <= y2 && z >= z1 && z <= z2;
	}

	public boolean overlaps(ClaimRegion other) {
		if (!dimension.equals(other.dimension)) {
			return false;
		}
		return x1 <= other.x2 && x2 >= other.x1
			&& y1 <= other.y2 && y2 >= other.y1
			&& z1 <= other.z2 && z2 >= other.z1;
	}

	public long getVolume() {
		long dx = (long) x2 - x1 + 1;
		long dy = (long) y2 - y1 + 1;
		long dz = (long) z2 - z1 + 1;
		return dx * dy * dz;
	}

	public void normalize() {
		if (trustedPlayers == null) {
			trustedPlayers = new HashSet<>();
		}
		int minX = Math.min(x1, x2);
		int minY = Math.min(y1, y2);
		int minZ = Math.min(z1, z2);
		x2 = Math.max(x1, x2);
		y2 = Math.max(y1, y2);
		z2 = Math.max(z1, z2);
		x1 = minX;
		y1 = minY;
		z1 = minZ;
	}

	public UUID getOwner() {
		return owner;
	}

	public String getDimension() {
		return dimension;
	}

	public int getX1() {
		return x1;
	}

	public int getY1() {
		return y1;
	}

	public int getZ1() {
		return z1;
	}

	public int getX2() {
		return x2;
	}

	public int getY2() {
		return y2;
	}

	public int getZ2() {
		return z2;
	}

	public Set<UUID> getTrustedPlayers() {
		return trustedPlayers;
	}

	public boolean isAllowTnt() {
		return allowTnt;
	}

	public void setAllowTnt(boolean allowTnt) {
		this.allowTnt = allowTnt;
	}

	public boolean isAllowCreeper() {
		return allowCreeper;
	}

	public void setAllowCreeper(boolean allowCreeper) {
		this.allowCreeper = allowCreeper;
	}

	public boolean isAllowExplosiveThrow() {
		return allowExplosiveThrow;
	}

	public void setAllowExplosiveThrow(boolean allowExplosiveThrow) {
		this.allowExplosiveThrow = allowExplosiveThrow;
	}
}
