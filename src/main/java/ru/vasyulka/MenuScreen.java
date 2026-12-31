package ru.vasyulka;

import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** Меню на правый Shift: категории слева, карточки функций справа. */
public final class MenuScreen extends Screen {
    public static final String[] HANDS = {"обычные", "ниже", "компактные", "дальше"};

    private static final float W = 660;
    private static final float H = 380;
    private static final float SIDE = 156;
    private static final int WHITE = 0xFFFFFFFF;

    private enum Tab {
        VISUAL("Визуал"), SKY("Небо"), HUD("HUD"), HELP("Помощники"), FRIENDS("Друзья"), CONFIGS("Конфиги");

        final String title;

        Tab(String title) {
            this.title = title;
        }

        Item icon() {
            return switch (this) {
                case VISUAL -> Items.ENDER_EYE;
                case SKY -> Items.FEATHER;
                case HUD -> Items.ITEM_FRAME;
                case HELP -> Items.REDSTONE;
                case FRIENDS -> Items.COOKIE;
                case CONFIGS -> Items.WRITABLE_BOOK;
            };
        }
    }

    private record Hit(float x, float y, float w, float h, Runnable left, Runnable right) {
    }

    private static Tab tab = Tab.SKY;

    private final List<Hit> hits = new ArrayList<>();
    private KeyMapping waiting;
    private EditBox input;
    private int scroll;
    private int maxScroll;
    private float mouseX;
    private float mouseY;
    private float left;
    private float top;

    public MenuScreen() {
        super(Component.literal("Vasyulka Visuals"));
    }

    @Override
    protected void init() {
        input = new EditBox(font, 0, 0, 100, 10, Component.literal("Ввод"));
        input.setMaxLength(16);
        input.setResponder(value -> scroll = 0);
        // Ванильный виджет только принимает ввод, а текст рисуем сами своим шрифтом.
        if (tab != Tab.CONFIGS) addWidget(input);
    }

    @Override
    protected void setInitialFocus() {
        // Не фокусируем поле ввода сами, иначе правый Shift не закрывал бы меню.
    }

    @Override
    public void extractBackground(GuiGraphicsExtractor graphics, int guiMouseX, int guiMouseY, float delta) {
        // Без размытия: мир и HUD остаются видны вокруг меню.
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor graphics, int guiMouseX, int guiMouseY, float delta) {
        Draw d = new Draw(graphics);
        Theme theme = Theme.current();
        mouseX = d.fromGui(guiMouseX);
        mouseY = d.fromGui(guiMouseY);
        left = Math.round((d.width - W) / 2f);
        top = Math.round((Draw.HEIGHT - H) / 2f) + 8;
        hits.clear();

        d.begin();
        d.panel(left, top, W, H, theme.radius() + 4);
        sidebar(d, theme);
        header(d, theme);
        switch (tab) {
            case FRIENDS -> friends(d, theme);
            case CONFIGS -> configs(d, theme);
            default -> modules(d, theme);
        }
        d.end();
        super.extractRenderState(graphics, guiMouseX, guiMouseY, delta);
    }

    private void field(Draw d, Theme theme, float x, float centerY, float width, String hint) {
        String value = input.getValue();
        boolean empty = value.isEmpty() && !input.isFocused();
        String cursor = input.isFocused() && System.currentTimeMillis() / 500 % 2 == 0 ? "|" : "";
        d.text(d.fit(empty ? hint : value + cursor, width, 13, false), x, centerY, 13,
                empty ? theme.muted() : WHITE, false);
    }

    private boolean over(float x, float y, float w, float h) {
        return mouseX >= x && mouseX < x + w && mouseY >= y && mouseY < y + h;
    }

    private void hit(float x, float y, float w, float h, Runnable leftClick, Runnable rightClick) {
        hits.add(new Hit(x, y, w, h, leftClick, rightClick));
    }

