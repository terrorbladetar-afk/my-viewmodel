package com.example.examplemod.mixin;

import com.example.examplemod.WeatherTimeConfig;
import net.minecraft.client.renderer.WorldRenderer;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.biome.Biome;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin(WorldRenderer.class)
public class WorldRendererMixin {
    @Redirect(method = "renderSnowAndRain", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/biome/Biome;getTemperature(Lnet/minecraft/util/math/BlockPos;)F"))
    private float redirectTemperature(Biome biome, BlockPos pos) {
        if (WeatherTimeConfig.currentWeather == WeatherTimeConfig.WeatherMode.SNOW) {
            return 0.0F;
        } else if (WeatherTimeConfig.currentWeather == WeatherTimeConfig.WeatherMode.RAIN
                || WeatherTimeConfig.currentWeather == WeatherTimeConfig.WeatherMode.THUNDER) {
            return 1.0F;
        }
        return biome.getTemperature(pos);
    }
}

