package com.radiofreederp.nodebbintegration;

import net.minecraft.commands.CommandSourceStack;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.ICancellableEvent;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.CommandEvent;
import net.neoforged.neoforge.event.entity.player.AttackEntityEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.event.level.BlockEvent;

/**
 * Stops players who must link their player to the forum first (see
 * LinkRequirement) from changing blocks, interacting and running commands
 * other than those in "Commands While Unlinked". VanillaLinkGuard holds them in place.
 */
final class NeoForgeLinkRequirement {

    private NeoForgeLinkRequirement() {
    }

    // Breaking is stopped where it starts, at LeftClickBlock: NeoForge 26.1
    // renamed the break event, and 26.4 dropped EntityInteractSpecific, so
    // these are the events every NeoForge version has.
    static void listen() {
        NeoForge.EVENT_BUS.addListener(EventPriority.HIGH, (BlockEvent.EntityPlaceEvent event) -> cancel(event.getEntity(), event));
        NeoForge.EVENT_BUS.addListener(EventPriority.HIGH, (PlayerInteractEvent.LeftClickBlock event) -> cancel(event.getEntity(), event));
        NeoForge.EVENT_BUS.addListener(EventPriority.HIGH, (PlayerInteractEvent.RightClickBlock event) -> cancel(event.getEntity(), event));
        NeoForge.EVENT_BUS.addListener(EventPriority.HIGH, (PlayerInteractEvent.RightClickItem event) -> cancel(event.getEntity(), event));
        NeoForge.EVENT_BUS.addListener(EventPriority.HIGH, (PlayerInteractEvent.EntityInteract event) -> cancel(event.getEntity(), event));
        NeoForge.EVENT_BUS.addListener(EventPriority.HIGH, (AttackEntityEvent event) -> cancel(event.getEntity(), event));
        NeoForge.EVENT_BUS.addListener(EventPriority.HIGH, NeoForgeLinkRequirement::onCommand);
    }

    private static void cancel(Object player, ICancellableEvent event) {
        if (VanillaServer.isRestricted(player)) event.setCanceled(true);
    }

    private static void onCommand(CommandEvent event) {
        CommandSourceStack source = NeoForgeCommands.source(event);
        if (source == null || source.getEntity() == null) return;
        if (!LinkRequirement.isRestricted(source.getEntity().getUUID())) return;
        if (LinkRequirement.isAllowedCommand(NeoForgeCommands.command(event))) return;
        cancel(source.getEntity(), event);
    }
}
