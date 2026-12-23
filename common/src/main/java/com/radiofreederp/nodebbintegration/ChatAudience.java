package com.radiofreederp.nodebbintegration;

import com.radiofreederp.nodebbintegration.configuration.PluginConfig;

import java.util.Collection;

/**
 * Tells chat for everyone from chat for some players, which
 * must not reach a public forum. Servers don't say why a message is limited,
 * only who gets it, so this compares who gets it with who is online.
 */
public final class ChatAudience {

    private ChatAudience() {}

    /** Whether each online player gets the message. With nobody online that can't be told, so it is false. */
    public static boolean isEveryone(Collection<?> online, Collection<?> recipients) {
        return !online.isEmpty() && recipients.containsAll(online);
    }

    /**
     * Whether a player's chat is sent to the forum: if everyone online gets
     * it, or if the server owner turned Forward Limited Chat on.
     */
    public static boolean forwardsChat(Collection<?> online, Collection<?> recipients) {
        return PluginConfig.instance.getForwardLimitedChat() || isEveryone(online, recipients);
    }
}
