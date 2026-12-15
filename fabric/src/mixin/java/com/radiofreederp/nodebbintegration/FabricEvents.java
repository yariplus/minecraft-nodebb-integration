package com.radiofreederp.nodebbintegration;

import net.fabricmc.fabric.api.command.v1.CommandRegistrationCallback;

/**
 * Commands, chat and /say for Minecraft 1.18.2, whose Fabric API has no chat
 * events: chat and /say come from the mixins in the mixin package, through
 * FabricChat. The copy
 * for 1.19 and later is in fabric/src/message.
 */
final class FabricEvents {

    private FabricEvents() {
    }

    static void listen(NodeBBIntegrationFabric mod) {
        CommandRegistrationCallback.EVENT.register((dispatcher, dedicated) -> mod.registerCommands(dispatcher));
    }

}
