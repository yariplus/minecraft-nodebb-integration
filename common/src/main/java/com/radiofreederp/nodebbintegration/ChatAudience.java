package com.radiofreederp.nodebbintegration;

import com.radiofreederp.nodebbintegration.configuration.PluginConfig;

import java.util.Collection;
import java.util.function.Predicate;

/**
 * Tells chat and broadcasts for everyone from those for some players, which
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

    /**
     * Whether a broadcast is for everyone. One limited to staff reaches
     * everyone too while only staff are online, so someone who isn't staff
     * must get it.
     */
    public static <T> boolean isPublicBroadcast(Collection<? extends T> online, Collection<?> recipients, Predicate<T> isStaff) {
        if (!isEveryone(online, recipients)) return false;

        for (T player : online) {
            if (!isStaff.test(player)) return true;
        }
        return false;
    }
}
