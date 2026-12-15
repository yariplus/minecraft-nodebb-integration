package com.radiofreederp.nodebbintegration;

import com.mojang.brigadier.arguments.ArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.context.CommandContext;
import net.minecraft.Util;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.network.chat.ChatType;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.HoverEvent;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.Style;
import net.minecraft.network.chat.TextComponent;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.stats.Stats;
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
 * Fabric and the NeoForge mod. This is the copy for Minecraft 1.16.5; each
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
        // Minecraft 1.16.5 takes the address as text. It is checked here, as later versions check it.
        URI.create(url);

        return style
            .withClickEvent(new ClickEvent(ClickEvent.Action.OPEN_URL, url))
            .withHoverEvent(new HoverEvent(HoverEvent.Action.SHOW_TEXT, new TextComponent(hover)));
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
        // Minecraft 1.16.5 numbers its display slots: list, sidebar, below name, then a sidebar for each of the 16 team colors.
        for (int slot = 0; slot < 19; slot++) {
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

    static MutableComponent literal(String text) {
        return new TextComponent(text);
    }

    static void send(ServerPlayer player, Component text) {
        player.sendMessage(text, Util.NIL_UUID);
    }

    static void send(CommandSourceStack source, Component text) {
        source.sendSuccess(text, false);
    }

    // To every player and the console.
    static void broadcast(MinecraftServer server, Component text) {
        server.getPlayerList().broadcastMessage(text, ChatType.SYSTEM, Util.NIL_UUID);
    }

    // How long the player has played, in ticks.
    // Minecraft 1.16.5 names the stat for time played PLAY_ONE_MINUTE, though it counts ticks.
    static int playTicks(ServerPlayer player) {
        return player.getStats().getValue(Stats.CUSTOM.get(Stats.PLAY_ONE_MINUTE));
    }
}
