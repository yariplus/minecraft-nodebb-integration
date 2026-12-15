package com.radiofreederp.nodebbintegration;

import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.CommandEvent;
import net.minecraftforge.event.ServerChatEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.forgespi.language.IModInfo;

import java.util.List;
import java.util.Optional;

/**
 * What differs between Forge 47 (Minecraft 1.20.1), with its EventBus 6,
 * and Forge for Minecraft 26.x, with EventBus 7. The copy for 26.x is in
 * forge/src/eventbus7.
 */
final class ForgeLoader {

    private ForgeLoader() {
    }

    static void listen(NodeBBIntegrationForge mod) {
        MinecraftForge.EVENT_BUS.addListener(mod::onServerStarted);
        MinecraftForge.EVENT_BUS.addListener(mod::onServerStopping);
        MinecraftForge.EVENT_BUS.addListener(mod::onRegisterCommands);
        MinecraftForge.EVENT_BUS.addListener(mod::onPlayerJoin);
        MinecraftForge.EVENT_BUS.addListener(mod::onPlayerLeave);
        // Last, and not if cancelled, so that only chat and commands that go ahead are sent.
        MinecraftForge.EVENT_BUS.addListener(EventPriority.LOWEST, false, ServerChatEvent.class, mod::onChat);
        MinecraftForge.EVENT_BUS.addListener(EventPriority.LOWEST, false, CommandEvent.class, ForgeCommands::onCommand);
    }

    static List<IModInfo> mods() {
        return ModList.get().getMods();
    }

    static Optional<String> modVersion(String id) {
        return ModList.get().getModContainerById(id).map(mod -> mod.getModInfo().getVersion().toString());
    }
}
