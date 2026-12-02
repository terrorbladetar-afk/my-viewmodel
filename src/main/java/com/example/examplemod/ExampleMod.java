package com.example.examplemod;

import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.button.Button;
import net.minecraft.client.renderer.BufferBuilder;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.WorldRenderer;
import net.minecraft.client.renderer.vertex.DefaultVertexFormats;
import net.minecraft.client.settings.KeyBinding;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.client.world.DimensionRenderInfo;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.text.StringTextComponent;
import net.minecraft.world.gen.Heightmap;
import net.minecraftforge.client.IWeatherRenderHandler;
import net.minecraftforge.client.event.InputEvent;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.client.gui.widget.Slider;
import net.minecraftforge.fml.client.registry.ClientRegistry;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import org.lwjgl.glfw.GLFW;

import java.util.Random;

@Mod("examplemod")
public class ExampleMod {

    public static boolean customTimeEnabled = false;
    public static long customTime = 0L;
    public static int weatherMode = 0; // 0 = Clear, 1 = Rain, 2 = Snow, 3 = Thunder

    private static final ResourceLocation RAIN_LOCATION = new ResourceLocation("textures/environment/rain.png");
    private static final ResourceLocation SNOW_LOCATION = new ResourceLocation("textures/environment/snow.png");
    private static final float[] RAIN_SIZE_X = new float[1024];
    private static final float[] RAIN_SIZE_Z = new float[1024];

    static {
        for (int i = 0; i < 32; ++i) {
            for (int j = 0; j < 32; ++j) {
                float f = (float) (j - 16);
                float f1 = (float) (i - 16);
                float f2 = MathHelper.sqrt(f * f + f1 * f1);
                RAIN_SIZE_X[i << 5 | j] = -f1 / f2;
                RAIN_SIZE_Z[i << 5 | j] = f / f2;
            }
        }
    }

    public static final KeyBinding OPEN_GUI_KEY = new KeyBinding(
            "key.examplemod.open_gui",
            GLFW.GLFW_KEY_BACKSLASH,
            "key.categories.misc"
    );

    public ExampleMod() {
        FMLJavaModLoadingContext.get().getModEventBus().addListener(this::onClientSetup);
        MinecraftForge.EVENT_BUS.register(this);
    }

    private void onClientSetup(final FMLClientSetupEvent event) {
        ClientRegistry.registerKeyBinding(OPEN_GUI_KEY);
    }

    @SubscribeEvent
    public void onKeyInput(InputEvent.KeyInputEvent event) {
        if (OPEN_GUI_KEY.consumeClick()) {
            Minecraft mc = Minecraft.getInstance();
            if (mc.screen == null) {
                mc.setScreen(new VisualWeatherTimeScreen());
            }
        }
    }

    @SubscribeEvent
    public void onClientTick(TickEvent.ClientTickEvent event) {
        ClientWorld world = Minecraft.getInstance().level;
        if (world == null) return;

        if (customTimeEnabled) {
            world.setDayTime(customTime);
        }

        if (event.phase == TickEvent.Phase.START) {
            if (weatherMode == 0 || weatherMode == 2) {
                world.setRainLevel(0.0F);
                world.setThunderLevel(0.0F);
            }
        } else {
            applyWeather(world);
        }
    }

    @SubscribeEvent
    public void onRenderTick(TickEvent.RenderTickEvent event) {
        ClientWorld world = Minecraft.getInstance().level;
        if (world == null) return;

        if (event.phase == TickEvent.Phase.START) {
            if (customTimeEnabled) {
                world.setDayTime(customTime);
            }
            applyWeather(world);
        } else if (event.phase == TickEvent.Phase.END) {
            if (weatherMode == 0 || weatherMode == 2) {
                world.setRainLevel(0.0F);
                world.setThunderLevel(0.0F);
            }
        }
    }

    private static void applyWeather(ClientWorld world) {
        DimensionRenderInfo effects = world.effects();
        if (weatherMode == 0) {
            world.setRainLevel(0.0F);
            world.setThunderLevel(0.0F);
            if (effects.getWeatherRenderHandler() instanceof CustomWeatherRenderer) {
                effects.setWeatherRenderHandler(null);
            }
        } else {
            world.setRainLevel(1.0F);
            world.setThunderLevel(weatherMode == 3 ? 1.0F : 0.0F);
            if (!(effects.getWeatherRenderHandler() instanceof CustomWeatherRenderer)) {
                effects.setWeatherRenderHandler(new CustomWeatherRenderer());
            }
        }
    }