    private void sidebar(Draw d, Theme theme) {
        d.round(left + 8, top + 8, SIDE - 12, H - 16, theme.radius(), 0x730A0B14);
        d.logo(left + 20, top + 23, theme.accent());
        d.text("МЕНЮ", left + 46, top + 30, 15, WHITE, true);
        float y = top + 54;
        for (Tab entry : Tab.values()) {
            boolean active = entry == tab;
            float x = left + 14;
            float w = SIDE - 24;
            if (active) d.round(x, y, w, 36, Math.min(9, theme.radius()), theme.accent(), theme.accent2());
            else if (over(x, y, w, 36)) d.round(x, y, w, 36, Math.min(9, theme.radius()), 0x18FFFFFF);
            d.item(new ItemStack(entry.icon()), x + 9, y + 10, 16);
            d.text(entry.title, x + 33, y + 18, 13, active ? theme.onAccent() : theme.muted(), active);
            hit(x, y, w, 36, () -> {
                tab = entry;
                scroll = 0;
                waiting = null;
                rebuildWidgets();
            }, null);
            y += 40;
        }
        d.text("ПКМ — назначить клавишу", left + 18, top + H - 24, 10, theme.muted(), false);
    }

    private void header(Draw d, Theme theme) {
        d.text(tab.title, left + SIDE + 14, top + 30, 16, WHITE, true);
        if (tab != Tab.CONFIGS && tab != Tab.FRIENDS) {
            d.round(left + W - 216, top + 14, 150, 30, Math.min(8, theme.radius()), theme.inset());
            d.round(left + W - 207, top + 25, 8, 8, 4, theme.muted());
            field(d, theme, left + W - 192, top + 29, 120, "Поиск");
            hit(left + W - 216, top + 14, 150, 30, () -> setFocused(input), null);
        }
        if (minecraft.player != null) {
            d.face(minecraft.player.getSkin().body().texturePath(), left + W - 52, top + 14, 30);
        }
    }

    private void modules(Draw d, Theme theme) {
        String query = input == null ? "" : input.getValue().trim().toLowerCase(Locale.ROOT);
        List<Modules.Module> list = new ArrayList<>();
        for (Modules.Module module : Modules.ALL) {
            boolean match = query.isEmpty()
                    ? module.category().name().equals(tab.name())
                    : module.name().toLowerCase(Locale.ROOT).contains(query);
            if (match) list.add(module);
        }

        float x = left + SIDE + 12;
        float y = top + 58;
        float column = (W - SIDE - 24 - 10) / 2f;
        boolean freelookCard = query.isEmpty() && tab == Tab.VISUAL;
        boolean styleRow = query.isEmpty() && tab == Tab.HUD;
        int cards = list.size() + (freelookCard ? 1 : 0);
        int visible = styleRow ? 4 : 5;
        int rows = (cards + 1) / 2;
        maxScroll = Math.max(0, rows - visible);
        scroll = Math.max(0, Math.min(scroll, maxScroll));

        for (int i = scroll * 2; i < cards && i < (scroll + visible) * 2; i++) {
            float cx = x + (i % 2) * (column + 10);
            float cy = y + (i / 2 - scroll) * 60;
            if (i < list.size()) {
                Modules.Module module = list.get(i);
                Boolean on = module.enabled() == null ? null : module.enabled().getAsBoolean();
                String value = module.value() == null ? null : module.value().get();
                card(d, theme, cx, cy, column, module.name(), value, on, module.key(), () -> {
                    module.action().run();
                    VasyulkaClient.config.save();
                });
            } else {
                card(d, theme, cx, cy, column, "Freelook", "держать", VasyulkaClient.config.freelook,
                        VasyulkaClient.freelookKey, () -> {
                            VasyulkaClient.config.freelook = !VasyulkaClient.config.freelook;
                            VasyulkaClient.config.save();
                        });
            }
        }

        if (styleRow) styles(d, theme, x, y + Math.min(rows, visible) * 60, W - SIDE - 24);
        if (maxScroll > 0) {
            float track = visible * 60 - 8;
            float thumb = track * visible / rows;
            d.round(left + W - 8, y + (track - thumb) * scroll / maxScroll, 3, thumb, 1.5f, theme.accent());
        }
        if (cards == 0) d.text("Ничего не найдено", x + 4, y + 16, 13, theme.muted(), false);
    }

