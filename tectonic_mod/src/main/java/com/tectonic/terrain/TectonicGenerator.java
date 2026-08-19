package com.tectonic.terrain;

import java.util.Random;

/**
 * Core tectonic terrain generation algorithm.
 * All methods are static and stateless for thread-safe chunk generation.
 */
public class TectonicGenerator {
    
    // World scale: 64 chunks = 1024 blocks across
    public static final int WORLD_SCALE_BLOCKS = 64 * 16;
    
    // Settings (would be configurable in mod)
    public static final int PLATE_COUNT = 3;
    public static final double PLATE_MOVEMENT = 0.6;
    public static final double CONTINENTAL_RATIO = 0.51;
    public static final double OCEAN_DEPTH = -3.15;
    public static final double CONTINENT_HEIGHT = 0.0;
    public static final double COLLISION_FORCE = 100.0;
    public static final double SUBDUCTION_FORCE = 7.0;
    public static final double DIVERGENT_DEPTH = 1.6;
    public static final double VALLEY_SHARPNESS = 10.0;
    public static final double MOUNTAIN_EXPONENT = 0.65;
    public static final double MOUNTAIN_VARIATION = 1000.0;
    public static final double MOUNTAIN_VAR_EXPONENT = 0.5;
    public static final double BOUNDARY_SHARPNESS = 99.51;
    public static final double BOUNDARY_BLUR = 0.99;
    public static final double EROSION_SCALE = 60000.0;
    public static final double EROSION_STRENGTH = 0.38;
    public static final double GULLY_WEIGHT = 2.05;
    public static final int EROSION_OCTAVES = 3;
    public static final double RIDGE_ROUNDING = 5.0;
    public static final double CREASE_ROUNDING = 1.0;
    public static final double EROSION_DETAIL = 10.0;
    public static final double COASTLINE_CUT = 0.37;
    
    private static final PerlinNoise2D BASE_NOISE = new PerlinNoise2D(673306862);
    private static final PerlinNoise2D OVERLAY_NOISE = new PerlinNoise2D(673306864);
    private static final PerlinNoise2D MOUNTAIN_VAR_NOISE = new PerlinNoise2D(673306892);
    private static final PerlinNoise2D TRENCH_NOISE = new PerlinNoise2D(673306882);
    
    /**
     * Integer hash function - deterministic, no floating point.
     */
    public static double hash2(int x, int y, int seed) {
        int h = x * 374761393 + y * 668265263 + seed * 1274126177;
        h = (h ^ (h >>> 13)) * 1274126177;
        h = h ^ (h >>> 16);
        return (h & 0xFFFFFFFFL) / 4294967296.0;
    }
    
    /**
     * Get plate definition for a Voronoi cell (deterministic from cell coords).
     */
    public static Plate getPlateForCell(int cx, int cy, int seed) {
        Plate p = new Plate();
        p.offsetX = hash2(cx, cy, seed) * 0.8 + 0.1;
        p.offsetY = hash2(cx, cy, seed + 1) * 0.8 + 0.1;
        p.radius = 0.3 + hash2(cx, cy, seed + 2) * 0.7;
        p.vx = (hash2(cx, cy, seed + 3) - 0.5) * 2.0 * PLATE_MOVEMENT;
        p.vy = (hash2(cx, cy, seed + 4) - 0.5) * 2.0 * PLATE_MOVEMENT;
        p.isContinental = hash2(cx, cy, seed + 5) < CONTINENTAL_RATIO;
        p.baseHeight = hash2(cx, cy, seed + 6) * 0.2;
        return p;
    }
    
    /**
     * Find nearest plates at a point (checks 3x3 neighborhood).
     */
    public static PlateQuery findNearestPlates(double x, double y, double cellSize, int seed) {
        int cellX = (int)Math.floor(x / cellSize);
        int cellY = (int)Math.floor(y / cellSize);
        
        double min1D = Double.MAX_VALUE;
        Plate min1Plate = null;
        double min1Px = 0, min1Py = 0;
        
        double min2D = Double.MAX_VALUE;
        Plate min2Plate = null;
        
        for (int dy = -1; dy <= 1; dy++) {
            for (int dx = -1; dx <= 1; dx++) {
                int cx = cellX + dx;
                int cy = cellY + dy;
                Plate plate = getPlateForCell(cx, cy, seed);
                double px = (cx + plate.offsetX) * cellSize;
                double py = (cy + plate.offsetY) * cellSize;
                double dist = Math.hypot(x - px, y - py) / plate.radius;
                
                if (dist < min1D) {
                    min2D = min1D; min2Plate = min1Plate;
                    min1D = dist; min1Plate = plate; min1Px = px; min1Py = py;
                } else if (dist < min2D) {
                    min2D = dist; min2Plate = plate;
                }
            }
        }
        
        return new PlateQuery(min1Plate, min1Px, min1Py, min1D, min2Plate, min2D);
    }
    
