package com.radiofreederp.nodebbintegration.mixin;

import com.mojang.brigadier.CommandDispatcher;
import com.radiofreederp.nodebbintegration.FabricChat;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Every command from players and the console, for Minecraft 1.18.2, before
 * it runs. /say is sent to the forum's chat.
 */
@Mixin(Commands.class)
public abstract class CommandMixin {

    @Shadow
    @Final
    private CommandDispatcher<CommandSourceStack> dispatcher;

    @Inject(method = "performCommand", at = @At("HEAD"))
    private void nodebbintegration$onCommand(CommandSourceStack source, String command, CallbackInfoReturnable<Integer> info) {
        FabricChat.command(dispatcher, source, command);
    }
}
