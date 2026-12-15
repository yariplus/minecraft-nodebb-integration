package com.radiofreederp.nodebbintegration;

import com.mojang.brigadier.ParseResults;
import net.minecraft.commands.CommandSourceStack;
import net.minecraftforge.event.CommandEvent;

/**
 * Reads Forge's command event up to Minecraft 26.3, where it carries
 * Brigadier's parse results. Minecraft 26.4 parses commands differently; its
 * copy is in forge/src/parsebox.
 */
final class ForgeCommands {

    private ForgeCommands() {
    }

    // /say is sent to the forum's chat. The event comes before the command
    // runs, so only a command that parsed and that the sender may run is passed on.
    static void onCommand(CommandEvent event) {
        ParseResults<CommandSourceStack> parse = event.getParseResults();
        if (!parse.getExceptions().isEmpty() || parse.getContext().getCommand() == null) return;

        SayCommand.ran(parse.getReader().getString(), parse.getContext().getSource());
    }
}
