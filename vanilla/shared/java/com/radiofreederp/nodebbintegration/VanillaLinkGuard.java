package com.radiofreederp.nodebbintegration;

import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Holds players who must link their player to the forum first (see
 * LinkRequirement) where they stood, for every mod loader. The game has no
 * event for a player moving, so each tick a restricted player who moved is
 * put back. Turning the head is allowed, and falling, so that nobody is held
 * in the air.
 *
 * Breaking, placing and using blocks are stopped by each loader's own events,
 * where it has them.
 */
final class VanillaLinkGuard {

    // Written for Java 8, which Forge for Minecraft 1.16.5 runs on.

    private VanillaLinkGuard() {
    }

    // Where each restricted player is held. Only used on the server thread.
    private static final Map<UUID, double[]> held = new HashMap<>();

    /** Called on the server thread, every tick. */
    static void tick(MinecraftServer server) {
        if (server == null) return;

        List<UUID> restricted = LinkRequirement.getRestricted();
        held.keySet().retainAll(restricted);

        for (UUID id : restricted) {
            ServerPlayer player = server.getPlayerList().getPlayer(id);
            if (player == null) continue;

            double[] at = held.get(id);
            if (at == null) {
                held.put(id, new double[] {player.getX(), player.getY(), player.getZ()});
                continue;
            }

            // Falling is allowed.
            if (player.getY() < at[1]) at[1] = player.getY();

            boolean moved = Math.abs(player.getX() - at[0]) > 0.01
                || Math.abs(player.getZ() - at[2]) > 0.01
                || player.getY() > at[1] + 0.01;
            if (!moved) continue;

            if (player.isPassenger()) player.stopRiding();
            player.teleportTo(at[0], at[1], at[2]);
            LinkRequirement.onBlocked(player, id);
        }
    }
}
