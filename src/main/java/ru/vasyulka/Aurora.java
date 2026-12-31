package ru.vasyulka;

import net.minecraft.client.Minecraft;
import net.minecraft.gizmos.GizmoStyle;
import net.minecraft.gizmos.Gizmos;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/** Небесные эффекты: ленты северного сияния и туманности. Видны только вам. */
public final class Aurora {
    private static final int SEGMENTS = 48;
    private static final int[] COLORS = {0x33FF99, 0x33DDFF, 0x9966FF};
    private static final int[] BAND_ALPHA = {0x38, 0x2C, 0x20, 0x16, 0x0C};
    private static final List<Puff> NEBULA = buildNebula();

    private record Puff(Vec3 direction, double size, int color) {
    }

    private Aurora() {
    }

    static void aurora(Minecraft client) {
        if (!client.level.dimensionType().hasSkyLight()) return;
        double seconds = System.currentTimeMillis() % 1_000_000L / 1000.0;
        double baseX = client.player.getX();
        double baseY = client.player.getY() + 40;
        double baseZ = client.player.getZ();

        for (int ribbon = 0; ribbon < COLORS.length; ribbon++) {
            Vec3 previous = point(baseX, baseY, baseZ, ribbon, 0, seconds);
            for (int i = 1; i <= SEGMENTS; i++) {
                Vec3 next = point(baseX, baseY, baseZ, ribbon, i, seconds);
                // Концы лент плавно гаснут.
                double fade = Math.sin(Math.PI * (i - 0.5) / SEGMENTS);
                double height = 4 + 1.5 * Math.sin(i * 0.5 + seconds + ribbon);
                for (int band = 0; band < BAND_ALPHA.length; band++) {
                    int color = band < 3 ? COLORS[ribbon] : COLORS[(ribbon + 2) % COLORS.length];
                    int alpha = (int) (BAND_ALPHA[band] * fade);
                    if (alpha < 3) continue;
                    quad(previous.add(0, band * height, 0), next.add(0, band * height, 0),
                            next.add(0, (band + 1) * height, 0), previous.add(0, (band + 1) * height, 0),
                            (alpha << 24) | color);
                }
                previous = next;
            }
        }
    }

    private static Vec3 point(double x, double y, double z, int ribbon, int i, double seconds) {
        double offset = (i - SEGMENTS / 2.0) * 4.0;
        double wave = Math.sin(i * 0.33 + seconds * 0.6 + ribbon * 2.0);
        return new Vec3(
                x + offset,
                y + ribbon * 7 + Math.sin(i * 0.2 + seconds * 0.4) * 4,
                z - 48 - ribbon * 18 + wave * 9);
    }

    private static List<Puff> buildNebula() {
        Random random = new Random(42);
        int[] colors = {0x8A3DD1, 0xD13D8F, 0x3D6BD1, 0x6B2FB8};
        List<Puff> puffs = new ArrayList<>();
        for (int cloud = 0; cloud < 6; cloud++) {
            double azimuth = cloud * Math.PI / 3 + random.nextDouble() * 0.5;
            double elevation = Math.toRadians(25 + random.nextInt(40));
            int color = colors[cloud % colors.length];
            for (int i = 0; i < 36; i++) {
                double a = azimuth + random.nextGaussian() * 0.17;
                double e = elevation + random.nextGaussian() * 0.07;
                puffs.add(new Puff(direction(a, e), 3 + random.nextDouble() * 8,
                        ((0x0C + random.nextInt(14)) << 24) | color));
            }
            for (int i = 0; i < 14; i++) {
                double a = azimuth + random.nextGaussian() * 0.25;
                double e = elevation + random.nextGaussian() * 0.12;
                puffs.add(new Puff(direction(a, e), 0.2 + random.nextDouble() * 0.25, 0xDDFFFFFF));
            }
        }
        return puffs;
    }

    private static Vec3 direction(double azimuth, double elevation) {
        return new Vec3(Math.cos(azimuth) * Math.cos(elevation), Math.sin(elevation),
                Math.sin(azimuth) * Math.cos(elevation));
    }

    static void nebula(Minecraft client) {
        if (!client.level.dimensionType().hasSkyLight()) return;
        Vec3 eye = new Vec3(client.player.getX(), client.player.getY() + 1.6, client.player.getZ());
        for (Puff puff : NEBULA) {
            Vec3 center = eye.add(puff.direction().scale(90));
            Vec3 right = puff.direction().cross(new Vec3(0, 1, 0)).normalize().scale(puff.size());
            Vec3 up = right.cross(puff.direction()).normalize().scale(puff.size() * 0.65);
            quad(center.subtract(right).subtract(up), center.add(right).subtract(up),
                    center.add(right).add(up), center.subtract(right).add(up), puff.color());
        }
    }

    private static void quad(Vec3 a, Vec3 b, Vec3 c, Vec3 d, int color) {
        Gizmos.rect(a, b, c, d, GizmoStyle.fill(color));
    }
}