    public static class CustomWeatherRenderer implements IWeatherRenderHandler {
        @Override
        public void render(int ticks, float partialTicks, ClientWorld world, Minecraft mc,
                           LightTexture lightTexture, double camX, double camY, double camZ) {
            if (weatherMode == 0) return;

            boolean isSnow = (weatherMode == 2);
            lightTexture.turnOnLightLayer();
            int playerX = MathHelper.floor(camX);
            int playerY = MathHelper.floor(camY);
            int playerZ = MathHelper.floor(camZ);

            Tessellator tessellator = Tessellator.getInstance();
            BufferBuilder buffer = tessellator.getBuilder();
            RenderSystem.disableCull();
            RenderSystem.normal3f(0.0F, 1.0F, 0.0F);
            RenderSystem.enableBlend();
            RenderSystem.defaultBlendFunc();
            RenderSystem.defaultAlphaFunc();
            RenderSystem.enableAlphaTest();

            int range = Minecraft.useFancyGraphics() ? 10 : 5;
            boolean bound = false;
            float animTicks = (float) ticks + partialTicks;
            RenderSystem.color4f(1.0F, 1.0F, 1.0F, 1.0F);
            BlockPos.Mutable mutablePos = new BlockPos.Mutable();

            for (int z = playerZ - range; z <= playerZ + range; ++z) {
                for (int x = playerX - range; x <= playerX + range; ++x) {
                    int idx = (z - playerZ + 16) * 32 + x - playerX + 16;
                    double dx = (double) RAIN_SIZE_X[idx] * 0.5D;
                    double dz = (double) RAIN_SIZE_Z[idx] * 0.5D;
                    mutablePos.set(x, 0, z);

                    int topY = world.getHeightmapPos(Heightmap.Type.MOTION_BLOCKING, mutablePos).getY();
                    int minY = Math.max(playerY - range, topY);
                    int maxY = Math.max(playerY + range, topY);
                    int clampY = Math.max(topY, playerY);

                    if (minY != maxY) {
                        Random random = new Random((long) x * x * 3121L + x * 45238971L ^ (long) z * z * 418711L + z * 13761L);

                        if (!bound) {
                            bound = true;
                            mc.getTextureManager().bind(isSnow ? SNOW_LOCATION : RAIN_LOCATION);
                            buffer.begin(7, DefaultVertexFormats.PARTICLE);
                        }

                        double distX = (double) ((float) x + 0.5F) - camX;
                        double distZ = (double) ((float) z + 0.5F) - camZ;
                        float distNorm = MathHelper.sqrt(distX * distX + distZ * distZ) / (float) range;
                        mutablePos.set(x, clampY, z);
                        int light = WorldRenderer.getLightColor(world, mutablePos);

                        if (!isSnow) {
                            float alpha = (1.0F - distNorm * distNorm) * 0.5F + 0.5F;
                            int offset = ticks + x * x * 3121 + x * 45238971 + z * z * 418711 + z * 13761 & 31;
                            float vOffset = -((float) offset + partialTicks) / 32.0F * (3.0F + random.nextFloat());
                            int sky = light >> 16 & '\uffff';
                            int block = light & '\uffff';

                            buffer.vertex((double) x - camX - dx + 0.5D, (double) maxY - camY, (double) z - camZ - dz + 0.5D)
                                    .uv(0.0F, (float) minY * 0.25F + vOffset)
                                    .color(1.0F, 1.0F, 1.0F, alpha)
                                    .uv2(block, sky)
                                    .endVertex();
                            buffer.vertex((double) x - camX + dx + 0.5D, (double) maxY - camY, (double) z - camZ + dz + 0.5D)
                                    .uv(1.0F, (float) minY * 0.25F + vOffset)
                                    .color(1.0F, 1.0F, 1.0F, alpha)
                                    .uv2(block, sky)
                                    .endVertex();
                            buffer.vertex((double) x - camX + dx + 0.5D, (double) minY - camY, (double) z - camZ + dz + 0.5D)
                                    .uv(1.0F, (float) maxY * 0.25F + vOffset)
                                    .color(1.0F, 1.0F, 1.0F, alpha)
                                    .uv2(block, sky)
                                    .endVertex();
                            buffer.vertex((double) x - camX - dx + 0.5D, (double) minY - camY, (double) z - camZ - dz + 0.5D)
                                    .uv(0.0F, (float) maxY * 0.25F + vOffset)
                                    .color(1.0F, 1.0F, 1.0F, alpha)
                                    .uv2(block, sky)
                                    .endVertex();
                        } else {
                            float fallSpeed = -((float) (ticks & 511) + partialTicks) / 512.0F;
                            float driftX = (float) (random.nextDouble() + (double) animTicks * 0.01D * (double) ((float) random.nextGaussian()));
                            float driftZ = (float) (random.nextDouble() + (double) (animTicks * (float) random.nextGaussian()) * 0.001D);
                            float alpha = (1.0F - distNorm * distNorm) * 0.3F + 0.5F;
                            int sky = ((light >> 16 & '\uffff') * 3 + 240) / 4;
                            int block = ((light & '\uffff') * 3 + 240) / 4;

                            buffer.vertex((double) x - camX - dx + 0.5D, (double) maxY - camY, (double) z - camZ - dz + 0.5D)
                                    .uv(0.0F + driftX, (float) minY * 0.25F + fallSpeed + driftZ)
                                    .color(1.0F, 1.0F, 1.0F, alpha)
                                    .uv2(block, sky)
                                    .endVertex();
                            buffer.vertex((double) x - camX + dx + 0.5D, (double) maxY - camY, (double) z - camZ + dz + 0.5D)
                                    .uv(1.0F + driftX, (float) minY * 0.25F + fallSpeed + driftZ)
                                    .color(1.0F, 1.0F, 1.0F, alpha)
                                    .uv2(block, sky)
                                    .endVertex();
                            buffer.vertex((double) x - camX + dx + 0.5D, (double) minY - camY, (double) z - camZ + dz + 0.5D)
                                    .uv(1.0F + driftX, (float) maxY * 0.25F + fallSpeed + driftZ)
                                    .color(1.0F, 1.0F, 1.0F, alpha)
                                    .uv2(block, sky)
                                    .endVertex();
                            buffer.vertex((double) x - camX - dx + 0.5D, (double) minY - camY, (double) z - camZ - dz + 0.5D)
                                    .uv(0.0F + driftX, (float) maxY * 0.25F + fallSpeed + driftZ)
                                    .color(1.0F, 1.0F, 1.0F, alpha)
                                    .uv2(block, sky)
                                    .endVertex();
                        }
                    }
                }
            }

            if (bound) {
                tessellator.end();
            }

            RenderSystem.enableCull();
            RenderSystem.disableBlend();
            RenderSystem.defaultAlphaFunc();
            RenderSystem.disableAlphaTest();
            lightTexture.turnOffLightLayer();
        }
    }

