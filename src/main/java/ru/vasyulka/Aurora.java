package ru.vasyulka;

import net.minecraft.client.Minecraft;
import net.minecraft.gizmos.GizmoStyle;
import net.minecraft.gizmos.Gizmos;
import net.minecraft.world.phys.Vec3;

/** Северное сияние: три волнистые полупрозрачные ленты над игроком. */
public final class Aurora {
    private static final int SEGMENTS = 40;
    private static final int[] LOW = {0x3033FF99, 0x2833DDFF, 0x2266FFAA};
    private static final int[] HIGH = {0x14AA55FF, 0x127744FF, 0x10CC66FF};

    private Aurora() {
    }

    static void tick(Minecraft client) {
        if (client.isPaused() || !client.level.dimensionType().hasSkyLight()) return;
        double seconds = System.currentTimeMillis() % 1_000_000L / 1000.0;
        double baseX = client.player.getX();
        double baseY = client.player.getY() + 45;
        double baseZ = client.player.getZ();

        for (int ribbon = 0; ribbon < LOW.length; ribbon++) {
            Vec3 previous = point(baseX, baseY, baseZ, ribbon, 0, seconds);
            for (int i = 1; i <= SEGMENTS; i++) {
                Vec3 next = point(baseX, baseY, baseZ, ribbon, i, seconds);
                band(previous, next, 0, 8, LOW[ribbon]);
                band(previous, next, 8, 20, HIGH[ribbon]);
                previous = next;
            }
        }
    }

    private static Vec3 point(double x, double y, double z, int ribbon, int i, double seconds) {
        double offset = (i - SEGMENTS / 2.0) * 5.0;
        double wave = Math.sin(i * 0.35 + seconds * 0.6 + ribbon * 2.0);
        return new Vec3(
                x + offset,
                y + ribbon * 6 + Math.sin(i * 0.2 + seconds * 0.4) * 4,
                z - 50 - ribbon * 18 + wave * 9);
    }

    private static void band(Vec3 a, Vec3 b, double from, double to, int color) {
        Gizmos.rect(
                a.add(0, from, 0),
                b.add(0, from, 0),
                b.add(0, to, 0),
                a.add(0, to, 0),
                GizmoStyle.fill(color));
    }
}
