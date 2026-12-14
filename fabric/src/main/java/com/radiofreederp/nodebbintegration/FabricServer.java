package com.radiofreederp.nodebbintegration;

import net.fabricmc.loader.api.FabricLoader;
import net.fabricmc.loader.api.ModContainer;
import net.fabricmc.loader.api.metadata.ModMetadata;
import net.minecraft.server.MinecraftServer;
import org.json.JSONException;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.List;

public class FabricServer extends VanillaServer {

    // Fabric has no global for the running server, so it is kept from startup to shutdown.
    private static volatile MinecraftServer server;

    public FabricServer(NodeBBIntegrationPlugin plugin) {
        super(plugin);
    }

    static MinecraftServer server() {
        return server;
    }

    static void setServer(MinecraftServer running) {
        server = running;
    }

    @Override
    protected MinecraftServer runningServer() {
        return server();
    }

    @Override
    public List<JSONObject> getModList() {
        List<JSONObject> mods = new ArrayList<>();

        for (ModContainer mod : FabricLoader.getInstance().getAllMods()) {
            // Mods inside other mods are listed as part of the mod they came in.
            if (mod.getContainingMod().isPresent()) continue;

            // Fabric API's forty or so modules are listed as Fabric API, even
            // where they are loaded on their own. Java is not a mod.
            ModMetadata meta = mod.getMetadata();
            if (meta.containsCustomValue("fabric-api:module-lifecycle") || meta.getId().equals("java")) continue;

            JSONObject modObj = new JSONObject();

            try {
                modObj.put("name", meta.getName());
                modObj.put("version", meta.getVersion().getFriendlyString());
                mods.add(modObj);
            } catch (JSONException e) {
                e.printStackTrace();
            }
        }

        return mods;
    }

    private static String modVersion(String id) {
        return FabricLoader.getInstance().getModContainer(id).map(mod -> mod.getMetadata().getVersion().getFriendlyString()).orElse("");
    }

    @Override
    public String getVersion() {
        MinecraftServer server = server();
        return modVersion("fabricloader") + " (MC: " + (server == null ? modVersion("minecraft") : server.getServerVersion()) + ")";
    }

    @Override
    public String getServerName() {
        // Servers no longer have a name of their own, the forum uses the one set in its admin page.
        return "Fabric";
    }
}