    private void card(Draw d, Theme theme, float x, float y, float w, String name, String value, Boolean on,
                      KeyMapping key, Runnable action) {
        boolean active = Boolean.TRUE.equals(on);
        float radius = Math.min(11, theme.radius());
        int border = active ? Draw.alpha(theme.accent(), 0.6f) : over(x, y, w, 52) ? 0x40FFFFFF : 0x14FFFFFF;
        int cardTop = active ? Draw.mix(theme.cardTop(), theme.accent(), 0.12f) : theme.cardTop();
        int cardBottom = active ? Draw.mix(theme.cardBottom(), theme.accent(), 0.10f) : theme.cardBottom();
        d.box(x, y, w, 52, radius, border, cardTop, cardBottom);

        float textWidth = w - (on == null ? 52 : 96);
        d.text(d.fit(name, textWidth, 13, true), x + 12, y + 18, 13, WHITE, true);
        String bind = key.isUnbound() ? "нет бинда" : "бинд: " + key.getTranslatedKeyMessage().getString();
        String sub = waiting == key ? "нажми клавишу… Esc — убрать" : value == null ? bind : value + " · " + bind;
        d.text(d.fit(sub, textWidth, 11, false), x + 12, y + 37, 11,
                waiting == key ? theme.accent() : theme.muted(), false);

        Runnable startBinding = () -> waiting = key;
        hit(x, y, w, 52, action, startBinding);

        float dots = x + w - (on == null ? 36 : 76);
        if (over(dots, y + 14, 26, 24)) d.round(dots, y + 14, 26, 24, 6, 0x22FFFFFF);
        for (int i = 0; i < 3; i++) d.round(dots + 6 + i * 6, y + 24.5f, 3, 3, 1.5f, theme.muted());
        hit(dots, y + 14, 26, 24, startBinding, startBinding);
        if (on != null) d.toggle(x + w - 46, y + 16, active);
    }

    private void styles(Draw d, Theme theme, float x, float y, float w) {
        d.box(x, y, w, 52, Math.min(11, theme.radius()), 0x14FFFFFF, theme.cardTop(), theme.cardBottom());
        d.text("Стиль HUD", x + 12, y + 26, 13, WHITE, true);
        float buttonX = x + w - 8;
        for (int i = Theme.ALL.length - 1; i >= 0; i--) {
            int index = i;
            String name = Theme.ALL[i].name();
            boolean active = Theme.ALL[i] == theme;
            float width = d.textWidth(name, 12, true) + 26;
            buttonX -= width;
            d.round(buttonX, y + 10, width, 32, Math.min(8, theme.radius()), active ? theme.accent() : theme.inset());
            d.textCentered(name, buttonX + width / 2f, y + 26, 12, active ? theme.onAccent() : WHITE, active);
            hit(buttonX, y + 10, width, 32, () -> {
                VasyulkaClient.config.style = index;
                VasyulkaClient.config.save();
            }, null);
            buttonX -= 8;
        }
    }

    private void button(Draw d, Theme theme, String text, float x, float y, float w, boolean primary, Runnable action) {
        float radius = Math.min(8, theme.radius());
        d.round(x, y, w, 30, radius, primary ? theme.accent() : over(x, y, w, 30) ? 0x30FFFFFF : theme.inset());
        d.textCentered(text, x + w / 2f, y + 15, 12, primary ? theme.onAccent() : WHITE, true);
        hit(x, y, w, 30, action, null);
    }

    private void addFriend() {
        String nick = input.getValue().trim();
        if (nick.matches("[A-Za-z0-9_]{2,16}")) {
            VasyulkaClient.config.toggleFriend(nick);
            input.setValue("");
        }
    }

