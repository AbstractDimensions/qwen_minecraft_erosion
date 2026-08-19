package com.runevision.erosion;

import net.fabricmc.api.ModInitializer;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class RuneVisionErosionMod implements ModInitializer {
    public static final Logger LOGGER = LoggerFactory.getLogger("runevision-erosion");
    
    public static final String MOD_ID = "runevision-erosion";
    
    // Erosion parameters - can be configured via config file in future
    public static float erosionScale = 0.15f;
    public static float erosionStrength = 0.22f;
    public static float erosionGullyWeight = 0.5f;
    public static float erosionDetail = 1.5f;
    public static float ridgeRounding = 0.1f;
    public static float creaseRounding = 0.0f;
    public static float roundingMultiplier = 0.1f;
    public static float roundingOctaveMultiplier = 2.0f;
    public static float onsetInitial = 1.25f;
    public static float onsetOctave = 1.25f;
    public static float onsetRidgeInitial = 2.8f;
    public static float onsetRidgeOctave = 1.5f;
    public static float assumedSlopeValue = 0.7f;
    public static float assumedSlopeOverride = 1.0f;
    public static float erosionCellScale = 0.7f;
    public static float erosionNormalization = 0.5f;
    public static int erosionOctaves = 5;
    public static float erosionLacunarity = 2.0f;
    public static float erosionGain = 0.5f;
    
    @Override
    public void onInitialize() {
        LOGGER.info("RuneVision Erosion initialized!");
        LOGGER.info("Creating natural-looking valleys using Phacelle Noise-based erosion");
        LOGGER.info("Based on work by Rune Skovbo Johansen: https://blog.runevision.com/2026/03/fast-and-gorgeous-erosion-filter.html");
    }
}
