package com.radiofreederp.nodebbintegration;

import com.mojang.brigadier.arguments.ArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.context.CommandContext;

/**
 * Command arguments for Minecraft 1.21.11, which takes Brigadier's own.
 * Minecraft 26 has its own version of this class in the fabric-26.4 module.
 */
final class FabricArguments {
    private FabricArguments() {}

    static ArgumentType<String> greedyString() {
        return StringArgumentType.greedyString();
    }

    static String getString(CommandContext<?> context, String name) {
        return StringArgumentType.getString(context, name);
    }
}
