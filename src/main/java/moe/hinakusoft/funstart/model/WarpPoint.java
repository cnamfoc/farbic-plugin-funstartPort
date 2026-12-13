package moe.hinakusoft.funstart.model;

import java.util.UUID;

public class WarpPoint {
	private String id;
	private String name;
	private UUID owner;
	private String dimension;
	private double x;
	private double y;
	private double z;
	private float yaw;
	private float pitch;

	public WarpPoint() {
	}

	public WarpPoint(String id, String name, UUID owner, String dimension,
					 double x, double y, double z, float yaw, float pitch) {
		this.id = id;
		this.name = name;
		this.owner = owner;
		this.dimension = dimension;
		this.x = x;
		this.y = y;
		this.z = z;
		this.yaw = yaw;
		this.pitch = pitch;
	}

	public String getId() {
		return id;
	}

	public String getName() {
		return name;
	}

	public UUID getOwner() {
		return owner;
	}

	public String getDimension() {
		return dimension;
	}

	public double getX() {
		return x;
	}

	public double getY() {
		return y;
	}

	public double getZ() {
		return z;
	}

	public float getYaw() {
		return yaw;
	}

	public float getPitch() {
		return pitch;
	}
}
