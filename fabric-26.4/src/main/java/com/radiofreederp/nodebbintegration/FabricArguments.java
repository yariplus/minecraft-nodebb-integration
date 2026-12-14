package com.radiofreederp.nodebbintegration;

import com.mojang.brigadier.arguments.ArgumentType;
import com.mojang.brigadier.context.CommandContext;
import net.minecraft.commands.arguments.StringArgument;

/**
 * Command arguments for Minecraft 26, which accepts only its own argument
 * types. Minecraft 1.21.11 has its own version of this class in the fabric
 * module.
 */
final class FabricArguments {
    private FabricArguments() {}

    static ArgumentType<String> greedyString() {
        return StringArgument.greedyString();
    }

    static String getString(CommandContext<?> context, String name) {
        return StringArgument.getString(context, name);
    }
}
