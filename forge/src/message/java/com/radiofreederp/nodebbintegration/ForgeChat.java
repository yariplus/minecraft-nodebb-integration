package com.radiofreederp.nodebbintegration;

import net.minecraftforge.event.ServerChatEvent;

/**
 * The text a player typed, from Forge's chat event. Forge for Minecraft
 * 1.18.2 gives it as getMessage; the copy for 1.19 and later is in
 * forge/src/rawtext.
 */
final class ForgeChat {

    private ForgeChat() {
    }

    static String text(ServerChatEvent event) {
        return event.getMessage();
    }
}
