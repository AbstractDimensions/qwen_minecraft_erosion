package com.runevision.erosion;

import net.minecraft.util.math.MathHelper;
import java.util.Random;

/**
 * Core erosion filter implementation based on Rune Skovbo Johansen's shader.
 * Implements Phacelle Noise-based erosion with stacked faded gullies.
 * 
 * Based on: https://blog.runevision.com/2026/03/fast-and-gorgeous-erosion-filter.html
 */
public class RuneVisionErosion {
    
    private static final float TAU = 6.28318530717959f;
    
    // Erosion parameters - can be configured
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
    
    /**
     * Hash function for Phacelle Noise
     */
    private static float hash(int x, int y) {
        int h = x * 374761393 + y * 668265263;
        h = (h ^ (h >> 13)) * 1274126177;
        // Ensure positive result and scale to [0, 1) using bitwise operations
        // This replaces MathHelper.positiveModulo which was removed in newer MC versions
        int positive = h & 0x7FFFFFFF;
        return (float) positive / (float) 0x7FFFFFFF;
    }
    
    /**
     * Hash function returning vec2 equivalent
     */
    private static float[] hash2(int x, int y) {
        float h1 = hash(x, y);
        float h2 = hash(x + 1000, y + 1000);
        return new float[]{h1, h2};
    }
    
    /**
     * Phacelle Noise function
     * Produces a stripe pattern aligned with the input direction
     * 
     * @param p Input point (x, y)
     * @param normDir Normalized direction vector
     * @param freq Frequency of stripes within each cell
     * @param offset Phase offset (0-1)
     * @param normalization Degree of normalization (0-1)
     * @return vec4(interpolated.x, interpolated.y, sideDir.x, sideDir.y)
     */
    private static float[] phacelleNoise(float px, float py, float normDirX, float normDirY, 
                                          float freq, float offset, float normalization) {
        // Get orthogonal direction with magnitude proportional to frequency
        float sideDirX = -normDirY * freq * TAU;
        float sideDirY = normDirX * freq * TAU;
        offset *= TAU;
        
        // Integer and fractional parts
        int pIntX = MathHelper.floor(px);
        int pIntY = MathHelper.floor(py);
        float pFracX = px - pIntX;
        float pFracY = py - pIntY;
        
        float phaseDirX = 0.0f;
        float phaseDirY = 0.0f;
        float weightSum = 0.0f;
        
        // Iterate over 4x4 cells
        for (int i = -1; i <= 2; i++) {
            for (int j = -1; j <= 2; j++) {
                int gridOffsetX = i;
                int gridOffsetY = j;
                
                // Grid point with random offset
                float[] randomOffset = hash2(pIntX + gridOffsetX, pIntY + gridOffsetY);
                float randomX = (randomOffset[0] - 0.5f);
                float randomY = (randomOffset[1] - 0.5f);
                
                // Vector from cell point
                float vectorX = pFracX - gridOffsetX - randomX;
                float vectorY = pFracY - gridOffsetY - randomY;
                
                // Bell-shaped weight
                float sqrDist = vectorX * vectorX + vectorY * vectorY;
                float weight = (float)Math.exp(-sqrDist * 2.0);
                weight = Math.max(0.0f, weight - 0.01111f);
                
                weightSum += weight;
                
                // Wave input
                float waveInput = vectorX * sideDirX + vectorY * sideDirY + offset;
                
                // Add cosine and sine contributions
                phaseDirX += MathHelper.cos(waveInput) * weight;
                phaseDirY += MathHelper.sin(waveInput) * weight;
            }
        }
        
        // Normalize
        float interpolatedX = phaseDirX / weightSum;
        float interpolatedY = phaseDirY / weightSum;
        float magnitude = MathHelper.sqrt(interpolatedX * interpolatedX + interpolatedY * interpolatedY);
        
        // Apply normalization threshold
        magnitude = Math.max(1.0f - normalization, magnitude);
        
        return new float[]{
            interpolatedX / magnitude,
            interpolatedY / magnitude,
            sideDirX,
            sideDirY
        };
    }
    
