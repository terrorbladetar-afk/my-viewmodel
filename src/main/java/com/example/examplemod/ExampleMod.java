package com.example.examplemod;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.button.Button;
import net.minecraft.client.settings.KeyBinding;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.util.text.StringTextComponent;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.InputEvent;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.client.registry.ClientRegistry;
import net.minecraftforge.fml.client.widget.ForgeSlider;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import org.lwjgl.glfw.GLFW;

@Mod("examplemod")
public class ExampleMod {

    // Настройки визуала (хранятся в памяти клиента)
    public static boolean customTimeEnabled = false;
    public static long customTime = 0L; // 0 = рассвет (6:00), 23999 = минута до рассвета
    public static boolean snowEnabled = false;

    // Клавиша открытия меню (\)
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

    // Открытие GUI по нажатию на '\'
    @SubscribeEvent
    public void onKeyInput(InputEvent.KeyInputEvent event) {
        if (OPEN_GUI_KEY.consumeClick()) {
            Minecraft mc = Minecraft.getInstance();
            if (mc.screen == null) {
                mc.setScreen(new VisualWeatherTimeScreen());
            }
        }
    }

    // Подмена времени и погоды каждый клиентский тик
    @SubscribeEvent
    public void onClientTick(TickEvent.ClientTickEvent event) {
        Minecraft mc = Minecraft.getInstance();
        ClientWorld world = mc.level;
        if (world == null) return;

        // 1. Визуальное время (перезаписываем до и после тика, чтобы сервер не сбивал)
        if (customTimeEnabled) {
            world.setDayTime(customTime);
        }

        // 2. Визуальная погода (включаем уровень дождя для рендера осадков)
        if (snowEnabled) {
            world.setRainLevel(1.0F);
        }
    }

    // Простое меню с ползунком времени и кнопкой снега
    public static class VisualWeatherTimeScreen extends Screen {
        private ForgeSlider timeSlider;

        protected VisualWeatherTimeScreen() {
            super(new StringTextComponent("Визуал: Время и Погода"));
        }

        @Override
        protected void init() {
            int centerX = this.width / 2;
            int centerY = this.height / 2;

            // Кнопка включения/выключения своего времени
            this.addButton(new Button(
                    centerX - 100, centerY - 55, 200, 20,
                    new StringTextComponent("Своё время: " + (customTimeEnabled ? "ВКЛ" : "ВЫКЛ (Сервер)")),
                    btn -> {
                        customTimeEnabled = !customTimeEnabled;
                        btn.setMessage(new StringTextComponent("Своё время: " + (customTimeEnabled ? "ВКЛ" : "ВЫКЛ (Сервер)")));
                    }
            ));

            // Ползунок времени: от 0 (рассвет, 06:00) до 23999 (минута до рассвета, 05:59)
            this.timeSlider = new ForgeSlider(
                    centerX - 100, centerY - 25, 200, 20,
                    new StringTextComponent("Время: "),
                    new StringTextComponent(""),
                    0.0D, 23999.0D, (double) customTime, 1.0D, 0, true
            ) {
                @Override
                protected void updateMessage() {
                    long ticks = (long) this.getValue();
                    customTime = ticks;
                    customTimeEnabled = true;
                    this.setMessage(new StringTextComponent("Время: " + formatTicksToTime(ticks) + " (" + ticks + ")"));
                }
            };
            this.timeSlider.setMessage(new StringTextComponent("Время: " + formatTicksToTime(customTime) + " (" + customTime + ")"));
            this.addButton(this.timeSlider);

            // Кнопка погоды (Ясно / Снег)
            this.addButton(new Button(
                    centerX - 100, centerY + 10, 200, 20,
                    new StringTextComponent("Погода: " + (snowEnabled ? "Снег" : "Ясно")),
                    btn -> {
                        snowEnabled = !snowEnabled;
                        if (!snowEnabled && Minecraft.getInstance().level != null) {
                            Minecraft.getInstance().level.setRainLevel(0.0F);
                        }
                        btn.setMessage(new StringTextComponent("Погода: " + (snowEnabled ? "Снег" : "Ясно")));
                    }
            ));
        }

        // Перевод тиков Minecraft (0..23999) в формат ЧЧ:ММ (0 = 06:00 рассвет)
        private static String formatTicksToTime(long ticks) {
            long shifted = (ticks + 6000) % 24000;
            int hours = (int) (shifted / 1000);
            int minutes = (int) ((shifted % 1000) * 60 / 1000);
            return String.format("%02d:%02d", hours, minutes);
        }

        @Override
        public boolean isPauseScreen() {
            return false; // Не ставим игру на паузу в одиночке
        }
    }
}
