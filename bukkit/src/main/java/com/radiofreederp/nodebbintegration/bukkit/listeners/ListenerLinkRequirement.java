package com.radiofreederp.nodebbintegration.bukkit.listeners;

import com.radiofreederp.nodebbintegration.LinkRequirement;
import org.bukkit.Location;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;
import org.bukkit.entity.Projectile;
import org.bukkit.event.Cancellable;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.block.BlockPlaceEvent;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.entity.EntityPickupItemEvent;
import org.bukkit.event.hanging.HangingBreakByEntityEvent;
import org.bukkit.event.inventory.InventoryOpenEvent;
import org.bukkit.event.player.PlayerArmorStandManipulateEvent;
import org.bukkit.event.player.PlayerBucketEmptyEvent;
import org.bukkit.event.player.PlayerBucketFillEvent;
import org.bukkit.event.player.PlayerCommandPreprocessEvent;
import org.bukkit.event.player.PlayerDropItemEvent;
import org.bukkit.event.player.PlayerInteractEntityEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerMoveEvent;
import org.bukkit.event.player.PlayerQuitEvent;

/**
 * Holds back players who must link their player to the forum first (see
 * LinkRequirement): they can look around and chat, and run /link and the
 * other commands in "Commands While Unlinked", but not move, change blocks
 * or interact. They can't be hurt
 * either, as they can't get away.
 */
public class ListenerLinkRequirement implements Listener {

    public static final String EXEMPT_PERMISSION = "nodebb.link.exempt";

    @EventHandler(priority = EventPriority.MONITOR)
    public void onJoin(PlayerJoinEvent event) {
        Player player = event.getPlayer();
        LinkRequirement.onPlayerJoin(player, player.getUniqueId(), player.hasPermission(EXEMPT_PERMISSION));
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onQuit(PlayerQuitEvent event) {
        LinkRequirement.onPlayerQuit(event.getPlayer().getUniqueId());
    }

    // Cancels the event if the player is restricted, and tells them why.
    private static boolean block(Player player, Cancellable event) {
        if (!LinkRequirement.isRestricted(player.getUniqueId())) return false;
        event.setCancelled(true);
        LinkRequirement.onBlocked(player, player.getUniqueId());
        return true;
    }

    // The player who did it, directly or with a projectile.
    private static Player playerOf(Entity entity) {
        if (entity instanceof Player) return (Player) entity;
        if (entity instanceof Projectile && ((Projectile) entity).getShooter() instanceof Player) {
            return (Player) ((Projectile) entity).getShooter();
        }
        return null;
    }

    // Turning the head is allowed, and falling, so that nobody is held in the air.
    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onMove(PlayerMoveEvent event) {
        Player player = event.getPlayer();
        if (!LinkRequirement.isRestricted(player.getUniqueId())) return;

        Location from = event.getFrom();
        Location to = event.getTo();
        if (to == null) return;
        if (from.getX() == to.getX() && from.getZ() == to.getZ() && to.getY() <= from.getY()) return;

        Location back = from.clone();
        back.setYaw(to.getYaw());
        back.setPitch(to.getPitch());
        if (to.getY() < from.getY()) back.setY(to.getY());
        event.setTo(back);
        LinkRequirement.onBlocked(player, player.getUniqueId());
    }

    @EventHandler(priority = EventPriority.LOW, ignoreCancelled = true)
    public void onCommand(PlayerCommandPreprocessEvent event) {
        Player player = event.getPlayer();
        if (!LinkRequirement.isRestricted(player.getUniqueId())) return;
        if (LinkRequirement.isAllowedCommand(event.getMessage())) return;
        block(player, event);
    }

    @EventHandler(priority = EventPriority.LOW, ignoreCancelled = true)
    public void onBreak(BlockBreakEvent event) {
        block(event.getPlayer(), event);
    }

    @EventHandler(priority = EventPriority.LOW, ignoreCancelled = true)
    public void onPlace(BlockPlaceEvent event) {
        block(event.getPlayer(), event);
    }

    // Not ignoreCancelled: clicking air arrives cancelled, and would still use the item.
    @EventHandler(priority = EventPriority.LOW)
    public void onInteract(PlayerInteractEvent event) {
        block(event.getPlayer(), event);
    }

    @EventHandler(priority = EventPriority.LOW, ignoreCancelled = true)
    public void onInteractEntity(PlayerInteractEntityEvent event) {
        block(event.getPlayer(), event);
    }

    @EventHandler(priority = EventPriority.LOW, ignoreCancelled = true)
    public void onArmorStand(PlayerArmorStandManipulateEvent event) {
        block(event.getPlayer(), event);
    }

    @EventHandler(priority = EventPriority.LOW, ignoreCancelled = true)
    public void onBucketEmpty(PlayerBucketEmptyEvent event) {
        block(event.getPlayer(), event);
    }

    @EventHandler(priority = EventPriority.LOW, ignoreCancelled = true)
    public void onBucketFill(PlayerBucketFillEvent event) {
        block(event.getPlayer(), event);
    }

    @EventHandler(priority = EventPriority.LOW, ignoreCancelled = true)
    public void onDrop(PlayerDropItemEvent event) {
        block(event.getPlayer(), event);
    }

    // Quietly: the player walks over items without trying to.
    @EventHandler(priority = EventPriority.LOW, ignoreCancelled = true)
    public void onPickup(EntityPickupItemEvent event) {
        if (event.getEntity() instanceof Player && LinkRequirement.isRestricted(event.getEntity().getUniqueId())) {
            event.setCancelled(true);
        }
    }

    @EventHandler(priority = EventPriority.LOW, ignoreCancelled = true)
    public void onOpenInventory(InventoryOpenEvent event) {
        if (event.getPlayer() instanceof Player) block((Player) event.getPlayer(), event);
    }

    @EventHandler(priority = EventPriority.LOW, ignoreCancelled = true)
    public void onHangingBreak(HangingBreakByEntityEvent event) {
        Player player = playerOf(event.getRemover());
        if (player != null) block(player, event);
    }

    // A restricted player can't hurt anything, and nothing can hurt them.
    @EventHandler(priority = EventPriority.LOW, ignoreCancelled = true)
    public void onDamage(EntityDamageEvent event) {
        // Except falling out of the world, which would otherwise never end.
        if (event.getEntity() instanceof Player && LinkRequirement.isRestricted(event.getEntity().getUniqueId())) {
            if (event.getCause() != EntityDamageEvent.DamageCause.VOID) event.setCancelled(true);
            return;
        }
        if (event instanceof EntityDamageByEntityEvent) {
            Player player = playerOf(((EntityDamageByEntityEvent) event).getDamager());
            if (player != null) block(player, event);
        }
    }
}
