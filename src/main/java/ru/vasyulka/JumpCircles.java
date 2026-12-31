package ru.vasyulka;

import net.minecraft.client.Minecraft;
import net.minecraft.gizmos.GizmoStyle;
import net.minecraft.gizmos.Gizmos;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;

/** Расходящееся кольцо под ногами при прыжке. */
public final class JumpCircles {
    private static final int LIFE = 14;
    private static final List<Circle> CIRCLES = new ArrayList<>();
    private static boolean wasOnGround;

    private static final class Circle {
        final Vec3 center;
        int age;

        Circle(Vec3 center) {
            this.center = center;
        }
    }

    private JumpCircles() {
    }

    static void tick(Minecraft client) {
        boolean onGround = client.player.onGround();
        if (VasyulkaClient.config.jumpCircles && wasOnGround && !onGround
                && client.player.getDeltaMovement().y > 0.1) {
            CIRCLES.add(new Circle(new Vec3(client.player.getX(), Math.floor(client.player.getY() * 16) / 16 + 0.03,
                    client.player.getZ())));
        }
        wasOnGround = onGround;

        CIRCLES.removeIf(circle -> ++circle.age > LIFE);
        for (Circle circle : CIRCLES) {
            double outer = 0.35 + circle.age * 0.09;
            double inner = outer - 0.09;
            int alpha = 220 * (LIFE - circle.age + 1) / LIFE;
            int color = (alpha << 24) | (Theme.current().accent() & 0xFFFFFF);
            for (int i = 0; i < 28; i++) {
                double a = i * Math.PI * 2 / 28;
                double b = (i + 1) * Math.PI * 2 / 28;
                Gizmos.rect(point(circle.center, a, inner), point(circle.center, b, inner),
                        point(circle.center, b, outer), point(circle.center, a, outer), GizmoStyle.fill(color));
            }
        }
    }

    private static Vec3 point(Vec3 center, double angle, double radius) {
        return center.add(Math.cos(angle) * radius, 0, Math.sin(angle) * radius);
    }
}
