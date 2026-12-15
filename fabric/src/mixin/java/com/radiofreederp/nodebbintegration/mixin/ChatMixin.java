package com.radiofreederp.nodebbintegration.mixin;

import com.radiofreederp.nodebbintegration.FabricChat;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.ServerGamePacketListenerImpl;
import net.minecraft.server.network.TextFilter;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Plain chat, for Minecraft 1.18.2. Called where the game sends a chat
 * message to every player, so not for commands or chat that another mod
 * stopped first.
 */
@Mixin(ServerGamePacketListenerImpl.class)
public abstract class ChatMixin {

    @Shadow
    public ServerPlayer player;

    @Inject(method = "handleChat(Lnet/minecraft/server/network/TextFilter$FilteredText;)V",
        at = @At(value = "INVOKE", target = "Lnet/minecraft/server/players/PlayerList;broadcastMessage(Lnet/minecraft/network/chat/Component;Ljava/util/function/Function;Lnet/minecraft/network/chat/ChatType;Ljava/util/UUID;)V"))
    private void nodebbintegration$onChat(TextFilter.FilteredText text, CallbackInfo info) {
        FabricChat.chat(player, text.getRaw());
    }
}