    /**
     * Main height calculation for a single block position.
     */
    public static double computeHeight(double px, double py, int seed) {
        double cellSize = (1.0 / Math.sqrt(PLATE_COUNT)) * ((double)WORLD_SCALE_BLOCKS / 64.0);
        
        // Domain warp for organic boundaries
        double wx = px + BASE_NOISE.noise(px * 14.8, py * 14.8) * 0.05;
        double wy = py + BASE_NOISE.noise(px * 14.8 + 50, py * 14.8 + 50) * 0.05;
        
        // Find plates
        PlateQuery nq = findNearestPlates(wx, wy, cellSize, seed);
        Plate p1 = nq.p1;
        Plate p2 = nq.p2;
        
        // Base height
        double h1Base = p1.isContinental ? CONTINENT_HEIGHT : OCEAN_DEPTH;
        double h2Base = (p2 != null) ? (p2.isContinental ? CONTINENT_HEIGHT : OCEAN_DEPTH) : h1Base;
        double h = h1Base + p1.baseHeight;
        
        // Convergence using local boundary normal
        double localNx = px - nq.px1;
        double localNy = py - nq.py1;
        double len = Math.hypot(localNx, localNy);
        if (len > 1e-10) { localNx /= len; localNy /= len; }
        
        double relVx = p1.vx - (p2 != null ? p2.vx : 0);
        double relVy = p1.vy - (p2 != null ? p2.vy : 0);
        double convergence = relVx * localNx + relVy * localNy;
        
        // Boundary influence
        double boundaryDist = nq.d2 - nq.d1;
        double heightDiff = Math.abs(h1Base - h2Base);
        double maxDiff = Math.abs(CONTINENT_HEIGHT - OCEAN_DEPTH) + 0.01;
        double similarity = 1.0 - Math.min(1.0, heightDiff / maxDiff);
        
        double rawBump = 0;
        if (convergence < 0) {
            double boundaryInfluence = Math.exp(-boundaryDist * BOUNDARY_SHARPNESS * 0.1);
            if (similarity > 0.7) {
                rawBump = -convergence * COLLISION_FORCE * 0.1 * boundaryInfluence;
            } else {
                rawBump = -convergence * SUBDUCTION_FORCE * 0.1 * boundaryInfluence;
                double asymmetric = -convergence * (1 - similarity) * SUBDUCTION_FORCE * 0.05 * boundaryInfluence;
                if (h1Base > h2Base) rawBump += asymmetric;
                else rawBump -= asymmetric;
            }
        }
        
        // Divergent trench
        if (convergence > 0 && p2 != null) {
            double boundaryInfluence = Math.exp(-boundaryDist * BOUNDARY_SHARPNESS * 0.1);
            h -= convergence * DIVERGENT_DEPTH * 0.5 * boundaryInfluence * VALLEY_SHARPNESS;
        }
        
        h += rawBump;
        
        // Mountain exponent
        if (rawBump != 0) {
            double maxBump = COLLISION_FORCE * 0.1;
            double sign = rawBump >= 0 ? 1 : -1;
            double expBump = Math.pow(Math.abs(rawBump) / maxBump, MOUNTAIN_EXPONENT) * maxBump * sign;
            h = h - rawBump + expBump;
        }
        
        // Mountain variation (carving)
        double heightAboveSea = Math.max(0, h);
        if (heightAboveSea > 0 && MOUNTAIN_VARIATION > 0) {
            double varNoise = MOUNTAIN_VAR_NOISE.fbm(px * 3.0, py * 3.0, 4, 2.0, 0.5);
            double tipFactor = Math.pow(heightAboveSea / (COLLISION_FORCE * 0.1), MOUNTAIN_VAR_EXPONENT);
            h -= Math.abs(varNoise) * heightAboveSea * MOUNTAIN_VARIATION * tipFactor * 0.001;
        }
        
        // Base noise
        h += BASE_NOISE.noise(px * 4.3, py * 4.3) * 1.15;
        h += OVERLAY_NOISE.fbm(px * 2.0, py * 2.0, 6, 2.0, 0.9) * 0.37;
        
        // Trench noise at divergent boundaries
        if (convergence > 0) {
            double trenchNoise = TRENCH_NOISE.fbm(px * 20.0, py * 20.0, 3, 2.0, 0.5);
            h += trenchNoise * 1000.0 * convergence * 0.001;
        }
        
        // Coastline cutting
        double waterLevel = 0.0;
        double upperBound = waterLevel + 0.88;
        double lowerBound = waterLevel - 0.1;
        if (h > upperBound && h < upperBound + 0.1) {
            double t = (h - upperBound) / 0.1;
            h -= COASTLINE_CUT * (1 - t);
        } else if (h < lowerBound && h > lowerBound - 0.1) {
            double t = (lowerBound - h) / 0.1;
            h += COASTLINE_CUT * (1 - t);
        }
        
        return h;
    }
    
