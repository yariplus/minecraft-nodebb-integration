package com.radiofreederp.nodebbintegration;

import net.minecraft.server.MinecraftServer;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.CommandEvent;
import net.minecraftforge.event.ServerChatEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.fml.event.server.FMLServerStartedEvent;
import net.minecraftforge.fml.event.server.FMLServerStoppingEvent;
import net.minecraftforge.fml.server.ServerLifecycleHooks;
import net.minecraftforge.forgespi.language.IModInfo;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * What differs in Forge 36 (Minecraft 1.16.5), with EventBus 4, whose server
 * events are FML's. The copy for Forge 40 to 47 is in forge/src/eventbus6,
 * and for 26.x in forge/src/eventbus7.
 */
final class ForgeLoader {

    private ForgeLoader() {
    }

    static void listen(NodeBBIntegrationForge mod) {
        MinecraftForge.EVENT_BUS.addListener((FMLServerStartedEvent event) -> mod.onServerStarted(event.getServer()));
        MinecraftForge.EVENT_BUS.addListener((FMLServerStoppingEvent event) -> mod.onServerStopping());
        MinecraftForge.EVENT_BUS.addListener(mod::onRegisterCommands);
        MinecraftForge.EVENT_BUS.addListener(mod::onPlayerJoin);
        MinecraftForge.EVENT_BUS.addListener(mod::onPlayerLeave);
        // Last, and not if cancelled, so that only chat and commands that go ahead are sent.
        MinecraftForge.EVENT_BUS.addListener(EventPriority.LOWEST, false, ServerChatEvent.class, mod::onChat);
        MinecraftForge.EVENT_BUS.addListener(EventPriority.LOWEST, false, CommandEvent.class, ForgeCommands::onCommand);
    }

    static List<IModInfo> mods() {
        return new ArrayList<>(ModList.get().getMods());
    }

    static Optional<String> modVersion(String id) {
        return ModList.get().getModContainerById(id).map(mod -> mod.getModInfo().getVersion().toString());
    }

    static MinecraftServer server() {
        return ServerLifecycleHooks.getCurrentServer();
    }
}
