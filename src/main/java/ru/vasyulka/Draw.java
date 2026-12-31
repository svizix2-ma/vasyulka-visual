package ru.vasyulka;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.FontDescription;
import net.minecraft.network.chat.Style;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;

import java.util.HashMap;
import java.util.Map;

/**
 * Рисование в "макетных" пикселях: высота экрана всегда 720, поэтому интерфейс выглядит одинаково
 * при любом масштабе GUI. Внутри всё переводится в настоящие пиксели окна.
 */
public final class Draw {
    public static final int HEIGHT = 720;
    private static final int[] FONT_SIZES = {13, 16, 20, 26, 34};
    private static final Map<String, Style> STYLES = new HashMap<>();
    private static final Identifier CORNERS = Identifier.fromNamespaceAndPath("vasyulka", "textures/gui/round.png");
    private static final int MAX_RADIUS = 64;

    public final GuiGraphicsExtractor g;
    public final float scale;
    public final int width;
    private final float guiScale;

    public Draw(GuiGraphicsExtractor graphics) {
        var window = Minecraft.getInstance().getWindow();
        this.g = graphics;
        this.scale = Math.max(1, window.getHeight()) / (float) HEIGHT;
        this.width = Math.round(window.getWidth() / scale);
        this.guiScale = (float) window.getGuiScale();
    }

    public void begin() {
        g.pose().pushMatrix();
        g.pose().scale(1f / guiScale, 1f / guiScale);
    }

    public void end() {
        g.pose().popMatrix();
    }

    /** Координата мыши из координат GUI в макетные. */
    public float fromGui(int value) {
        return value * guiScale / scale;
    }

    private int px(float value) {
        return Math.round(value * scale);
    }

    public static int alpha(int color, float multiplier) {
        int a = Math.round((color >>> 24) * Math.max(0f, Math.min(1f, multiplier)));
        return (a << 24) | (color & 0xFFFFFF);
    }

    public static int mix(int first, int second, float t) {
        int result = 0;
        for (int shift = 0; shift <= 24; shift += 8) {
            int a = (first >>> shift) & 0xFF;
            int b = (second >>> shift) & 0xFF;
            result |= (Math.round(a + (b - a) * t) & 0xFF) << shift;
        }
        return result;
    }

    public void fill(float x, float y, float w, float h, int color) {
        g.fill(px(x), px(y), px(x + w), px(y + h), color);
    }

    public void round(float x, float y, float w, float h, float radius, int color) {
        round(x, y, w, h, radius, color, color);
    }

    /** Прямоугольник со скруглёнными углами, сглаженными краями и вертикальным градиентом. */
    public void round(float x, float y, float w, float h, float radius, int top, int bottom) {
        fillRound(px(x), px(y), px(x + w), px(y + h), px(radius), top, bottom);
    }

    /**
     * Скруглённый прямоугольник из семи кусков: три полосы и четыре картинки-уголка.
     * Кусков мало, поэтому HUD не нагружает отрисовку.
     */
    private void fillRound(int x1, int y1, int x2, int y2, int radius, int top, int bottom) {
        int width = x2 - x1;
        int height = y2 - y1;
        if (width <= 0 || height <= 0) return;
        int r = Math.max(0, Math.min(radius, Math.min(MAX_RADIUS, Math.min(width, height) / 2)));
        if (r == 0) {
            band(x1, y1, x2, y2, top, bottom);
            return;
        }
        int upper = mix(top, bottom, r / (float) height);
        int lower = mix(top, bottom, (height - r) / (float) height);
        band(x1 + r, y1, x2 - r, y1 + r, top, upper);
        band(x1, y1 + r, x2, y2 - r, upper, lower);
        band(x1 + r, y2 - r, x2 - r, y2, lower, bottom);
        int topCorner = mix(top, upper, 0.5f);
        int bottomCorner = mix(lower, bottom, 0.5f);
        corner(x1, y1, 0, 0, r, topCorner);
        corner(x2 - r, y1, r, 0, r, topCorner);
        corner(x1, y2 - r, 0, r, r, bottomCorner);
        corner(x2 - r, y2 - r, r, r, r, bottomCorner);
    }

    private void band(int x1, int y1, int x2, int y2, int top, int bottom) {
        if (x2 <= x1 || y2 <= y1) return;
        if (top == bottom) g.fill(x1, y1, x2, y2, top);
        else g.fillGradient(x1, y1, x2, y2, top, bottom);
    }

    /** Круги всех радиусов лежат в одной картинке в ряд, круг радиуса r начинается с x = r * (r - 1). */
    private void corner(int x, int y, int dx, int dy, int r, int color) {
        g.blit(RenderPipelines.GUI_TEXTURED, CORNERS, x, y, r * (r - 1) + dx, dy, r, r,
                MAX_RADIUS * (MAX_RADIUS + 1), 2 * MAX_RADIUS, color);
    }

