package moe.hinakusoft.funstart.manager;

import moe.hinakusoft.funstart.util.JsonStore;

import java.nio.file.Path;

public class ServerSettings {
	private static final int DEFAULT_SPAWN_RADIUS = 360;

	private transient Path file;
	private int spawnRadiusX = DEFAULT_SPAWN_RADIUS;
	private int spawnRadiusZ = DEFAULT_SPAWN_RADIUS;
	private boolean allowExplosiveThrow = true;
	private boolean armorStandsProtected = false;
	private boolean itemFramesProtected = false;
	private boolean playersInvulnerable = false;

	public ServerSettings() {
	}

	public ServerSettings(Path directory) {
		file = directory.resolve("settings.json");
		ServerSettings loaded = JsonStore.read(file, ServerSettings.class);
		if (loaded != null) {
			spawnRadiusX = Math.max(0, loaded.spawnRadiusX);
			spawnRadiusZ = Math.max(0, loaded.spawnRadiusZ);
			allowExplosiveThrow = loaded.allowExplosiveThrow;
			armorStandsProtected = loaded.armorStandsProtected;
			itemFramesProtected = loaded.itemFramesProtected;
			playersInvulnerable = loaded.playersInvulnerable;
		} else {
			save();
		}
	}

	public void save() {
		JsonStore.write(file, this);
	}

	public int getSpawnRadiusX() {
		return spawnRadiusX;
	}

	public void setSpawnRadiusX(int value) {
		spawnRadiusX = Math.max(0, value);
		save();
	}

	public int getSpawnRadiusZ() {
		return spawnRadiusZ;
	}

	public void setSpawnRadiusZ(int value) {
		spawnRadiusZ = Math.max(0, value);
		save();
	}

	public void resetSpawnRadius() {
		spawnRadiusX = DEFAULT_SPAWN_RADIUS;
		spawnRadiusZ = DEFAULT_SPAWN_RADIUS;
		save();
	}

	public boolean isAllowExplosiveThrow() {
		return allowExplosiveThrow;
	}

	public void setAllowExplosiveThrow(boolean value) {
		allowExplosiveThrow = value;
		save();
	}

	public boolean isArmorStandsProtected() {
		return armorStandsProtected;
	}

	public void setArmorStandsProtected(boolean value) {
		armorStandsProtected = value;
		save();
	}

	public boolean isItemFramesProtected() {
		return itemFramesProtected;
	}

	public void setItemFramesProtected(boolean value) {
		itemFramesProtected = value;
		save();
	}

	public boolean isPlayersInvulnerable() {
		return playersInvulnerable;
	}

	public void setPlayersInvulnerable(boolean value) {
		playersInvulnerable = value;
		save();
	}
}
