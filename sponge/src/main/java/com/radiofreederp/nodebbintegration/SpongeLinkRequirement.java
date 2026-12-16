package com.radiofreederp.nodebbintegration;

import org.spongepowered.api.entity.living.player.server.ServerPlayer;
import org.spongepowered.api.event.Cancellable;
import org.spongepowered.api.event.Listener;
import org.spongepowered.api.event.Order;
import org.spongepowered.api.event.block.ChangeBlockEvent;
import org.spongepowered.api.event.block.InteractBlockEvent;
import org.spongepowered.api.event.command.ExecuteCommandEvent;
import org.spongepowered.api.event.entity.DamageEntityEvent;
import org.spongepowered.api.event.entity.InteractEntityEvent;
import org.spongepowered.api.event.entity.MoveEntityEvent;
import org.spongepowered.api.event.filter.cause.First;
import org.spongepowered.api.event.item.inventory.ChangeInventoryEvent;
import org.spongepowered.api.event.item.inventory.DropItemEvent;
import org.spongepowered.api.event.item.inventory.InteractItemEvent;
import org.spongepowered.api.event.item.inventory.container.InteractContainerEvent;
import org.spongepowered.api.event.network.ServerSideConnectionEvent;
import org.spongepowered.math.vector.Vector3d;

/**
 * Holds back players who must link their player to the forum first (see
 * LinkRequirement): they can look around and chat, and run /link and the
 * other commands in "Commands While Unlinked", but not move, change blocks
 * or interact. They can't be hurt
 * either, as they can't get away.
 */
public class SpongeLinkRequirement {

    public static final String EXEMPT_PERMISSION = "nodebb.link.exempt";

    @Listener(order = Order.POST)
    public void onJoin(ServerSideConnectionEvent.Join event) {
        ServerPlayer player = event.player();
        LinkRequirement.onPlayerJoin(player, player.uniqueId(), player.hasPermission(EXEMPT_PERMISSION));
    }

    @Listener(order = Order.POST)
    public void onLeave(ServerSideConnectionEvent.Leave event) {
        LinkRequirement.onPlayerQuit(event.player().uniqueId());
    }

    // Cancels the event if the player is restricted, and tells them why.
    private static void block(ServerPlayer player, Cancellable event) {
        if (player == null || !LinkRequirement.isRestricted(player.uniqueId())) return;
        event.setCancelled(true);
        LinkRequirement.onBlocked(player, player.uniqueId());
    }

    // Turning the head is allowed, and falling, so that nobody is held in the air.
    @Listener(order = Order.EARLY)
    public void onMove(MoveEntityEvent event) {
        if (!(event.entity() instanceof ServerPlayer)) return;
        ServerPlayer player = (ServerPlayer) event.entity();
        if (!LinkRequirement.isRestricted(player.uniqueId())) return;

        Vector3d from = event.originalPosition();
        Vector3d to = event.destinationPosition();
        if (from.x() == to.x() && from.z() == to.z() && to.y() <= from.y()) return;

        event.setDestinationPosition(new Vector3d(from.x(), Math.min(from.y(), to.y()), from.z()));
        LinkRequirement.onBlocked(player, player.uniqueId());
    }

    @Listener(order = Order.EARLY)
    public void onCommand(ExecuteCommandEvent.Pre event) {
        Object source = event.commandCause().root();
        if (!(source instanceof ServerPlayer)) return;
        ServerPlayer player = (ServerPlayer) source;
        if (!LinkRequirement.isRestricted(player.uniqueId())) return;
        if (LinkRequirement.isAllowedCommand(event.command())) return;
        block(player, event);
    }

    @Listener(order = Order.EARLY)
    public void onChangeBlock(ChangeBlockEvent.All event, @First ServerPlayer player) {
        block(player, event);
    }

    @Listener(order = Order.EARLY)
    public void onPrimaryBlock(InteractBlockEvent.Primary.Start event, @First ServerPlayer player) {
        block(player, event);
    }

    @Listener(order = Order.EARLY)
    public void onSecondaryBlock(InteractBlockEvent.Secondary.Pre event, @First ServerPlayer player) {
        block(player, event);
    }

    @Listener(order = Order.EARLY)
    public void onUseItem(InteractItemEvent.Secondary event, @First ServerPlayer player) {
        block(player, event);
    }

    @Listener(order = Order.EARLY)
    public void onInteractEntity(InteractEntityEvent event, @First ServerPlayer player) {
        block(player, event);
    }

    @Listener(order = Order.EARLY)
    public void onDrop(DropItemEvent.Pre event, @First ServerPlayer player) {
        block(player, event);
    }

    // Quietly: the player walks over items without trying to.
    @Listener(order = Order.EARLY)
    public void onPickup(ChangeInventoryEvent.Pickup.Pre event, @First ServerPlayer player) {
        if (LinkRequirement.isRestricted(player.uniqueId())) event.setCancelled(true);
    }

    @Listener(order = Order.EARLY)
    public void onOpenContainer(InteractContainerEvent.Open event, @First ServerPlayer player) {
        block(player, event);
    }

    // A restricted player can't hurt anything, and nothing can hurt them,
    // except falling out of the world, which would otherwise never end.
    @Listener(order = Order.EARLY)
    public void onDamage(DamageEntityEvent.Pre event) {
        if (event.entity() instanceof ServerPlayer && LinkRequirement.isRestricted(event.entity().uniqueId())) {
            ServerPlayer player = (ServerPlayer) event.entity();
            boolean outOfWorld = player.position().y() < player.world().min().y();
            if (!outOfWorld) event.setCancelled(true);
            return;
        }
        event.cause().first(ServerPlayer.class).ifPresent(player -> block(player, event));
    }
}
