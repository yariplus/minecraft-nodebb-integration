package com.radiofreederp.nodebbintegration;

import net.minecraft.commands.CommandSourceStack;
import net.minecraft.server.level.ServerPlayer;

import java.util.Locale;

/**
 * Sends /say to the forum's chat, for the NeoForge and Forge mods, and the
 * Fabric mod for Minecraft 1.18.2. Their command events come before a
 * command runs, and each loader and Minecraft version reads the event in its
 * own way (see NeoForgeCommands, ForgeCommands and the 1.18.2 FabricChat);
 * this is what they share.
 */
final class SayCommand {

    private SayCommand() {
    }

    /**
     * @param input  a command that parsed and is about to run, with or without its slash
     * @param source who runs it
     */
    static void ran(String input, CommandSourceStack source) {
        input = input.trim();
        if (input.startsWith("/")) input = input.substring(1);

        String[] parts = input.split(" ", 2);
        String label = parts[0].toLowerCase(Locale.ROOT);
        if (!label.equals("say") && !label.equals("minecraft:say")) return;
        if (parts.length < 2 || parts[1].trim().isEmpty()) return;

        String name = source.getEntity() instanceof ServerPlayer ? source.getEntity().getName().getString() : "Server";
        MinecraftServerEvents.onBroadcast(name, parts[1].trim());
    }
}