    /**
     * Apply RuneVision erosion filter.
     */
    public static double applyErosion(double x, double y, double h, double slopeX, double slopeY, int seed) {
        double baseFreq = 1.0 / (EROSION_SCALE * 0.00015);
        double fadeTarget = Math.max(-1.0, Math.min(1.0, h * 2.0));
        double currentFadeTarget = fadeTarget;
        double slopeLen = Math.max(Math.hypot(slopeX, slopeY), 1e-10);
        
        double roundingForInput = (CREASE_ROUNDING + (RIDGE_ROUNDING - CREASE_ROUNDING) * clamp01(fadeTarget + 0.5)) * 0.1;
        double combiMask = easeOut(smoothStart(slopeLen * 1.25, roundingForInput * 1.25));
        
        double gullySlopeX = slopeX;
        double gullySlopeY = slopeY;
        double outH = h;
        double currentStrength = EROSION_STRENGTH;
        double currentFreq = baseFreq;
        double roundingMult = 1.0;
        
        for (int i = 0; i < EROSION_OCTAVES; i++) {
            double[] normDir = safeNormalize(gullySlopeX, gullySlopeY);
            double[] ph = phacelleNoise(x * currentFreq, y * currentFreq, normDir[0], normDir[1], 0.7, 0.25, 0.5, seed + i);
            
            double sloping = Math.abs(ph[1]);
            double signY = ph[1] >= 0 ? 1 : -1;
            
            gullySlopeX += signY * ph[2] * (-currentFreq) * currentStrength * GULLY_WEIGHT;
            gullySlopeY += signY * ph[3] * (-currentFreq) * currentStrength * GULLY_WEIGHT;
            
            double gulliesX = ph[0];
            double fadedX = currentFadeTarget + (gulliesX * GULLY_WEIGHT - currentFadeTarget) * combiMask;
            
            outH += fadedX * currentStrength;
            currentFadeTarget = fadedX;
            
            double roundingOct = (CREASE_ROUNDING + (RIDGE_ROUNDING - CREASE_ROUNDING) * clamp01(ph[0] + 0.5)) * roundingMult;
            double newMask = easeOut(smoothStart(sloping * 1.25, roundingOct * 1.25));
            combiMask = powInv(combiMask, EROSION_DETAIL) * newMask;
            
            currentStrength *= 0.31;
            currentFreq *= 2.0 * 0.5;
            roundingMult *= 2.0;
        }
        
        return outH;
    }
    
    private static double[] phacelleNoise(double px, double py, double normDirX, double normDirY, 
                                           double freq, double offset, double normalization, int seed) {
        final double TAU = 6.28318530717959;
        double sideDirX = normDirY * freq * TAU;
        double sideDirY = -normDirX * freq * TAU;
        offset *= TAU;
        
        int pIntX = (int)Math.floor(px);
        int pIntY = (int)Math.floor(py);
        double pFracX = px - pIntX;
        double pFracY = py - pIntY;
        
        double phaseDirX = 0, phaseDirY = 0, weightSum = 0;
        
        for (int i = -1; i <= 2; i++) {
            for (int j = -1; j <= 2; j++) {
                int gridPointX = pIntX + i;
                int gridPointY = pIntY + j;
                
                double h1 = hash2(gridPointX, gridPointY, seed);
                double h2 = hash2(gridPointX, gridPointY, seed + 100);
                double rndX = h1 - 0.5;
                double rndY = h2 - 0.5;
                
                double vfcX = pFracX - i - rndX;
                double vfcY = pFracY - j - rndY;
                double sqrDist = vfcX * vfcX + vfcY * vfcY;
                double weight = Math.max(0.0, Math.exp(-sqrDist * 2.0) - 0.01111);
                weightSum += weight;
                
                double waveInput = vfcX * sideDirX + vfcY * sideDirY + offset;
                phaseDirX += Math.cos(waveInput) * weight;
                phaseDirY += Math.sin(waveInput) * weight;
            }
        }
        
        double wSafe = weightSum > 0 ? weightSum : 1;
        double intX = phaseDirX / wSafe;
        double intY = phaseDirY / wSafe;
        double magnitude = Math.max(1.0 - normalization, Math.sqrt(intX * intX + intY * intY));
        
        return new double[]{intX / magnitude, intY / magnitude, sideDirX, sideDirY};
    }
    
    private static double[] safeNormalize(double x, double y) {
        double len = Math.hypot(x, y);
        return len > 1e-10 ? new double[]{x / len, y / len} : new double[]{1.0, 0.0};
    }
    
    private static double clamp01(double v) { return Math.max(0, Math.min(1, v)); }
    private static double powInv(double t, double power) { return 1.0 - Math.pow(1.0 - clamp01(t), power); }
    private static double easeOut(double t) { double v = 1.0 - clamp01(t); return 1.0 - v * v; }
    private static double smoothStart(double t, double s) {
        if (t >= s) return t - 0.5 * s;
        return 0.5 * t * t / s;
    }
    
    // Helper classes
    public static class Plate {
        public double offsetX, offsetY, radius, vx, vy, baseHeight;
        public boolean isContinental;
    }
    
    public static class PlateQuery {
        public Plate p1, p2;
        public double px1, py1, d1, d2;
        
        public PlateQuery(Plate p1, double px1, double py1, double d1, Plate p2, double d2) {
            this.p1 = p1; this.px1 = px1; this.py1 = py1; this.d1 = d1;
            this.p2 = p2; this.d2 = d2;
        }
    }
}
