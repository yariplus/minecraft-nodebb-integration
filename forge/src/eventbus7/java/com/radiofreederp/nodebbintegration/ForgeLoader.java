package com.radiofreederp.nodebbintegration;

import net.minecraft.server.MinecraftServer;
import net.minecraftforge.event.CommandEvent;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.event.ServerChatEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.server.ServerStartedEvent;
import net.minecraftforge.event.server.ServerStoppingEvent;
import net.minecraftforge.eventbus.api.listener.Priority;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.forgespi.language.IModInfo;
import net.minecraftforge.server.ServerLifecycleHooks;

import java.util.List;
import java.util.Optional;

/**
 * What differs between Forge for Minecraft 26.x, with EventBus 7, and Forge
 * 47 (Minecraft 1.20.1), with EventBus 6. The copy for 1.20.1 is in
 * forge/src/eventbus6.
 */
final class ForgeLoader {

    private ForgeLoader() {
    }

    static void listen(NodeBBIntegrationForge mod) {
        ServerStartedEvent.BUS.addListener(event -> mod.onServerStarted(event.getServer()));
        ServerStoppingEvent.BUS.addListener(event -> mod.onServerStopping());
        RegisterCommandsEvent.BUS.addListener(mod::onRegisterCommands);
        PlayerEvent.PlayerLoggedInEvent.BUS.addListener(mod::onPlayerJoin);
        PlayerEvent.PlayerLoggedOutEvent.BUS.addListener(mod::onPlayerLeave);
        // Last, so that only chat and commands that go ahead are sent: a
        // cancelled event reaches no later listeners.
        ServerChatEvent.BUS.addListener(Priority.LOWEST, mod::onChat);
        CommandEvent.BUS.addListener(Priority.LOWEST, ForgeCommands::onCommand);
    }

    static List<IModInfo> mods() {
        return ModList.getMods();
    }

    static Optional<String> modVersion(String id) {
        return ModList.getModContainerById(id).map(mod -> mod.getModInfo().getVersion().toString());
    }

    static MinecraftServer server() {
        return ServerLifecycleHooks.getCurrentServer();
    }
}
