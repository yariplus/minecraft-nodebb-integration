package com.radiofreederp.nodebbintegration;

import com.mojang.brigadier.exceptions.CommandSyntaxException;
import net.minecraftforge.event.CommandEvent;

/**
 * Reads Forge's command event from Minecraft 26.4, where commands are parsed
 * into a ParseBox. The copy for earlier versions is in forge/src/parseresults.
 */
final class ForgeCommands {

    private ForgeCommands() {
    }

    // /say is sent to the forum's chat. The event comes before the command
    // runs, so only a command that parsed and that the sender may run is passed on.
    static void onCommand(CommandEvent event) {
        var parse = event.getParseResults();
        try {
            parse.unpack();
        } catch (CommandSyntaxException e) {
            return;
        }

        SayCommand.ran(parse.commandString(), event.getContext());
    }
}
