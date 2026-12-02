package com.example.examplemod.mixin;

import com.example.examplemod.WeatherTimeConfig;
import net.minecraft.world.biome.Biome;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Biome.class)
public class BiomeMixin {
    @Inject(method = "getPrecipitation", at = @At("HEAD"), cancellable = true)
    private void onGetPrecipitation(CallbackInfoReturnable<Biome.RainType> cir) {
        switch (WeatherTimeConfig.currentWeather) {
            case CLEAR:
                cir.setReturnValue(Biome.RainType.NONE);
                break;
            case RAIN:
            case THUNDER:
                cir.setReturnValue(Biome.RainType.RAIN);
                break;
            case SNOW:
                cir.setReturnValue(Biome.RainType.SNOW);
                break;
            default:
                break;
        }
    }
}

