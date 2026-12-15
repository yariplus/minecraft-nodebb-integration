package com.radiofreederp.nodebbintegration;

import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.message.v1.ServerMessageEvents;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.network.chat.ChatType;
import net.minecraft.network.chat.PlayerChatMessage;
import net.minecraft.server.level.ServerPlayer;

/**
 * Commands, chat and /say, through Fabric API's events for Minecraft 1.19
 * and later. Minecraft 1.18.2 has no chat events; its copy is in
 * fabric/src/mixin.
 */
final class FabricEvents {

    private FabricEvents() {
    }

    static void listen(NodeBBIntegrationFabric mod) {
        CommandRegistrationCallback.EVENT.register((dispatcher, registryAccess, environment) -> mod.registerCommands(dispatcher));
        // These are not called for chat or commands that another mod blocked.
        ServerMessageEvents.CHAT_MESSAGE.register(FabricEvents::onChat);
        ServerMessageEvents.COMMAND_MESSAGE.register(FabricEvents::onCommandMessage);
    }

    // A player's /say and /me come here too, after onCommandMessage. Only
    // plain chat is sent from here, so that a /say reaches the forum once.
    private static void onChat(PlayerChatMessage message, ServerPlayer player, ChatType.Bound params) {
        if (!Vanilla.isChatType(params, ChatType.CHAT, FabricServer.server())) return;

        MinecraftServerEvents.onPlayerChat(player.getUUID().toString(), player.getName().getString(), Vanilla.chatText(message));
    }

    // /say is sent to the forum's chat, from players and the console alike.
    private static void onCommandMessage(PlayerChatMessage message, CommandSourceStack source, ChatType.Bound params) {
        if (!Vanilla.isChatType(params, ChatType.SAY_COMMAND, source.getServer())) return;

        String text = Vanilla.sayText(message).trim();
        if (text.isEmpty()) return;

        String name = source.getEntity() instanceof ServerPlayer player ? player.getName().getString() : "Server";
        MinecraftServerEvents.onBroadcast(name, text);
    }
}
