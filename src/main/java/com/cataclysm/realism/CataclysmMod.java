package com.cataclysm.realism;

import com.cataclysm.realism.command.DisasterCommands;
import com.cataclysm.realism.config.CataclysmConfig;
import com.cataclysm.realism.disaster.DisasterDirector;
import com.cataclysm.realism.network.NetworkPayloads;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Main entrypoint for Cataclysm Realism (Minecraft 26.4 Fabric).
 */
public final class CataclysmMod implements ModInitializer {
    public static final String MOD_ID = "cataclysm";
    public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

    private static final DisasterDirector DIRECTOR = new DisasterDirector();

    @Override
    public void onInitialize() {
        CataclysmConfig.load();
        NetworkPayloads.registerServerPayloads();

        CommandRegistrationCallback.EVENT.register((dispatcher, registryAccess, environment) ->
                DisasterCommands.register(dispatcher));

        ServerTickEvents.END_SERVER_TICK.register(DIRECTOR::tick);

        LOGGER.info("Cataclysm Realism initialized (preset={}, autoCycle={}).",
                CataclysmConfig.get().qualityPreset,
                CataclysmConfig.get().autoCycleDisasters);
    }

    public static DisasterDirector getDirector() {
        return DIRECTOR;
    }
}
