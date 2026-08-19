package com.tectonic.terrain;

import net.fabricmc.api.ModInitializer;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class TectonicTerrainMod implements ModInitializer {
    public static final String MOD_ID = "tectonic-terrain";
    public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

    @Override
    public void onInitialize() {
        LOGGER.info("Tectonic Terrain v1.0.3 initialized!");
        LOGGER.info("Creating natural-looking terrain using tectonic plates and RuneVision erosion");
        
        // Register custom chunk generator
        // Implementation in TectonicChunkGenerator
    }
}
