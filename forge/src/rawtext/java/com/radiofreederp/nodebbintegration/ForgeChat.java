package com.radiofreederp.nodebbintegration;

import net.minecraftforge.event.ServerChatEvent;

/**
 * The text a player typed, from Forge's chat event. Forge for Minecraft
 * 1.19 and later gives it as getRawText; the copy for 1.18.2 is in
 * forge/src/message.
 */
final class ForgeChat {

    private ForgeChat() {
    }

    static String text(ServerChatEvent event) {
        return event.getRawText();
    }
}
