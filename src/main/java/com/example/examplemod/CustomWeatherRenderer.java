package com.example.examplemod;

import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.BufferBuilder;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.WorldRenderer;
import net.minecraft.client.renderer.vertex.DefaultVertexFormats;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.MathHelper;
import net.minecraft.world.gen.Heightmap;
import net.minecraftforge.client.IWeatherRenderHandler;

import java.util.Random;

public class CustomWeatherRenderer implements IWeatherRenderHandler {
    private static final ResourceLocation RAIN_LOCATION = new ResourceLocation("textures/environment/rain.png");
    private static final ResourceLocation SNOW_LOCATION = new ResourceLocation("textures/environment/snow.png");
    private final float[] rainSizeX = new float[1024];
    private final float[] rainSizeZ = new float[1024];

    public CustomWeatherRenderer() {
        for (int i = 0; i < 32; ++i) {
            for (int j = 0; j < 32; ++j) {
                float f = (float) (j - 16);
                float f1 = (float) (i - 16);
                float f2 = MathHelper.sqrt(f * f + f1 * f1);
                this.rainSizeX[i << 5 | j] = -f1 / f2;
                this.rainSizeZ[i << 5 | j] = f / f2;
            }
        }
    }

    @Override
    public void render(int ticks, float partialTicks, ClientWorld world, Minecraft mc, LightTexture lightmapIn, double xIn, double yIn, double zIn) {
        WeatherTimeConfig.WeatherMode mode = WeatherTimeConfig.currentWeather;
        if (mode == WeatherTimeConfig.WeatherMode.CLEAR) {
            return;
        }

        float rainStrength = world.getRainLevel(partialTicks);
        if (rainStrength <= 0.0F) {
            return;
        }

        lightmapIn.turnOnLightLayer();
        int i = MathHelper.floor(xIn);
        int j = MathHelper.floor(yIn);
        int k = MathHelper.floor(zIn);
        Tessellator tessellator = Tessellator.getInstance();
        BufferBuilder bufferbuilder = tessellator.getBuilder();
        RenderSystem.disableCull();
        RenderSystem.normal3f(0.0F, 1.0F, 0.0F);
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        RenderSystem.defaultAlphaFunc();
        RenderSystem.enableDepthTest();

        int range = Minecraft.useFancyGraphics() ? 10 : 5;
        RenderSystem.depthMask(Minecraft.useShaderTransparency());
        int renderType = -1;
        float f1 = (float) ticks + partialTicks;
        RenderSystem.color4f(1.0F, 1.0F, 1.0F, 1.0F);
        BlockPos.Mutable pos = new BlockPos.Mutable();

        for (int z = k - range; z <= k + range; ++z) {
            for (int x = i - range; x <= i + range; ++x) {
                int idx = (z - k + 16) * 32 + x - i + 16;
                double dx = (double) this.rainSizeX[idx] * 0.5D;
                double dz = (double) this.rainSizeZ[idx] * 0.5D;
                pos.set(x, 0, z);

                int topY = world.getHeight(Heightmap.Type.MOTION_BLOCKING, pos).getY();
                int minY = Math.max(j - range, topY);
                int maxY = Math.max(j + range, topY);
                int lightY = Math.max(topY, j);

                if (minY != maxY) {
                    Random random = new Random((long) (x * x * 3121 + x * 45238971 ^ z * z * 418711 + z * 13761));

                    if (mode == WeatherTimeConfig.WeatherMode.RAIN || mode == WeatherTimeConfig.WeatherMode.THUNDER) {
                        if (renderType != 0) {
                            if (renderType >= 0) tessellator.end();
                            renderType = 0;
                            mc.getTextureManager().bind(RAIN_LOCATION);
                            bufferbuilder.begin(7, DefaultVertexFormats.PARTICLE);
                        }

                        int seed = ticks + x * x * 3121 + x * 45238971 + z * z * 418711 + z * 13761 & 31;
                        float offset = -((float) seed + partialTicks) / 32.0F * (3.0F + random.nextFloat());
                        double distX = (double) ((float) x + 0.5F) - xIn;
                        double distZ = (double) ((float) z + 0.5F) - zIn;
                        float dist = MathHelper.sqrt(distX * distX + distZ * distZ) / (float) range;
                        float alpha = ((1.0F - dist * dist) * 0.5F + 0.5F) * rainStrength;
                        pos.set(x, lightY, z);
                        int light = WorldRenderer.getLightColor(world, pos);

                        bufferbuilder.vertex((double) x - xIn - dx + 0.5D, (double) maxY - yIn, (double) z - zIn - dz + 0.5D).uv(0.0F, (float) minY * 0.25F + offset).color(1.0F, 1.0F, 1.0F, alpha).uv2(light).endVertex();
                        bufferbuilder.vertex((double) x - xIn + dx + 0.5D, (double) maxY - yIn, (double) z - zIn + dz + 0.5D).uv(1.0F, (float) minY * 0.25F + offset).color(1.0F, 1.0F, 1.0F, alpha).uv2(light).endVertex();
                        bufferbuilder.vertex((double) x - xIn + dx + 0.5D, (double) minY - yIn, (double) z - zIn + dz + 0.5D).uv(1.0F, (float) maxY * 0.25F + offset).color(1.0F, 1.0F, 1.0F, alpha).uv2(light).endVertex();
                        bufferbuilder.vertex((double) x - xIn - dx + 0.5D, (double) minY - yIn, (double) z - zIn - dz + 0.5D).uv(0.0F, (float) maxY * 0.25F + offset).color(1.0F, 1.0F, 1.0F, alpha).uv2(light).endVertex();
                    } else if (mode == WeatherTimeConfig.WeatherMode.SNOW) {
                        if (renderType != 1) {
                            if (renderType >= 0) tessellator.end();
                            renderType = 1;
                            mc.getTextureManager().bind(SNOW_LOCATION);
                            bufferbuilder.begin(7, DefaultVertexFormats.PARTICLE);
                        }

                        float vOffset = -((float) (ticks & 511) + partialTicks) / 512.0F;
                        float uJitter = (float) (random.nextDouble() + (double) f1 * 0.01D * (double) ((float) random.nextGaussian()));
                        float vJitter = (float) (random.nextDouble() + (double) (f1 * (float) random.nextGaussian()) * 0.001D);
                        double distX = (double) ((float) x + 0.5F) - xIn;
                        double distZ = (double) ((float) z + 0.5F) - zIn;
                        float dist = MathHelper.sqrt(distX * distX + distZ * distZ) / (float) range;
                        float alpha = ((1.0F - dist * dist) * 0.3F + 0.5F) * rainStrength;
                        pos.set(x, lightY, z);
                        int light = WorldRenderer.getLightColor(world, pos);
                        int blockLight = light >> 16 & '\uffff';
                        int skyLight = (light & '\uffff') * 3;
                        int finalBlockLight = (blockLight * 3 + 240) / 4;
                        int finalSkyLight = (skyLight * 3 + 240) / 4;

                        bufferbuilder.vertex((double) x - xIn - dx + 0.5D, (double) maxY - yIn, (double) z - zIn - dz + 0.5D).uv(0.0F + uJitter, (float) minY * 0.25F + vOffset + vJitter).color(1.0F, 1.0F, 1.0F, alpha).uv2(finalSkyLight, finalBlockLight).endVertex();
                        bufferbuilder.vertex((double) x - xIn + dx + 0.5D, (double) maxY - yIn, (double) z - zIn + dz + 0.5D).uv(1.0F + uJitter, (float) minY * 0.25F + vOffset + vJitter).color(1.0F, 1.0F, 1.0F, alpha).uv2(finalSkyLight, finalBlockLight).endVertex();
                        bufferbuilder.vertex((double) x - xIn + dx + 0.5D, (double) minY - yIn, (double) z - zIn + dz + 0.5D).uv(1.0F + uJitter, (float) maxY * 0.25F + vOffset + vJitter).color(1.0F, 1.0F, 1.0F, alpha).uv2(finalSkyLight, finalBlockLight).endVertex();
                        bufferbuilder.vertex((double) x - xIn - dx + 0.5D, (double) minY - yIn, (double) z - zIn - dz + 0.5D).uv(0.0F + uJitter, (float) maxY * 0.25F + vOffset + vJitter).color(1.0F, 1.0F, 1.0F, alpha).uv2(finalSkyLight, finalBlockLight).endVertex();
                    }
                }
            }
        }

        if (renderType >= 0) {
            tessellator.end();
        }

        RenderSystem.enableCull();
        RenderSystem.disableBlend();
        RenderSystem.defaultAlphaFunc();
        lightmapIn.turnOffLightLayer();
    }
}

