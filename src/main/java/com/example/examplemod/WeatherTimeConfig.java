package com.example.examplemod;

public class WeatherTimeConfig {
    public enum WeatherMode {
        DEFAULT("По умолчанию (Сервер)"),
        CLEAR("Ясно"),
        RAIN("Дождь"),
        THUNDER("Гроза"),
        SNOW("Снег");

        private final String name;
        WeatherMode(String name) { this.name = name; }
        public String getName() { return name; }
    }

    public static WeatherMode currentWeather = WeatherMode.DEFAULT;
    public static boolean customTimeEnabled = false;
    public static long customTime = 6000L;
}

