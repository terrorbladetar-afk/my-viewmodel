package com.example.examplemod;

import com.mojang.blaze3d.matrix.MatrixStack;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.button.Button;
import net.minecraft.util.text.StringTextComponent;
import net.minecraftforge.fml.client.gui.widget.Slider;

public class ModScreen extends Screen {

    public ModScreen() {
        super(new StringTextComponent("Visual Time & Weather"));
    }

    @Override
    protected void init() {
        int centerX = this.width / 2;
        int startY = this.height / 4;

        // Включение/выключение своего времени
        this.addButton(new Button(centerX - 100, startY, 200, 20,
                new StringTextComponent("Свое время: " + (WeatherTimeConfig.customTimeEnabled ? "ВКЛ" : "ВЫКЛ")),
                button -> {
                    WeatherTimeConfig.customTimeEnabled = !WeatherTimeConfig.customTimeEnabled;
                    button.setMessage(new StringTextComponent("Свое время: " + (WeatherTimeConfig.customTimeEnabled ? "ВКЛ" : "ВЫКЛ")));
                }));

        // Ползунок на 24 часа
        double currentHours = (WeatherTimeConfig.customTime / 1000.0 + 6.0) % 24.0;
        this.addButton(new Slider(centerX - 100, startY + 25, 200, 20,
                new StringTextComponent("Время: "), new StringTextComponent(" ч."),
                0.0, 24.0, currentHours, true, true, button -> {},
                slider -> {
                    double hours = slider.getValue();
                    long ticks = (long) (((hours - 6.0 + 24.0) % 24.0) * 1000.0);
                    WeatherTimeConfig.customTime = ticks;
                }));

        // Кнопки выбора погоды
        int btnY = startY + 60;
        addWeatherButton(centerX - 100, btnY, WeatherTimeConfig.WeatherMode.RAIN);
        addWeatherButton(centerX - 100, btnY + 24, WeatherTimeConfig.WeatherMode.THUNDER);
        addWeatherButton(centerX - 100, btnY + 48, WeatherTimeConfig.WeatherMode.SNOW);
        addWeatherButton(centerX - 100, btnY + 72, WeatherTimeConfig.WeatherMode.CLEAR);
        addWeatherButton(centerX - 100, btnY + 100, WeatherTimeConfig.WeatherMode.DEFAULT);
    }

    private void addWeatherButton(int x, int y, WeatherTimeConfig.WeatherMode mode) {
        this.addButton(new Button(x, y, 200, 20,
                new StringTextComponent(mode.getName()),
                button -> WeatherTimeConfig.currentWeather = mode));
    }

    @Override
    public void render(MatrixStack matrixStack, int mouseX, int mouseY, float partialTicks) {
        this.renderBackground(matrixStack);
        drawCenteredString(matrixStack, this.font, this.title, this.width / 2, 20, 0xFFFFFF);
        super.render(matrixStack, mouseX, mouseY, partialTicks);
    }
}

