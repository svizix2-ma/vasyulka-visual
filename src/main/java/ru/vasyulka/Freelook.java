package ru.vasyulka;

import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.util.Mth;

/** Пока клавиша зажата, мышь крутит только камеру, персонаж бежит как бежал. */
public final class Freelook {
    private static boolean active;
    private static CameraType previous;
    private static float yawOffset;
    private static float pitchOffset;

    private Freelook() {
    }

    static void tick(Minecraft client, boolean held) {
        boolean wanted = held && client.player != null;
        if (wanted && !active) {
            previous = client.options.getCameraType();
            client.options.setCameraType(CameraType.THIRD_PERSON_BACK);
            active = true;
        } else if (!wanted && active) {
            active = false;
            yawOffset = 0;
            pitchOffset = 0;
            client.options.setCameraType(previous);
        }
    }

    public static boolean isActive() {
        return active;
    }

    public static float yawOffset() {
        return yawOffset;
    }

    public static float pitchOffset() {
        return pitchOffset;
    }

    public static void turn(double x, double y) {
        yawOffset += (float) x * 0.15f;
        pitchOffset = Mth.clamp(pitchOffset + (float) y * 0.15f, -90f, 90f);
    }
}
