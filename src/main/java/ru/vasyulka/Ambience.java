package ru.vasyulka;

import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ColorParticleOption;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.world.attribute.EnvironmentAttribute;
import net.minecraft.world.attribute.EnvironmentAttributes;

import java.util.concurrent.ThreadLocalRandom;

/** Небо, туман, время суток, погода и частицы. Всё видно только вам. */
public final class Ambience {
    public static final String[] SKIES = {"как на сервере", "фиолетовое", "розовое", "бирюзовое", "космос"};
    private static final int[] SKY_COLORS = {0, 0xFF3B1E6E, 0xFFE58FBF, 0xFF1F8F99, 0xFF03030C};

    public static final String[] TIMES = {"как на сервере", "день", "утро", "ночь"};
    private static final float[] SUN_ANGLES = {0f, 0f, 285f, 180f};
    private static final int[] TIME_SKY = {0, 0xFF78A7FF, 0xFFA9B8E8, 0xFF02030A};
    private static final int[] TIME_FOG = {0, 0xFFC0D8FF, 0xFFE8B8A0, 0xFF05070F};

    public static final String[] WEATHERS = {"как на сервере", "ясно", "дождь", "гроза"};

    public static final String[] FOG_COLORS = {"обычный", "синий", "розовый", "зелёный", "чёрный"};
    private static final int[] FOG_VALUES = {0, 0xFF5A78C8, 0xFFE8A0C8, 0xFF4F9A6A, 0xFF0A0A0A};

    public static final String[] FOG_DISTANCES = {"обычная", "32", "64", "128", "256"};
    private static final float[] DISTANCE_VALUES = {0f, 32f, 64f, 128f, 256f};

    public static final String[] PARTICLES = {"нет", "снег", "сакура", "осень"};

    private static ClientLevel weatherLevel;
    private static float savedRain;
    private static float savedThunder;

    private Ambience() {
    }

    private static int index(int value, String[] names) {
        return Math.floorMod(value, names.length);
    }

    /** Вызывается из AttributeProbeMixin. Возвращает замену или исходное значение. */
    public static Object override(EnvironmentAttribute<?> attribute, Object original) {
        Config c = VasyulkaClient.config;
        ClientLevel level = Minecraft.getInstance().level;
        if (level == null) return original;
        boolean hasSky = level.dimensionType().hasSkyLight();
        int time = hasSky ? index(c.time, TIMES) : 0;
        int sky = hasSky ? index(c.sky, SKIES) : 0;
        int fog = index(c.fogColor, FOG_COLORS);
        int distance = index(c.fogDistance, FOG_DISTANCES);

        if (hasSky && c.shimmer) {
            if (attribute == EnvironmentAttributes.SKY_COLOR) return shimmer(0f);
            if (attribute == EnvironmentAttributes.FOG_COLOR && fog == 0) return shimmer(0.12f);
        }
        if (hasSky && c.stars && attribute == EnvironmentAttributes.STAR_BRIGHTNESS) return 1.0f;

        if (attribute == EnvironmentAttributes.SKY_COLOR) {
            if (sky != 0) return SKY_COLORS[sky];
            if (time != 0) return TIME_SKY[time];
        }
        if (attribute == EnvironmentAttributes.FOG_COLOR) {
            if (fog != 0) return FOG_VALUES[fog];
            if (sky != 0) return SKY_COLORS[sky];
            if (time != 0) return TIME_FOG[time];
        }
        if (distance != 0) {
            if (attribute == EnvironmentAttributes.FOG_START_DISTANCE) return DISTANCE_VALUES[distance] * 0.25f;
            if (attribute == EnvironmentAttributes.FOG_END_DISTANCE) return DISTANCE_VALUES[distance];
        }
        if (sky == 4 && attribute == EnvironmentAttributes.STAR_BRIGHTNESS) return 1.0f;
        if (time != 0) {
            float sun = SUN_ANGLES[time];
            if (attribute == EnvironmentAttributes.SUN_ANGLE) return sun;
            if (attribute == EnvironmentAttributes.STAR_ANGLE) return sun;
            if (attribute == EnvironmentAttributes.MOON_ANGLE) return (sun + 180f) % 360f;
            if (attribute == EnvironmentAttributes.STAR_BRIGHTNESS) return time == 3 ? 0.5f : 0.0f;
            if (attribute == EnvironmentAttributes.SKY_LIGHT_FACTOR) return time == 3 ? 0.24f : 1.0f;
            if (attribute == EnvironmentAttributes.SUNRISE_SUNSET_COLOR) return time == 2 ? 0x80FF9050 : 0;
        }
        return original;
    }

    /** Цвет, медленно переливающийся по кругу (полный круг примерно за 40 секунд). */
    private static int shimmer(float shift) {
        float hue = (System.currentTimeMillis() % 40_000L / 40_000f + shift) % 1f;
        return 0xFF000000 | java.awt.Color.HSBtoRGB(hue, 0.55f, 0.72f);
    }

    static void tick(Minecraft client) {
        weather(client.level);
        particles(client);
    }

    private static void weather(ClientLevel level) {
        int mode = index(VasyulkaClient.config.weather, WEATHERS);
        if (weatherLevel != null && weatherLevel != level) weatherLevel = null;
        if (mode == 0) {
            if (weatherLevel != null) {
                level.setRainLevel(savedRain);
                level.setThunderLevel(savedThunder);
                weatherLevel = null;
            }
            return;
        }
        if (weatherLevel == null) {
            savedRain = level.getRainLevel(1f);
            savedThunder = level.getThunderLevel(1f);
            weatherLevel = level;
        }
        level.setRainLevel(mode >= 2 ? 1f : 0f);
        level.setThunderLevel(mode == 3 ? 1f : 0f);
    }

    private static void particles(Minecraft client) {
        int mode = index(VasyulkaClient.config.particles, PARTICLES);
        if (mode == 0 || client.isPaused()) return;
        ParticleOptions particle = switch (mode) {
            case 1 -> ParticleTypes.SNOWFLAKE;
            case 2 -> ParticleTypes.CHERRY_LEAVES;
            default -> ColorParticleOption.create(ParticleTypes.TINTED_LEAVES, 0xFFD2691E);
        };
        ThreadLocalRandom random = ThreadLocalRandom.current();
        for (int i = 0; i < 6; i++) {
            double x = client.player.getX() + random.nextDouble(-16, 16);
            double y = client.player.getY() + random.nextDouble(3, 11);
            double z = client.player.getZ() + random.nextDouble(-16, 16);
            // В помещениях и пещерах ничего не падает.
            if (!client.level.canSeeSky(BlockPos.containing(x, y, z))) continue;
            client.level.addParticle(particle, x, y, z, 0.0, -0.04, 0.0);
        }
    }
}