    /**
     * Safe normalize for 2D vectors
     */
    private static float[] safeNormalize(float x, float y) {
        float length = MathHelper.sqrt(x * x + y * y);
        if (length > 1e-10f) {
            return new float[]{x / length, y / length};
        }
        return new float[]{x, y};
    }
    
    /**
     * Clamp value between 0 and 1
     */
    private static float clamp01(float t) {
        return MathHelper.clamp(t, 0.0f, 1.0f);
    }
    
    /**
     * Ease out function
     */
    private static float easeOut(float t) {
        float v = 1.0f - clamp01(t);
        return 1.0f - v * v;
    }
    
    /**
     * Smooth start function
     */
    private static float smoothStart(float t, float smoothing) {
        if (t >= smoothing) {
            return t - 0.5f * smoothing;
        }
        return 0.5f * t * t / smoothing;
    }
    
    /**
     * Power inverse function
     */
    private static float powInv(float t, float power) {
        float clamped = clamp01(t);
        return 1.0f - (float)Math.pow(1.0f - clamped, power);
    }
    
    /**
     * Main erosion filter function
     * 
     * @param px X coordinate in world space
     * @param pz Z coordinate in world space  
     * @param originalHeight Original noise height value
     * @return Eroded height value
     */
    public static double applyErosionFilter(double px, double pz, double py, double originalHeight) {
        // Scale coordinates for erosion
        float scale = erosionScale;
        float strength = erosionStrength * scale;
        
        // Calculate slope from original noise (approximate using finite differences)
        float sampleDist = 0.5f;
        float heightRight = getBaseNoise(px + sampleDist, pz, py);
        float heightLeft = getBaseNoise(px - sampleDist, pz, py);
        float heightUp = getBaseNoise(px, pz + sampleDist, py);
        float heightDown = getBaseNoise(px, pz - sampleDist, py);
        
        float slopeX = (heightRight - heightLeft) / (2.0f * sampleDist);
        float slopeZ = (heightUp - heightDown) / (2.0f * sampleDist);
        float slopeLength = MathHelper.sqrt(slopeX * slopeX + slopeZ * slopeZ);
        
        // Fade target based on altitude
        float fadeTarget = MathHelper.clamp((float)originalHeight / 0.6f, -1.0f, 1.0f);
        
        // Initialize variables
        float freq = 1.0f / (scale * erosionCellScale);
        float magnitude = 0.0f;
        float roundingMult = roundingMultiplier;
        
        float roundingForInput = MathHelper.lerp(clamp01(fadeTarget + 0.5f), creaseRounding, ridgeRounding) * roundingMultiplier;
        float combiMask = easeOut(smoothStart(slopeLength * onsetInitial, roundingForInput * onsetInitial));
        
        // Ridge map variables
        float ridgeMapCombiMask = easeOut(slopeLength * onsetRidgeInitial);
        float ridgeMapFadeTarget = fadeTarget;
        
        // Gully slope with assumed slope override
        float gullySlopeX = MathHelper.lerp(assumedSlopeOverride, slopeX, assumedSlopeValue / Math.max(slopeLength, 1e-10f));
        float gullySlopeZ = MathHelper.lerp(assumedSlopeOverride, slopeZ, assumedSlopeValue / Math.max(slopeLength, 1e-10f));
        
        float heightAccum = 0.0f;
        float currentFadeTarget = fadeTarget;
        
        // Process octaves
        for (int i = 0; i < erosionOctaves; i++) {
            // Normalize gully slope
            float[] normalizedGullySlope = safeNormalize(gullySlopeX, gullySlopeZ);
            
            // Get Phacelle noise
            float[] phacelle = phacelleNoise(
                (float)(px * freq), 
                (float)(pz * freq), 
                normalizedGullySlope[0], 
                normalizedGullySlope[1], 
                erosionCellScale, 
                0.25f, 
                erosionNormalization
            );
            
            // Adjust derivatives
            phacelle[2] *= -freq;
            phacelle[3] *= -freq;
            
            float sloping = Math.abs(phacelle[1]);
            
            // Update gully slope for next octave
            float signY = Math.signum(phacelle[1]);
            gullySlopeX += signY * phacelle[2] * strength * erosionGullyWeight;
            gullySlopeZ += signY * phacelle[3] * strength * erosionGullyWeight;
            
            // Create gully contribution
            float gullyHeight = phacelle[0];
            float gullySlopeDeltaX = phacelle[1] * phacelle[2];
            float gullySlopeDeltaZ = phacelle[1] * phacelle[3];
            
            // Fade gullies
            float fadedHeight = MathHelper.lerp(combiMask, currentFadeTarget, gullyHeight * erosionGullyWeight);
            float fadedSlopeX = gullySlopeDeltaX * combiMask * erosionGullyWeight;
            float fadedSlopeZ = gullySlopeDeltaZ * combiMask * erosionGullyWeight;
            
            // Apply to height
            heightAccum += (fadedHeight - currentFadeTarget) * strength;
            currentFadeTarget = fadedHeight;
            magnitude += strength;
            
            // Update mask for next octave
            float roundingForOctave = MathHelper.lerp(clamp01(phacelle[0] + 0.5f), creaseRounding, ridgeRounding) * roundingMult;
            float newMask = easeOut(smoothStart(sloping * onsetOctave, roundingForOctave * onsetOctave));
            combiMask = powInv(combiMask, erosionDetail) * newMask;
            
            // Update ridge map
            ridgeMapFadeTarget = MathHelper.lerp(ridgeMapCombiMask, ridgeMapFadeTarget, gullyHeight);
            float newRidgeMapMask = easeOut(sloping * onsetRidgeOctave);
            ridgeMapCombiMask *= newRidgeMapMask;
            
            // Prepare next octave
            strength *= erosionGain;
            freq *= erosionLacunarity;
            roundingMult *= roundingOctaveMultiplier;
        }
        
        // Calculate ridge map value
        float ridgeMap = ridgeMapFadeTarget * (1.0f - ridgeMapCombiMask);
        
        // Apply height offset based on terrain height offset parameter
        float offset = -0.65f * magnitude; // TERRAIN_HEIGHT_OFFSET.x = -0.65
        
        return originalHeight + heightAccum + offset;
    }
    