    private void friends(Draw d, Theme theme) {
        float x = left + SIDE + 12;
        float column = (W - SIDE - 24 - 10) / 2f;
        d.round(x, top + 58, 290, 30, Math.min(8, theme.radius()), theme.inset());
        field(d, theme, x + 14, top + 73, 260, "Ник друга");
        hit(x, top + 58, 290, 30, () -> setFocused(input), null);
        button(d, theme, "Добавить / убрать", x + 298, top + 58, W - SIDE - 24 - 298, true, this::addFriend);
        card(d, theme, x, top + 96, W - SIDE - 24, "Друг по прицелу", "смотри на игрока и нажми", null,
                VasyulkaClient.friendKey, () -> waiting = VasyulkaClient.friendKey);

        List<String> friends = VasyulkaClient.config.friends;
        int visible = 5;
        maxScroll = Math.max(0, (friends.size() + 1) / 2 - visible);
        scroll = Math.max(0, Math.min(scroll, maxScroll));
        for (int i = scroll * 2; i < friends.size() && i < (scroll + visible) * 2; i++) {
            String friend = friends.get(i);
            float cx = x + (i % 2) * (column + 10);
            float cy = top + 158 + (i / 2 - scroll) * 42;
            boolean online = minecraft.getConnection() != null && minecraft.getConnection().getPlayerInfo(friend) != null;
            d.round(cx, cy, column, 34, Math.min(8, theme.radius()), theme.cardTop(), theme.cardBottom());
            d.round(cx + 12, cy + 13, 8, 8, 4, online ? 0xFF7CF29C : 0xFF5A6078);
            d.text(d.fit(friend, column - 70, 13, false), cx + 30, cy + 17, 13, WHITE, false);
            d.textCentered("×", cx + column - 18, cy + 17, 16, 0xFFFF8A8A, true);
            hit(cx + column - 32, cy + 3, 28, 28, () -> VasyulkaClient.config.toggleFriend(friend), null);
        }
        if (friends.isEmpty()) d.text("Друзей пока нет", x + 4, top + 176, 13, theme.muted(), false);
    }

    private void configs(Draw d, Theme theme) {
        float x = left + SIDE + 12;
        float w = W - SIDE - 24;
        for (int slot = 1; slot <= 3; slot++) {
            int number = slot;
            float y = top + 58 + (slot - 1) * 70;
            boolean active = VasyulkaClient.config.slot == slot;
            d.box(x, y, w, 60, Math.min(11, theme.radius()),
                    active ? Draw.alpha(theme.accent(), 0.6f) : 0x14FFFFFF, theme.cardTop(), theme.cardBottom());
            d.text("Конфиг " + slot, x + 14, y + 22, 14, WHITE, true);
            d.text(active ? "активен, сохраняется сам" : "не выбран", x + 14, y + 42, 11,
                    active ? theme.accent() : theme.muted(), false);
            if (!active) {
                button(d, theme, "Загрузить", x + w - 224, y + 15, 92, true, () -> {
                    VasyulkaClient.config.save();
                    VasyulkaClient.config = Config.load(number);
                });
                button(d, theme, "Записать сюда", x + w - 124, y + 15, 112, false,
                        () -> VasyulkaClient.config.write(number));
            }
        }
        d.text("Команды серверов меняются в файле config/vasyulka-" + VasyulkaClient.config.slot + ".json",
                x + 4, top + 290, 11, theme.muted(), false);
    }

    private void bind(InputConstants.Key key) {
        waiting.setKey(key);
        KeyMapping.resetMapping();
        minecraft.options.save();
        waiting = null;
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        InputConstants.Key button = InputConstants.Type.MOUSE.getOrCreate(event.button());
        boolean primary = button.getName().equals("key.mouse.left");
        boolean secondary = button.getName().equals("key.mouse.right");
        if (waiting != null) {
            // Колесо и боковые кнопки тоже можно назначить.
            if (!primary && !secondary) bind(button);
            else waiting = null;
            return true;
        }
        for (int i = hits.size() - 1; i >= 0; i--) {
            Hit hit = hits.get(i);
            if (!over(hit.x(), hit.y(), hit.w(), hit.h())) continue;
            Runnable action = secondary ? hit.right() : primary ? hit.left() : null;
            if (action != null) {
                setFocused(null);
                action.run();
                return true;
            }
        }
        return super.mouseClicked(event, doubleClick);
    }

    @Override
    public boolean mouseScrolled(double x, double y, double scrollX, double scrollY) {
        scroll = Math.max(0, Math.min(maxScroll, scroll - (int) Math.signum(scrollY)));
        return true;
    }

    @Override
    public boolean keyPressed(KeyEvent event) {
        InputConstants.Key key = InputConstants.getKey(event);
        if (waiting != null) {
            bind(key.getName().equals("key.keyboard.escape") ? InputConstants.UNKNOWN : key);
            return true;
        }
        boolean enter = key.getName().equals("key.keyboard.enter") || key.getName().equals("key.keyboard.keypad.enter");
        if (enter && tab == Tab.FRIENDS) {
            addFriend();
            return true;
        }
        if (VasyulkaClient.menuKey.matches(event) && !input.isFocused()) {
            onClose();
            return true;
        }
        return super.keyPressed(event);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
