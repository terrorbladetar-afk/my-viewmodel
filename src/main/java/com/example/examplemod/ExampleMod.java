package com.example.examplemod;

import com.mojang.blaze3d.matrix.MatrixStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.AbstractSlider;
import net.minecraft.client.gui.widget.button.Button;
import net.minecraft.client.settings.KeyBinding;
import net.minecraft.util.Hand;
import net.minecraft.util.math.MathHelper;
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
import java.util.function.Consumer;
import java.util.function.Supplier;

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

    public static class HandSlider extends AbstractSlider {
        private final String label;
        private final Supplier<Float> getter;
        private final Consumer<Float> setter;
        private static final float MIN = -1.5f;
        private static final float MAX = 1.5f;

        public HandSlider(int x, int y, int width, int height, String label, Supplier<Float> getter, Consumer<Float> setter) {
            super(x, y, width, height, StringTextComponent.EMPTY, MathHelper.clamp((getter.get() - MIN) / (MAX - MIN), 0.0, 1.0));
            this.label = label;
            this.getter = getter;
            this.setter = setter;
            this.updateMessage();
        }

        @Override
        protected void updateMessage() {
            this.setMessage(new StringTextComponent(String.format("%s: %.2f", label, getter.get())));
        }

        @Override
        protected void applyValue() {
            float raw = (float) (MIN + this.value * (MAX - MIN));
            float rounded = Math.round(raw * 100.0f) / 100.0f;
            setter.accept(rounded);
            saveConfig();
        }
    }

    public static class HandGui extends Screen {
        protected HandGui() {
            super(new StringTextComponent("ViewModel"));
        }

        @Override
        protected void init() {
            int cx = this.width / 2 - 100;
            int y = this.height / 2 - 80;

            this.addButton(new HandSlider(cx, y, 200, 20, "Right X", () -> rightX, v -> rightX = v));
            this.addButton(new HandSlider(cx, y + 24, 200, 20, "Right Y", () -> rightY, v -> rightY = v));
            this.addButton(new HandSlider(cx, y + 48, 200, 20, "Right Z", () -> rightZ, v -> rightZ = v));

            this.addButton(new HandSlider(cx, y + 80, 200, 20, "Left X", () -> leftX, v -> leftX = v));
            this.addButton(new HandSlider(cx, y + 104, 200, 20, "Left Y", () -> leftY, v -> leftY = v));
            this.addButton(new HandSlider(cx, y + 128, 200, 20, "Left Z", () -> leftZ, v -> leftZ = v));

            this.addButton(new Button(cx, y + 160, 200, 20, new StringTextComponent("Reset All (0.00)"), b -> {
                rightX = rightY = rightZ = 0.0f;
                leftX = leftY = leftZ = 0.0f;
                saveConfig();
                Minecraft.getInstance().setScreen(new HandGui());
            }));
        }

        @Override
        public void render(MatrixStack ms, int mx, int my, float pt) {
            fill(ms, this.width / 2 - 110, this.height / 2 - 90, this.width / 2 + 110, this.height / 2 + 108, 0x66000000);
            super.render(ms, mx, my, pt);
        }

        @Override
        public boolean isPauseScreen() {
            return false;
        }
    }
}
