package com.example.examplemod;

import com.mojang.blaze3d.matrix.MatrixStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.button.Button;
import net.minecraft.client.settings.KeyBinding;
import net.minecraft.util.Hand;
import net.minecraft.util.text.StringTextComponent;
import net.minecraftforge.client.event.InputEvent;
import net.minecraftforge.client.event.RenderHandEvent;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.client.registry.ClientRegistry;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.fml.loading.FMLPaths;
import org.lwjgl.glfw.GLFW;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.util.Properties;

@Mod("myviewmodel")
public class ExampleMod {
    public static float rightX = 0.0f, rightY = 0.0f, rightZ = 0.0f;
    public static float leftX = 0.0f, leftY = 0.0f, leftZ = 0.0f;
    private static final KeyBinding OPEN_MENU = new KeyBinding("Hand ViewModel Menu", GLFW.GLFW_KEY_RIGHT_SHIFT, "MyViewModel");
    private static final File CONFIG_FILE = FMLPaths.CONFIGDIR.get().resolve("myviewmodel.properties").toFile();

    public ExampleMod() {
        loadConfig();
        FMLJavaModLoadingContext.get().getModEventBus().addListener(this::setup);
        MinecraftForge.EVENT_BUS.register(this);
    }

    private void setup(final FMLClientSetupEvent event) {
        ClientRegistry.registerKeyBinding(OPEN_MENU);
    }

    public static void loadConfig() {
        if (!CONFIG_FILE.exists()) return;
        try (FileInputStream in = new FileInputStream(CONFIG_FILE)) {
            Properties p = new Properties();
            p.load(in);
            rightX = Float.parseFloat(p.getProperty("rightX", "0.0"));
            rightY = Float.parseFloat(p.getProperty("rightY", "0.0"));
            rightZ = Float.parseFloat(p.getProperty("rightZ", "0.0"));
            leftX = Float.parseFloat(p.getProperty("leftX", "0.0"));
            leftY = Float.parseFloat(p.getProperty("leftY", "0.0"));
            leftZ = Float.parseFloat(p.getProperty("leftZ", "0.0"));
        } catch (Exception ignored) {}
    }

    public static void saveConfig() {
        try (FileOutputStream out = new FileOutputStream(CONFIG_FILE)) {
            Properties p = new Properties();
            p.setProperty("rightX", String.valueOf(rightX));
            p.setProperty("rightY", String.valueOf(rightY));
            p.setProperty("rightZ", String.valueOf(rightZ));
            p.setProperty("leftX", String.valueOf(leftX));
            p.setProperty("leftY", String.valueOf(leftY));
            p.setProperty("leftZ", String.valueOf(leftZ));
            p.store(out, "MyViewModel Config");
        } catch (Exception ignored) {}
    }

    @SubscribeEvent
    public void onKey(InputEvent.KeyInputEvent event) {
        if (OPEN_MENU.consumeClick()) {
            Minecraft.getInstance().setScreen(new HandGui());
        }
    }

    @SubscribeEvent
    public void onRenderHand(RenderHandEvent event) {
        MatrixStack matrix = event.getMatrixStack();
        if (event.getHand() == Hand.MAIN_HAND) {
            matrix.translate(rightX, rightY, rightZ);
        } else {
            matrix.translate(leftX, leftY, leftZ);
        }
    }

    public static class HandGui extends Screen {
        protected HandGui() { super(new StringTextComponent("ViewModel")); }

        @Override
        protected void init() {
            int cx = this.width / 2;
            int cy = this.height / 2 - 60;
            addRow(cx, cy, "Right Hand (X)", () -> rightX, v -> { rightX = v; saveConfig(); });
            addRow(cx, cy + 25, "Right Hand (Y)", () -> rightY, v -> { rightY = v; saveConfig(); });
            addRow(cx, cy + 50, "Right Hand (Z)", () -> rightZ, v -> { rightZ = v; saveConfig(); });
            addRow(cx, cy + 80, "Left Hand (X)", () -> leftX, v -> { leftX = v; saveConfig(); });
            addRow(cx, cy + 105, "Left Hand (Y)", () -> leftY, v -> { leftY = v; saveConfig(); });
            addRow(cx, cy + 130, "Left Hand (Z)", () -> leftZ, v -> { leftZ = v; saveConfig(); });
        }

        private void addRow(int cx, int y, String name, java.util.function.Supplier<Float> get, java.util.function.Consumer<Float> set) {
            this.addButton(new Button(cx - 100, y, 20, 20, new StringTextComponent("-"), b -> set.accept(Math.round((get.get() - 0.1f) * 10f) / 10f)));
            this.addButton(new Button(cx - 75, y, 150, 20, new StringTextComponent(name), b -> set.accept(0.0f)));
            this.addButton(new Button(cx + 80, y, 20, 20, new StringTextComponent("+"), b -> set.accept(Math.round((get.get() + 0.1f) * 10f) / 10f)));
        }

        @Override
        public void render(MatrixStack ms, int mx, int my, float pt) {
            this.renderBackground(ms);
            super.render(ms, mx, my, pt);
            drawCenteredString(ms, this.font, String.format("R: %.1f / %.1f / %.1f  |  L: %.1f / %.1f / %.1f", rightX, rightY, rightZ, leftX, leftY, leftZ), this.width / 2, this.height / 2 - 80, 0xFFFFFF);
        }
    }
}
