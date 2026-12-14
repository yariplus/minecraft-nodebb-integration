package com.radiofreederp.nodebbintegration;

import com.mojang.brigadier.arguments.ArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.context.CommandContext;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.ChatType;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.HoverEvent;
import net.minecraft.network.chat.Style;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.scores.Objective;
import net.minecraft.world.scores.Score;
import net.minecraft.world.scores.Scoreboard;

import java.net.URI;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.function.Predicate;

/**
 * The game's code that differs between Minecraft versions, used by both the
 * Fabric and the NeoForge mod. This is the copy for Minecraft 1.20.1; each
 * folder in vanilla/ has one for its version.
 */
final class Vanilla {
    private Vanilla() {}

    // What a player needs for /nodebb: operator level 2, as for /say and other game master commands.
    private static final int ADMIN = 2;

    static boolean isAdmin(CommandSourceStack source) {
        return source.hasPermission(ADMIN);
    }

    static Predicate<CommandSourceStack> admin() {
        return Vanilla::isAdmin;
    }

    // Opens the address when clicked. Throws IllegalArgumentException for an address that isn't one.
    static Style link(Style style, String url, String hover) {
        // Minecraft 1.20.1 takes the address as text. It is checked here, as later versions check it.
        URI.create(url);

        return style
            .withClickEvent(new ClickEvent(ClickEvent.Action.OPEN_URL, url))
            .withHoverEvent(new HoverEvent(HoverEvent.Action.SHOW_TEXT, Component.literal(hover)));
    }

    static ArgumentType<String> greedyString() {
        return StringArgumentType.greedyString();
    }

    static String getString(CommandContext<?> context, String name) {
        return StringArgumentType.getString(context, name);
    }

    static double averageTickMillis(MinecraftServer server) {
        return server.getAverageTickTime();
    }

    // Each objective shown in a display slot, with the slot's name. An objective in several slots gets the first.
    static Map<Objective, String> displaySlots(Scoreboard scoreboard) {
        Map<Objective, String> slots = new HashMap<>();
        // Minecraft 1.20.1 numbers its display slots.
        for (int slot = 0; slot < Scoreboard.DISPLAY_SLOTS; slot++) {
            Objective objective = scoreboard.getDisplayObjective(slot);
            if (objective != null) slots.putIfAbsent(objective, Scoreboard.getDisplaySlotName(slot));
        }
        return slots;
    }

    // The objective's scores, by the name of what holds them.
    static Map<String, Integer> scores(Scoreboard scoreboard, Objective objective) {
        Map<String, Integer> scores = new LinkedHashMap<>();
        for (Score score : scoreboard.getPlayerScores(objective)) scores.put(score.getOwner(), score.getScore());
        return scores;
    }

    // Whether a chat message is of the given type, such as plain chat or /say.
    // Minecraft 1.20.1 gives the type itself, which is looked up by its key.
    static boolean isChatType(ChatType.Bound params, ResourceKey<ChatType> type, RegistryAccess registries) {
        return registries.registryOrThrow(Registries.CHAT_TYPE).getResourceKey(params.chatType()).filter(type::equals).isPresent();
    }
}
