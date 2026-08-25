package moe.hinakusoft.funstart.listener;

import moe.hinakusoft.funstart.FunstartPlugin;
import moe.hinakusoft.funstart.manager.ServerSettings;
import org.bukkit.entity.ArmorStand;
import org.bukkit.entity.Player;
import org.bukkit.entity.ItemFrame;
import org.bukkit.entity.Entity;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.hanging.HangingBreakByEntityEvent;

public class ProtectionListener implements Listener {

    private final FunstartPlugin plugin;

    public ProtectionListener(FunstartPlugin plugin) {
        this.plugin = plugin;
    }

    @EventHandler
    public void onEntityDamage(EntityDamageEvent event) {
        ServerSettings ss = plugin.getServerSettings();
        if (!ss.isPlayersInvulnerable()) return;
        if (!(event.getEntity() instanceof Player player)) return;
        if (player.isOp()) return;
        event.setCancelled(true);
    }

    @EventHandler
    public void onEntityDamageByEntity(EntityDamageByEntityEvent event) {
        ServerSettings ss = plugin.getServerSettings();

        if (ss.isArmorStandsProtected() && event.getEntity() instanceof ArmorStand) {
            if (!(event.getDamager() instanceof Player player)) return;
            if (player.isOp()) return;
            event.setCancelled(true);
            return;
        }

        if (ss.isItemFramesProtected() && event.getEntity() instanceof ItemFrame) {
            if (!(event.getDamager() instanceof Player player)) return;
            if (player.isOp()) return;
            event.setCancelled(true);
        }
    }

    @EventHandler
    public void onHangingBreakByEntity(HangingBreakByEntityEvent event) {
        ServerSettings ss = plugin.getServerSettings();
        if (!ss.isItemFramesProtected()) return;
        if (!(event.getRemover() instanceof Player player)) return;
        if (player.isOp()) return;
        if (event.getEntity() instanceof ItemFrame) {
            event.setCancelled(true);
        }
    }
}
