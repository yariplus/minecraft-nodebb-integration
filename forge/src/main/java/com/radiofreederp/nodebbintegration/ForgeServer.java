package com.radiofreederp.nodebbintegration;

import net.minecraftforge.fml.ModList;
import net.minecraftforge.forgespi.language.IModInfo;
import net.minecraftforge.server.ServerLifecycleHooks;
import net.minecraft.server.MinecraftServer;
import org.json.JSONException;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.List;

public class ForgeServer extends VanillaServer {

    public ForgeServer(NodeBBIntegrationPlugin plugin) {
        super(plugin);
    }

    static MinecraftServer server() {
        return ServerLifecycleHooks.getCurrentServer();
    }

    @Override
    protected MinecraftServer runningServer() {
        return server();
    }

    @Override
    public List<JSONObject> getModList() {
        List<JSONObject> mods = new ArrayList<>();

        for (IModInfo mod : ModList.get().getMods()) {
            JSONObject modObj = new JSONObject();

            try {
                modObj.put("name", mod.getDisplayName());
                modObj.put("version", mod.getVersion().toString());
                mods.add(modObj);
            } catch (JSONException e) {
                e.printStackTrace();
            }
        }

        return mods;
    }

    private static String modVersion(String id) {
        return ModList.get().getModContainerById(id).map(mod -> mod.getModInfo().getVersion().toString()).orElse("");
    }

    @Override
    public String getVersion() {
        MinecraftServer server = server();
        return modVersion("forge") + " (MC: " + (server == null ? modVersion("minecraft") : server.getServerVersion()) + ")";
    }

    @Override
    public String getServerName() {
        // Servers no longer have a name of their own, the forum uses the one set in its admin page.
        return "Forge";
    }
}
