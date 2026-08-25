package moe.hinakusoft.funstart.manager;

import org.bukkit.configuration.file.YamlConfiguration;

import java.io.File;
import java.io.IOException;

public class ServerSettings {

    private static final int DEFAULT_SPAWN_RADIUS = 360;

    private final File file;
    private final YamlConfiguration config;

    private int spawnRadiusX = DEFAULT_SPAWN_RADIUS;
    private int spawnRadiusZ = DEFAULT_SPAWN_RADIUS;
    private boolean allowExplosiveThrow = true;
    private boolean armorStandsProtected = false;
    private boolean itemFramesProtected = false;
    private boolean playersInvulnerable = false;

    public ServerSettings(File dataFolder) {
        this.file = new File(dataFolder, "server-settings.yml");
        this.config = YamlConfiguration.loadConfiguration(file);
        load();
    }

    private void load() {
        spawnRadiusX = config.getInt("spawn-radius-x", DEFAULT_SPAWN_RADIUS);
        spawnRadiusZ = config.getInt("spawn-radius-z", DEFAULT_SPAWN_RADIUS);
        allowExplosiveThrow = config.getBoolean("allow-explosive-throw", true);
        armorStandsProtected = config.getBoolean("armor-stands-protected", false);
        itemFramesProtected = config.getBoolean("item-frames-protected", false);
        playersInvulnerable = config.getBoolean("players-invulnerable", false);
    }

    public void save() {
        config.set("spawn-radius-x", spawnRadiusX);
        config.set("spawn-radius-z", spawnRadiusZ);
        config.set("allow-explosive-throw", allowExplosiveThrow);
        config.set("armor-stands-protected", armorStandsProtected);
        config.set("item-frames-protected", itemFramesProtected);
        config.set("players-invulnerable", playersInvulnerable);
        try {
            config.save(file);
        } catch (IOException ignored) {
        }
    }

    public int getSpawnRadiusX() { return spawnRadiusX; }
    public void setSpawnRadiusX(int v) { this.spawnRadiusX = Math.max(0, v); save(); }

    public int getSpawnRadiusZ() { return spawnRadiusZ; }
    public void setSpawnRadiusZ(int v) { this.spawnRadiusZ = Math.max(0, v); save(); }

    public void resetSpawnRadius() {
        this.spawnRadiusX = DEFAULT_SPAWN_RADIUS;
        this.spawnRadiusZ = DEFAULT_SPAWN_RADIUS;
        save();
    }

    public boolean isAllowExplosiveThrow() { return allowExplosiveThrow; }
    public void setAllowExplosiveThrow(boolean v) { this.allowExplosiveThrow = v; save(); }

    public boolean isArmorStandsProtected() { return armorStandsProtected; }
    public void setArmorStandsProtected(boolean v) { this.armorStandsProtected = v; save(); }

    public boolean isItemFramesProtected() { return itemFramesProtected; }
    public void setItemFramesProtected(boolean v) { this.itemFramesProtected = v; save(); }

    public boolean isPlayersInvulnerable() { return playersInvulnerable; }
    public void setPlayersInvulnerable(boolean v) { this.playersInvulnerable = v; save(); }
}
