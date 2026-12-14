package com.radiofreederp.nodebbintegration;

import io.github.miniplaceholders.api.MiniPlaceholders;
import net.kyori.adventure.text.minimessage.MiniMessage;
import net.kyori.adventure.text.minimessage.tag.resolver.TagResolver;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;

/**
 * Global placeholders from MiniPlaceholders. Only touched once the proxy has
 * said that MiniPlaceholders is loaded, so that the plugin runs without it.
 *
 * A placeholder name is a MiniPlaceholders tag without its brackets: the name
 * "velocity_online_players" is the tag {@code <velocity_online_players>}, and
 * "a:b" is the tag {@code <a:b>}, tag "a" with argument "b".
 */
final class MiniPlaceholdersHook {

    private MiniPlaceholdersHook() {}

    static String resolve(String name) {
        TagResolver resolver = MiniPlaceholders.globalPlaceholders();

        String tag = name.split(":", 2)[0];
        if (!resolver.has(tag)) return null;

        return PlainTextComponentSerializer.plainText().serialize(MiniMessage.miniMessage().deserialize("<" + name + ">", resolver));
    }
}
