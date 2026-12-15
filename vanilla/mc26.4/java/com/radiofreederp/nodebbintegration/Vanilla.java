package com.radiofreederp.nodebbintegration;

import com.mojang.brigadier.arguments.ArgumentType;
import com.mojang.brigadier.context.CommandContext;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.StringArgument;
import net.minecraft.network.chat.ChatType;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.HoverEvent;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.PlayerChatMessage;
import net.minecraft.network.chat.Style;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.stats.Stats;
import net.minecraft.world.scores.DisplaySlot;
import net.minecraft.world.scores.Objective;
import net.minecraft.world.scores.PlayerScoreEntry;
import net.minecraft.world.scores.Scoreboard;
import net.minecraft.server.permissions.PermissionCheck;
import net.minecraft.server.permissions.Permissions;

import java.net.URI;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;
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

    static double averageTickMillis(MinecraftServer server) {
        return server.getAverageTickTimeNanos() / 1_000_000.0;
    }

    // Each objective shown in a display slot, with the slot's name. An objective in several slots gets the first.
    static Map<Objective, String> displaySlots(Scoreboard scoreboard) {
        Map<Objective, String> slots = new HashMap<>();
        for (DisplaySlot slot : DisplaySlot.values()) {
            Objective objective = scoreboard.getDisplayObjective(slot);
            if (objective != null) slots.putIfAbsent(objective, slot.getSerializedName());
        }
        return slots;
    }

    // The objective's scores, by the name of what holds them.
    static Map<String, Integer> scores(Scoreboard scoreboard, Objective objective) {
        Map<String, Integer> scores = new LinkedHashMap<>();
        for (PlayerScoreEntry entry : scoreboard.listPlayerScores(objective)) scores.put(entry.owner(), entry.value());
        return scores;
    }

    // Whether a chat message is of the given type, such as plain chat or /say.
    static boolean isChatType(ChatType.Bound params, ResourceKey<ChatType> type, MinecraftServer server) {
        return params.chatType().is(type);
    }

    // The text a player typed, from a chat message.
    static String chatText(PlayerChatMessage message) {
        return message.signedContent();
    }

    // The text of a /say, as the game shows it.
    static String sayText(PlayerChatMessage message) {
        return message.decoratedContent().getString();
    }

    static MutableComponent literal(String text) {
        return Component.literal(text);
    }

    static void send(ServerPlayer player, Component text) {
        player.sendSystemMessage(text);
    }

    static void send(CommandSourceStack source, Component text) {
        source.sendSystemMessage(text);
    }

    // To every player and the console.
    static void broadcast(MinecraftServer server, Component text) {
        server.getPlayerList().broadcastSystemMessage(text, false);
    }

    // How long the player has played, in ticks.
    static int playTicks(ServerPlayer player) {
        return player.getStats().getValue(Stats.CUSTOM.get(Stats.PLAY_TIME));
    }
}
