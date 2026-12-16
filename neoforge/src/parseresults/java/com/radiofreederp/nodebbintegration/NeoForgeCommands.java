package com.radiofreederp.nodebbintegration;

import net.neoforged.neoforge.event.CommandEvent;

/**
 * Reads NeoForge's command event up to Minecraft 26.3, where it carries
 * Brigadier's parse results. Minecraft 26.4 parses commands differently; its
 * copy is in neoforge/src/parsebox.
 */
final class NeoForgeCommands {

    private NeoForgeCommands() {
    }

    // Only a command that parsed and that the sender may run is passed on.
    static void onCommand(CommandEvent event) {
        var parse = event.getParseResults();
        if (!parse.getExceptions().isEmpty() || parse.getContext().getCommand() == null) return;

        SayCommand.ran(parse.getReader().getString(), parse.getContext().getSource());
    }

    // Who ran it, and what they typed, for Require Linking.
    static net.minecraft.commands.CommandSourceStack source(CommandEvent event) {
        return event.getParseResults().getContext().getSource();
    }

    static String command(CommandEvent event) {
        return event.getParseResults().getReader().getString();
    }
}