    public static class VisualWeatherTimeScreen extends Screen {

        protected VisualWeatherTimeScreen() {
            super(new StringTextComponent("Visual: Time & Weather"));
        }

        @Override
        protected void init() {
            int centerX = this.width / 2;
            int centerY = this.height / 2;

            this.addButton(new Button(
                    centerX - 100, centerY - 55, 200, 20,
                    new StringTextComponent("Custom Time: " + (customTimeEnabled ? "ON" : "OFF (Server)")),
                    btn -> {
                        customTimeEnabled = !customTimeEnabled;
                        btn.setMessage(new StringTextComponent("Custom Time: " + (customTimeEnabled ? "ON" : "OFF (Server)")));
                    }
            ));

            Slider timeSlider = new Slider(
                    centerX - 100, centerY - 25, 200, 20,
                    new StringTextComponent("Time: "),
                    new StringTextComponent(""),
                    0.0D, 23999.0D, (double) customTime, false, false,
                    btn -> {},
                    slider -> {
                        long ticks = slider.getValueInt();
                        customTime = ticks;
                        customTimeEnabled = true;
                        slider.setMessage(new StringTextComponent("Time: " + formatTicksToTime(ticks) + " (" + ticks + ")"));
                    }
            );
            timeSlider.setMessage(new StringTextComponent("Time: " + formatTicksToTime(customTime) + " (" + customTime + ")"));
            this.addButton(timeSlider);

            this.addButton(new Button(
                    centerX - 100, centerY + 10, 200, 20,
                    new StringTextComponent("Weather: " + getWeatherName()),
                    btn -> {
                        weatherMode = (weatherMode + 1) % 4;
                        btn.setMessage(new StringTextComponent("Weather: " + getWeatherName()));
                    }
            ));
        }

        private static String getWeatherName() {
            switch (weatherMode) {
                case 1: return "Rain";
                case 2: return "Snow";
                case 3: return "Thunder";
                default: return "Clear";
            }
        }

        private static String formatTicksToTime(long ticks) {
            long shifted = (ticks + 6000) % 24000;
            int hours = (int) (shifted / 1000);
            int minutes = (int) ((shifted % 1000) * 60 / 1000);
            return String.format("%02d:%02d", hours, minutes);
        }

        @Override
        public boolean isPauseScreen() {
            return false;
        }
    }
}