    /**
     * Get base noise value (simplified approximation)
     * In actual implementation, this would sample the vanilla noise
     */
    private static float getBaseNoise(double x, double z, double y) {
        // Simplified FBM noise for slope calculation
        float value = 0.0f;
        float freq = 0.05f;
        float amp = 1.0f;
        
        for (int i = 0; i < 3; i++) {
            value += simplexNoise((float)(x * freq), (float)(z * freq)) * amp;
            freq *= 2.0f;
            amp *= 0.5f;
        }
        
        return value * 0.125f;
    }
    
    /**
     * Simple 2D simplex noise approximation
     */
    private static float simplexNoise(float x, float y) {
        // Simple hash-based noise
        int ix = MathHelper.floor(x);
        int iy = MathHelper.floor(y);
        float fx = x - ix;
        float fy = y - iy;
        
        float n00 = hash(ix, iy);
        float n10 = hash(ix + 1, iy);
        float n01 = hash(ix, iy + 1);
        float n11 = hash(ix + 1, iy + 1);
        
        float u = fx * fx * (3.0f - 2.0f * fx);
        float v = fy * fy * (3.0f - 2.0f * fy);
        
        return MathHelper.lerp(v, 
            MathHelper.lerp(u, n00, n10),
            MathHelper.lerp(u, n01, n11));
    }
}
