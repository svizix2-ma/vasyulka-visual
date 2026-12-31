package ru.vasyulka;

/** Три стиля HUD и меню. Цвета в формате ARGB. */
public record Theme(String name, int accent, int accent2, int onAccent, int bgTop, int bgBottom, int border,
                    int cardTop, int cardBottom, int inset, int muted, float radius) {
    public static final Theme[] ALL = {
            new Theme("Glass", 0xFF6EF0D6, 0xFF4FD4B9, 0xFF08202A, 0xF0222538, 0xF0131420, 0x22FFFFFF,
                    0xFF2A2E45, 0xFF222538, 0xFF12131F, 0xFFB9C1D6, 12f),
            new Theme("Тёмный", 0xFFFFB454, 0xFFE89A35, 0xFF1A1206, 0xF5171717, 0xF50E0E0E, 0x2AFFFFFF,
                    0xFF211F1B, 0xFF1B1916, 0xFF0A0A0A, 0xFFB9B3A8, 4f),
            new Theme("Космос", 0xFFF49AD8, 0xFFC873E8, 0xFF240A2E, 0xF02C1854, 0xF0140A2A, 0x607C4DBA,
                    0xFF322060, 0xFF271849, 0xFF140A2A, 0xFFCDBDEB, 16f)
    };

    public static Theme current() {
        return ALL[Math.floorMod(VasyulkaClient.config.style, ALL.length)];
    }
}
