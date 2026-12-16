package com.radiofreederp.nodebbintegration;

import com.mojang.brigadier.exceptions.CommandSyntaxException;
import net.neoforged.neoforge.event.CommandEvent;

/**
 * Reads NeoForge's command event from Minecraft 26.4, where commands are
 * parsed into a ParseBox. The copy for earlier versions is in
 * neoforge/src/parseresults.
 */
final class NeoForgeCommands {

    private NeoForgeCommands() {
    }

    // Only a command that parsed and that the sender may run is passed on.
    static void onCommand(CommandEvent event) {
        var parse = event.getParseResults();
        try {
            parse.unpack();
        } catch (CommandSyntaxException e) {
            return;
        }

        SayCommand.ran(parse.commandString(), event.getExecutionContext());
    }

    // Who ran it, and what they typed, for Require Linking.
    static net.minecraft.commands.CommandSourceStack source(CommandEvent event) {
        return event.getExecutionContext();
    }

    static String command(CommandEvent event) {
        return event.getParseResults().commandString();
    }
}