    /** Карточка с рамкой в один пиксель. */
    public void box(float x, float y, float w, float h, float radius, int border, int top, int bottom) {
        int x1 = px(x), y1 = px(y), x2 = px(x + w), y2 = px(y + h), r = px(radius);
        fillRound(x1, y1, x2, y2, r, border, border);
        fillRound(x1 + 1, y1 + 1, x2 - 1, y2 - 1, Math.max(0, r - 1), top, bottom);
    }

    /** Панель с мягкой тенью в стиле текущей темы. */
    public void panel(float x, float y, float w, float h, float radius) {
        Theme theme = Theme.current();
        for (int i = 3; i >= 1; i--) {
            round(x - i * 3, y - i * 3 + 7, w + i * 6, h + i * 6, radius + i * 3, 0x14000000);
        }
        box(x, y, w, h, radius, theme.border(), theme.bgTop(), theme.bgBottom());
    }

    private static int raster(float target) {
        int best = FONT_SIZES[0];
        for (int size : FONT_SIZES) {
            if (Math.abs(size - target) < Math.abs(best - target)) best = size;
        }
        return best;
    }

    private static Component styled(String text, int raster, boolean bold) {
        String font = (bold ? "bold_" : "medium_") + raster;
        Style style = STYLES.computeIfAbsent(font, name -> Style.EMPTY.withFont(
                new FontDescription.Resource(Identifier.fromNamespaceAndPath("vasyulka", name))));
        return Component.literal(text).withStyle(style);
    }

    private float textScale(float size, int raster) {
        float target = size * scale;
        // Если подходящий размер шрифта есть, рисуем пиксель в пиксель: так буквы чётче.
        return Math.abs(raster - target) / target < 0.2f ? raster / 11f : target / 11f;
    }

    public float textWidth(String text, float size, boolean bold) {
        int raster = raster(size * scale);
        return Minecraft.getInstance().font.width(styled(text, raster, bold)) * textScale(size, raster) / scale;
    }

    /** x — левый край, centerY — середина строки. */
    public void text(String text, float x, float centerY, float size, int color, boolean bold) {
        int raster = raster(size * scale);
        float k = textScale(size, raster);
        g.pose().pushMatrix();
        g.pose().translate(px(x), Math.round(centerY * scale - 3f * k));
        g.pose().scale(k, k);
        g.text(Minecraft.getInstance().font, styled(text, raster, bold), 0, 0, color, false);
        g.pose().popMatrix();
    }

    public void textRight(String text, float right, float centerY, float size, int color, boolean bold) {
        text(text, right - textWidth(text, size, bold), centerY, size, color, bold);
    }

    public void textCentered(String text, float center, float centerY, float size, int color, boolean bold) {
        text(text, center - textWidth(text, size, bold) / 2f, centerY, size, color, bold);
    }

    /** Обрезает строку, чтобы она помещалась по ширине. */
    public String fit(String text, float maxWidth, float size, boolean bold) {
        if (textWidth(text, size, bold) <= maxWidth) return text;
        int length = text.length();
        while (length > 0 && textWidth(text.substring(0, length) + "…", size, bold) > maxWidth) length--;
        return text.substring(0, length) + "…";
    }

    public void item(ItemStack stack, float x, float y, float size) {
        if (stack.isEmpty()) return;
        float k = size * scale / 16f;
        g.pose().pushMatrix();
        g.pose().translate(px(x), px(y));
        g.pose().scale(k, k);
        g.item(stack, 0, 0);
        g.pose().popMatrix();
    }

    /** Лицо игрока из его скина (вместе со слоем шапки). */
    public void face(Identifier skin, float x, float y, float size) {
        int side = px(size);
        g.blit(RenderPipelines.GUI_TEXTURED, skin, px(x), px(y), 8f, 8f, side, side, 8, 8, 64, 64);
        g.blit(RenderPipelines.GUI_TEXTURED, skin, px(x), px(y), 40f, 8f, side, side, 8, 8, 64, 64);
    }

    public void toggle(float x, float y, boolean on) {
        Theme theme = Theme.current();
        if (on) {
            round(x, y, 36, 20, 10, theme.accent2(), theme.accent());
            round(x + 19, y + 3, 14, 14, 7, 0xFFFFFFFF);
        } else {
            round(x, y, 36, 20, 10, theme.inset());
            round(x + 3, y + 3, 14, 14, 7, 0xFF8D94AC);
        }
    }

    /** Фирменный значок: двойная галочка. */
    public void logo(float x, float y, int color) {
        for (int i = 0; i < 14; i++) {
            fill(x + i * 0.6f, y + i, 2.6f, 1.2f, color);
            fill(x + 16 - i * 0.6f, y + i, 2.6f, 1.2f, color);
        }
        for (int i = 0; i < 7; i++) {
            fill(x + 5 + i * 0.6f, y + i, 2f, 1.2f, color);
            fill(x + 12 - i * 0.6f, y + i, 2f, 1.2f, color);
        }
    }
}
