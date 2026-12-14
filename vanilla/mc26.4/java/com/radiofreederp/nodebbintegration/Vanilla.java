package com.radiofreederp.nodebbintegration;

import com.mojang.brigadier.arguments.ArgumentType;
import com.mojang.brigadier.context.CommandContext;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.StringArgument;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.HoverEvent;
import net.minecraft.network.chat.Style;
import net.minecraft.server.permissions.PermissionCheck;
import net.minecraft.server.permissions.Permissions;

import java.net.URI;
import java.util.function.Predicate;

/**
 * The game's code that differs between Minecraft versions, used by both the
 * Fabric and the NeoForge mod. This is the copy for Minecraft 26.4; each
 * folder in vanilla/ has one for its version.
 */
final class Vanilla {
    private Vanilla() {}

    // What a player needs for /nodebb: operator level 2, as for /say and other game master commands.
    private static final PermissionCheck ADMIN = new PermissionCheck.Require(Permissions.COMMANDS_GAMEMASTER);

    static boolean isAdmin(CommandSourceStack source) {
        return ADMIN.check(source.permissions());
    }

    // Minecraft 26 accepts only its own permission checks for a command, and fails to start with any other.
    static Predicate<CommandSourceStack> admin() {
        return Commands.hasPermission(ADMIN);
    }

    // Opens the address when clicked. Throws IllegalArgumentException for an address that isn't one.
    static Style link(Style style, String url, String hover) {
        return style
            .withClickEvent(new ClickEvent.OpenUrl(URI.create(url)))
            .withHoverEvent(new HoverEvent.ShowText(Component.literal(hover)));
    }

    // Minecraft 26 accepts only its own argument types for a command.
    static ArgumentType<String> greedyString() {
        return StringArgument.greedyString();
    }

    static String getString(CommandContext<?> context, String name) {
        return StringArgument.getString(context, name);
    }
}
