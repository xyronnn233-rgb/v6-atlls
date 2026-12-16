package atalass.client;

import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;

/** Панель KitSort в стиле клиента. Состояние лежит в самом моде, экран только им управляет. */
public class KitScreen extends StyledScreen {
    private static final String[] BIND_LABELS = {"Сортировка", "Авторежим", "Отметить сундук"};

    private final Object ks;
    private int waiting = -1;

    public KitScreen() {
        super("KitSort", "сортировка китов по сундукам", 262, 216);
        this.ks = Mods.entrypoint("modforcliend");
    }

    public static void open() {
        show(new KitScreen());
    }

    @Override
    protected void content(GuiGraphics g, int mx, int my, int x, int y) {
        int fx = x + 14;
        int inner = pw - 28;
        if (ks == null) {
            Ui.text(g, font, "Мод KitSort не найден", fx, y + 50, Ui.ca(Ui.BAD, e));
            return;
        }

        boolean sort = Refl.getBool(ks, "enabled");
        boolean bot = Refl.getBool(ks, "bot");
        switchRow(g, "Авто сортировка", fx, y + 46, inner, sort, mx, my,
                () -> Refl.call(ks, "setSort", new Class<?>[]{boolean.class}, !Refl.getBool(ks, "enabled")));
        switchRow(g, "Авторежим", fx, y + 70, inner, bot, mx, my,
                () -> Refl.call(ks, "setBot", new Class<?>[]{boolean.class}, !Refl.getBool(ks, "bot")));

        label(g, "Бинды", fx, y + 100);
        for (int i = 0; i < 3; i++) {
            int ry = y + 112 + i * 26;
            boolean wait = waiting == i;
            Ui.rr(g, fx, ry, inner, 22, 6, Ui.ca(Ui.ROW, e));
            Ui.text(g, font, BIND_LABELS[i], fx + 10, ry + 7, Ui.ca(Ui.TEXT, e));

            int code = Mods.kitGet(i);
            String name = wait ? "..." : keyName(code);
            int bw = Math.max(48, Ui.width(font, name) + 18);
            int bx = fx + inner - bw - 4;
            float v = hv("kb:" + i, wait || Ui.inside(mx, my, bx, ry + 3, bw, 16));
            if (wait) {
                Ui.glow(g, bx, ry + 3, bw, 16, 5, Ui.ACCENT, e * 0.8f);
            }
            Ui.rr(g, bx, ry + 3, bw, 16, 5, Ui.ca(wait ? Ui.ACCENT : Ui.mix(Ui.FIELD, Ui.SELECTED, v), e));
            int col = wait ? Ui.ON_ACCENT : (code <= 0 ? Ui.DIM : Ui.ACCENT_LIGHT);
            Ui.text(g, font, name, bx + (bw - Ui.width(font, name)) / 2, ry + 7, Ui.ca(col, e));
            final int which = i;
            hits.add(new Hit(bx, ry + 3, bw, 16, () -> waiting = which));
        }

        Ui.text(g, font, waiting >= 0 ? "Нажми клавишу   Del: убрать" : "Esc: закрыть", fx, y + ph - 14,
                Ui.ca(Ui.DIM, e));
    }

    private static String keyName(int code) {
        if (code <= 0) return "нет";
        return InputConstants.Type.KEYSYM.getOrCreate(code).getDisplayName().getString();
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        waiting = -1;
        return super.mouseClicked(event, doubleClick);
    }

    @Override
    public boolean keyPressed(KeyEvent event) {
        if (waiting >= 0) {
            int key = event.key();
            if (key != 256) {
                Mods.kitSet(waiting, key == 261 || key == 259 ? 0 : key);
            }
            waiting = -1;
            return true;
        }
        return super.keyPressed(event);
    }
}
