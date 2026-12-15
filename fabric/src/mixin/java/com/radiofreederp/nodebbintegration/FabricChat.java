package com.radiofreederp.nodebbintegration;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.ParseResults;
import com.mojang.brigadier.StringReader;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.server.level.ServerPlayer;

/**
 * What the mixins for Minecraft 1.18.2 pass on: chat, and commands, of which
 * /say is sent to the forum's chat.
 */
public final class FabricChat {

    private FabricChat() {
    }

    public static void chat(ServerPlayer player, String text) {
        MinecraftServerEvents.onPlayerChat(player.getUUID().toString(), player.getName().getString(), text);
    }

    // Only a command that parses and that the sender may run is passed on.
    public static void command(CommandDispatcher<CommandSourceStack> dispatcher, CommandSourceStack source, String command) {
        StringReader reader = new StringReader(command);
        if (reader.canRead() && reader.peek() == '/') reader.skip();

        ParseResults<CommandSourceStack> parse = dispatcher.parse(reader, source);
        if (!parse.getExceptions().isEmpty() || parse.getContext().getCommand() == null) return;

        SayCommand.ran(command, source);
    }
}
