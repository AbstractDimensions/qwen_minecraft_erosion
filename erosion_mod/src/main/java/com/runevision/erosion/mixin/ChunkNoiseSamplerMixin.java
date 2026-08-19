package com.runevision.erosion.mixin;

import com.runevision.erosion.RuneVisionErosion;
import net.minecraft.world.gen.chunk.ChunkNoiseSampler;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(ChunkNoiseSampler.class)
public class ChunkNoiseSamplerMixin {
    
    @Inject(method = "sample(DDD)Ljava/lang/Double;", at = @At("RETURN"), cancellable = true)
    private void applyErosion(double x, double y, double z, CallbackInfoReturnable<Double> cir) {
        Double originalValue = cir.getReturnValue();
        if (originalValue == null) return;
        
        double erodedValue = RuneVisionErosion.applyErosionFilter(x, z, y, originalValue);
        
        // Only apply erosion if it produces significant changes
        if (Math.abs(erodedValue - originalValue) > 0.001) {
            cir.setReturnValue(erodedValue);
        }
    }
}
