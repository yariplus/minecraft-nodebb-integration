package com.radiofreederp.nodebbintegration;

import net.fabricmc.fabric.api.event.player.AttackBlockCallback;
import net.fabricmc.fabric.api.event.player.AttackEntityCallback;
import net.fabricmc.fabric.api.event.player.PlayerBlockBreakEvents;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.fabricmc.fabric.api.event.player.UseEntityCallback;
import net.minecraft.world.InteractionResult;

/**
 * Stops players who must link their player to the forum first (see
 * LinkRequirement) from breaking, placing and using blocks, and from using
 * or hitting entities. VanillaLinkGuard holds them in place. Fabric API has
 * no event for commands, so their other commands are not stopped.
 */
final class FabricLinkRequirement {

    private FabricLinkRequirement() {
    }

    static void listen() {
        PlayerBlockBreakEvents.BEFORE.register((world, player, pos, state, blockEntity) -> !VanillaServer.isRestricted(player));
        AttackBlockCallback.EVENT.register((player, world, hand, pos, direction) -> result(player));
        UseBlockCallback.EVENT.register((player, world, hand, hit) -> result(player));
        UseEntityCallback.EVENT.register((player, world, hand, entity, hit) -> result(player));
        AttackEntityCallback.EVENT.register((player, world, hand, entity, hit) -> result(player));
    }

    private static InteractionResult result(Object player) {
        return VanillaServer.isRestricted(player) ? InteractionResult.FAIL : InteractionResult.PASS;
    }
}
