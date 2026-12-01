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
import net.minecraftforge.fml.client.registry.ClientRegistry;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import org.lwjgl.glfw.GLFW;

import java.util.Random;

@Mod("examplemod")
public class ExampleMod {

    public static boolean customTimeEnabled = false;
    public static long customTime = 6000L;
    public static boolean snowEnabled = false;

    private static final ResourceLocation SNOW_LOCATION = new ResourceLocation("textures/environment/snow.png");
    private static final float[] RAIN_SIZE_X = new float[1024];
    private static final float[] RAIN_SIZE_Z = new float[1024];

    static {
        for (int i = 0; i < 32; ++i) {
            for (int j = 0; j < 32; ++j) {
                float f = (float) (j - 16);
                float f1 = (float) (i - 16);
                float f2 = MathHelper.sqrt(f * f + f1 * f1);
                if (f2 == 0.0F) {
                    RAIN_SIZE_X[i << 5 | j] = 0.0F;
                    RAIN_SIZE_Z[i << 5 | j] = 0.0F;
                } else {
                    RAIN_SIZE_X[i << 5 | j] = -f1 / f2;
                    RAIN_SIZE_Z[i << 5 | j] = f / f2;
                }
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
        if (event.phase != TickEvent.Phase.END) return;

        Minecraft mc = Minecraft.getInstance();
        ClientWorld world = mc.level;
        if (world == null) return;

        if (customTimeEnabled) {
            world.setDayTime(customTime);
        }

        DimensionRenderInfo effects = world.effects();
        if (snowEnabled) {
            world.setRainLevel(1.0F);
            if (!(effects.getWeatherRenderHandler() instanceof CustomSnowRenderer)) {
                effects.setWeatherRenderHandler(new CustomSnowRenderer());
            }
        } else {
            if (effects.getWeatherRenderHandler() instanceof CustomSnowRenderer) {
                effects.setWeatherRenderHandler(null);
            }
        }
    }

    public static class CustomSnowRenderer implements IWeatherRenderHandler {
        @Override
        public void render(int ticks, float partialTicks, ClientWorld world, Minecraft mc,
                           LightTexture lightTexture, double camX, double camY, double camZ) {
            float rainStrength = world.getRainLevel(partialTicks);
            if (rainStrength <= 0.0F) return;

            lightTexture.turnOnLightLayer();
            int playerX = MathHelper.floor(camX);
            int playerY = MathHelper.floor(camY);
            int playerZ = MathHelper.floor(camZ);

            Tessellator tessellator = Tessellator.getInstance();
            BufferBuilder buffer = tessellator.getBuilder();
            RenderSystem.disableCull();
            RenderSystem.enableBlend();
            RenderSystem.defaultBlendFunc();
            RenderSystem.defaultAlphaFunc();
            RenderSystem.enableAlphaTest();

            int range = Minecraft.useFancyGraphics() ? 10 : 5;
            float animTicks = (float) ticks + partialTicks;
            RenderSystem.color4f(1.0F, 1.0F, 1.0F, 1.0F);
            BlockPos.Mutable mutablePos = new BlockPos.Mutable();

            boolean drawing = false;
            mc.getTextureManager().bind(SNOW_LOCATION);

            for (int z = playerZ - range; z <= playerZ + range; ++z) {
                for (int x = playerX - range; x <= playerX + range; ++x) {
                    int idx = (z - playerZ + 16) * 32 + x - playerX + 16;
                    if (idx < 0 || idx >= RAIN_SIZE_X.length) continue;

                    double dx = (double) RAIN_SIZE_X[idx] * 0.5D;
                    double dz = (double) RAIN_SIZE_Z[idx] * 0.5D;
                    mutablePos.set(x, 0, z);

                    int topY = world.getHeightmapPos(Heightmap.Type.MOTION_BLOCKING, mutablePos).getY();
                    int minY = Math.max(playerY - range, topY);
                    int maxY = Math.max(playerY + range, topY);
                    int clampY = Math.max(topY, playerY);

                    if (minY != maxY) {
                        Random random = new Random((long) x * x * 3121L + x * 45238971L ^ (long) z * z * 418711L + z * 13761L);

                        if (!drawing) {
                            buffer.begin(7, DefaultVertexFormats.PARTICLE);
                            drawing = true;
                        }

                        float fallSpeed = -((float) (ticks & 511) + partialTicks) / 512.0F;
                        float driftX = (float) (random.nextDouble() + (double) animTicks * 0.01D * random.nextGaussian());
                        float driftZ = (float) (random.nextDouble() + (double) (animTicks * (float) random.nextGaussian()) * 0.001D);
                        double distX = (double) ((float) x + 0.5F) - camX;
                        double distZ = (double) ((float) z + 0.5F) - camZ;
                        float distNorm = MathHelper.sqrt(distX * distX + distZ * distZ) / (float) range;
                        float alpha = ((1.0F - distNorm * distNorm) * 0.3F + 0.5F) * rainStrength;

                        mutablePos.set(x, clampY, z);
                        int light = WorldRenderer.getLightColor(world, mutablePos);
                        int skyLight = light >> 16 & 0xFFFF;
                        int blockLight = (light & 0xFFFF) * 3;
                        int adjustedSky = (skyLight * 3 + 240) / 4;
                        int adjustedBlock = (blockLight + 240) / 4;

                        buffer.vertex((double) x - camX - dx + 0.5D, (double) maxY - camY, (double) z - camZ - dz + 0.5D)
                                .uv(0.0F + driftX, (float) minY * 0.25F + fallSpeed + driftZ)
                                .color(1.0F, 1.0F, 1.0F, alpha)
                                .uv2(adjustedBlock, adjustedSky)
                                .endVertex();
                        buffer.vertex((double) x - camX + dx + 0.5D, (double) maxY - camY, (double) z - camZ + dz + 0.5D)
                                .uv(1.0F + driftX, (float) minY * 0.25F + fallSpeed + driftZ)
                                .color(1.0F, 1.0F, 1.0F, alpha)
                                .uv2(adjustedBlock, adjustedSky)
                                .endVertex();
                        buffer.vertex((double) x - camX + dx + 0.5D, (double) minY - camY, (double) z - camZ + dz + 0.5D)
                                .uv(1.0F + driftX, (float) maxY * 0.25F + fallSpeed + driftZ)
                                .color(1.0F, 1.0F, 1.0F, alpha)
                                .uv2(adjustedBlock, adjustedSky)
                                .endVertex();
                        buffer.vertex((double) x - camX - dx + 0.5D, (double) minY - camY, (double) z - camZ - dz + 0.5D)
                                .uv(0.0F + driftX, (float) maxY * 0.25F + fallSpeed + driftZ)
                                .color(1.0F, 1.0F, 1.0F, alpha)
                                .uv2(adjustedBlock, adjustedSky)
                                .endVertex();
                    }
                }
            }

            if (drawing) {
                tessellator.end();
            }

            RenderSystem.enableCull();
            RenderSystem.disableBlend();
            RenderSystem.defaultAlphaFunc();
            RenderSystem.disableAlphaTest();
            lightTexture.turnOffLightLayer();
        }
    }

    // ---------- GUI ----------
    public static class VisualWeatherTimeScreen extends Screen {

        private TimeSlider timeSlider;

        protected VisualWeatherTimeScreen() {
            super(new StringTextComponent("Visual: Time & Weather"));
        }

        @Override
        protected void init() {
            int centerX = this.width / 2;
            int centerY = this.height / 2;

            this.addButton(new Button(
                    centerX - 100, centerY - 55, 200, 20,
                    new StringTextComponent("Custom Time: " + (customTimeEnabled ? "ON" : "OFF")),
                    btn -> {
                        customTimeEnabled = !customTimeEnabled;
                        btn.setMessage(new StringTextComponent("Custom Time: " + (customTimeEnabled ? "ON" : "OFF")));
                    }
            ));

            // 手动实现的滑块，直接继承 Button
            this.timeSlider = new TimeSlider(
                    centerX - 100, centerY - 25, 200, 20,
                    customTime
            );
            this.addButton(this.timeSlider);

            this.addButton(new Button(
                    centerX - 100, centerY + 10, 200, 20,
                    new StringTextComponent("Weather: " + (snowEnabled ? "Snow" : "Clear")),
                    btn -> {
                        snowEnabled = !snowEnabled;
                        btn.setMessage(new StringTextComponent("Weather: " + (snowEnabled ? "Snow" : "Clear")));
                    }
            ));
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

        // 手动实现的滑块类，继承 Button
        private static class TimeSlider extends Button {
            private static final long MIN = 0L;
            private static final long MAX = 23999L;

            TimeSlider(int x, int y, int width, int height, long initialValue) {
                super(x, y, width, height, new StringTextComponent(""), btn -> {});
                long clamped = MathHelper.clamp(initialValue, MIN, MAX);
                customTime = clamped;
                this.setMessage(new StringTextComponent("Time: " + formatTicksToTime(clamped) + " (" + clamped + ")"));
            }

            @Override
            public void onClick(double mouseX, double mouseY) {
                this.updateValueFromMouse(mouseX);
            }

            @Override
            public void onDrag(double mouseX, double mouseY, double dragX, double dragY) {
                this.updateValueFromMouse(mouseX);
            }

            private void updateValueFromMouse(double mouseX) {
                double ratio = (mouseX - (this.x + 4)) / (double) (this.width - 8);
                ratio = MathHelper.clamp(ratio, 0.0D, 1.0D);
                long ticks = MIN + Math.round(ratio * (double) (MAX - MIN));
                customTime = ticks;
                customTimeEnabled = true;
                this.setMessage(new StringTextComponent("Time: " + formatTicksToTime(ticks) + " (" + ticks + ")"));
            }

            @Override
            public void renderButton(int mouseX, int mouseY, float partialTicks) {
                super.renderButton(mouseX, mouseY, partialTicks);

                // 绘制滑块指示器（简单的竖线）
                double ratio = (customTime - MIN) / (double) (MAX - MIN);
                int sliderX = this.x + 4 + (int) (ratio * (this.width - 8));
                fill(sliderX - 1, this.y + 2, sliderX + 1, this.y + this.height - 2, 0xFFFFFFFF);
            }
        }
    }
}
