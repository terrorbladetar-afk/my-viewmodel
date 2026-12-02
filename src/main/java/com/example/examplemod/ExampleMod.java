package com.example.examplemod;

import net.minecraft.client.Minecraft;
import net.minecraft.client.settings.KeyBinding;
import net.minecraft.client.world.ClientWorld;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.ExtensionPoint;
import net.minecraftforge.fml.ModLoadingContext;
import net.minecraftforge.fml.client.registry.ClientRegistry;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.fml.network.FMLNetworkConstants;
import org.apache.commons.lang3.tuple.Pair;
import org.lwjgl.glfw.GLFW;

@Mod("examplemod")
public class ExampleMod {
    public static KeyBinding openGuiKey;
    private static final CustomWeatherRenderer CUSTOM_WEATHER = new CustomWeatherRenderer();

    public ExampleMod() {
        ModLoadingContext.get().registerExtensionPoint(
                ExtensionPoint.DISPLAYTEST,
                () -> Pair.of(() -> FMLNetworkConstants.IGNORESERVERONLY, (a, b) -> true)
        );

        FMLJavaModLoadingContext.get().getModEventBus().addListener(this::clientSetup);
        MinecraftForge.EVENT_BUS.register(this);
    }

    private void clientSetup(final FMLClientSetupEvent event) {
        openGuiKey = new KeyBinding("Меню погоды и времени", GLFW.GLFW_KEY_R, "Visual Time & Weather");
        ClientRegistry.registerKeyBinding(openGuiKey);
    }

    @SubscribeEvent
    public void onClientTick(TickEvent.ClientTickEvent event) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.level == null) return;

        if (openGuiKey.consumeClick()) {
            mc.setScreen(new ModScreen());
        }

        ClientWorld world = mc.level;

        // Переключаем рендер погоды на кастомный или стандартный серверный
        if (WeatherTimeConfig.currentWeather == WeatherTimeConfig.WeatherMode.DEFAULT) {
            if (world.effects().getWeatherRenderHandler() == CUSTOM_WEATHER) {
                world.effects().setWeatherRenderHandler(null);
            }
        } else {
            if (world.effects().getWeatherRenderHandler() != CUSTOM_WEATHER) {
                world.effects().setWeatherRenderHandler(CUSTOM_WEATHER);
            }
        }

        switch (WeatherTimeConfig.currentWeather) {
            case CLEAR:
                world.setRainLevel(0.0F);
                world.setThunderLevel(0.0F);
                break;
            case RAIN:
            case SNOW:
                world.setRainLevel(1.0F);
                world.setThunderLevel(0.0F);
                break;
            case THUNDER:
                world.setRainLevel(1.0F);
                world.setThunderLevel(1.0F);
                break;
            default:
                break;
        }
    }

    @SubscribeEvent
    public void onRenderTick(TickEvent.RenderTickEvent event) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level != null && WeatherTimeConfig.customTimeEnabled) {
            mc.level.setDayTime(WeatherTimeConfig.customTime);
        }
    }
}
