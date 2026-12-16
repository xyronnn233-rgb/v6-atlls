package atalass.client;

import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Меню клиента: бирюзово-чёрная панель со свечением, слева категории, справа моды, описание и бинды. */
public class ClickGui extends Screen {
    private static final String BINDS_PAGE = "Бинды";
    private static final int SIDEBAR = 104;

    private static String page = Registry.CATEGORIES[0];
    private static Module selected;

    private float scroll;
    private float scrollTarget;
    private int contentHeight;
    private Bind listening;

    private long openAt;
    private long closeAt;
    private long pageAt;
    private long lastFrame;
    private long nowNs;
    private boolean closing;
    private float k = 0.2f;
    private float frameA = 1f;
    private float curA = 1f;
    private final Map<String, Float> hov = new HashMap<>();

    private record Hit(int x, int y, int w, int h, Runnable action, boolean scrolled) {
    }

    private final List<Hit> hits = new ArrayList<>();
    /** Начало содержимого (со сдвигом анимации) и неподвижная область обрезки. */
    private int cx, cy, cw, ch;
    private int ax, ay;

    public ClickGui() {
        super(Component.literal("Atalass"));
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    // ---------- отрисовка ----------

    @Override
    public void render(GuiGraphics g, int mx, int my, float delta) {
        long now = System.nanoTime();
        nowNs = now;
        if (openAt == 0) openAt = now;
        float dt = lastFrame == 0 ? 0.016f : Math.min(0.05f, (now - lastFrame) / 1e9f);
        lastFrame = now;
        k = 1f - (float) Math.exp(-dt * 16f);

        float e;
        float raw;
        if (closing) {
            float t = (now - closeAt) / (Ui.CLOSE_MS * 1e6f);
            if (t >= 1f) {
                onClose();
                return;
            }
            e = 1f - Ui.ease(t);
            raw = 1f - t;
        } else {
            raw = (now - openAt) / (Ui.OPEN_MS * 1e6f);
            e = Ui.ease(raw);
        }
        frameA = e;
        curA = e;
        hits.clear();

        Ui.backdrop(g, width, height, e, now);

        int pw = Math.min(Math.max(320, (int) (width * 0.50f)), 430);
        pw = Math.min(pw, width - 16);
        int ph = Math.min(Math.max(210, (int) (height * 0.60f)), 280);
        ph = Math.min(ph, height - 16);
        int ox = (width - pw) / 2;
        int oy = (height - ph) / 2;

        var pose = g.pose();
        pose.pushMatrix();
        float cxm = width / 2f;
        float cym = height / 2f;
        float s = 0.90f + 0.10f * (closing ? e : Ui.back(raw));
        pose.translate(cxm, cym + (1f - e) * 12f);
        pose.scale(s, s);
        pose.translate(-cxm, -cym);

        float p = 0.7f + 0.3f * Ui.pulse(now, 3.5f);
        Ui.glow(g, ox, oy, pw, ph, 9, Ui.ACCENT, e * p);
        Ui.frame(g, ox, oy, pw, ph, 9, Ui.ca(Ui.PANEL, e), Ui.ca(Ui.PANEL_EDGE, e));
        Ui.shimmer(g, ox + 12, oy + 1, pw - 24, now, e);
        g.fill(ox + SIDEBAR, oy + 12, ox + SIDEBAR + 1, oy + ph - 12, Ui.ca(0x2219E6C8, e));

        // шапка сайдбара: название клиента
        Ui.title(g, font, "ATALASS", ox + 13, oy + 10, 1.5f, Ui.ACCENT_LIGHT, e);
        Ui.bold(g, font, "CLIENT", ox + 14, oy + 27, Ui.ca(Ui.TEXT, e));
        Ui.text(g, font, "v1.0", ox + 14 + Ui.boldWidth(font, "CLIENT") + 5, oy + 27, Ui.ca(Ui.DIM, e));

        int y = oy + 46;
        Ui.text(g, font, "МОДУЛИ", ox + 13, y, Ui.ca(Ui.DIM, e));
        y += 12;
        for (String cat : Registry.CATEGORIES) {
            y = sideItem(g, cat, ox + 8, y, SIDEBAR - 16, mx, my);
        }
        y += 5;
        Ui.text(g, font, "КЛИЕНТ", ox + 13, y, Ui.ca(Ui.DIM, e));
        y += 12;
        sideItem(g, BINDS_PAGE, ox + 8, y, SIDEBAR - 16, mx, my);
        Ui.text(g, font, "Esc: закрыть", ox + 13, oy + ph - 14, Ui.ca(Ui.DIM, e));

        // содержимое
        ax = ox + SIDEBAR + 12;
        ay = oy + 12;
        cw = pw - SIDEBAR - 24;
        ch = ph - 24;
        float pe = pageAt == 0 ? 1f : Ui.ease((now - pageAt) / 220e6f);
        curA = e * pe;
        cx = ax + (int) ((1f - pe) * 12f);

        scroll += (scrollTarget - scroll) * k;
        int sc = Math.round(scroll);
        cy = ay - sc;

        g.enableScissor(ax, ay, ax + cw, ay + ch);
        int endY;
        if (BINDS_PAGE.equals(page)) {
            endY = drawBindsPage(g, mx, my);
        } else if (selected != null) {
            endY = drawDetail(g, mx, my, selected);
        } else {
            endY = drawModuleList(g, mx, my);
        }
        g.disableScissor();
        contentHeight = endY - (ay - sc);
        int maxScroll = Math.max(0, contentHeight - ch);
        scrollTarget = Math.max(0, Math.min(scrollTarget, maxScroll));

        if (maxScroll > 0) {
            int thumb = Math.max(16, ch * ch / contentHeight);
            int ty = ay + (int) ((ch - thumb) * (scrollTarget / (float) maxScroll));
            Ui.rr(g, ax + cw + 3, ty, 3, thumb, 1, Ui.ca(Ui.ACCENT, e * 0.85f));
        }
        pose.popMatrix();
    }

    private int sideItem(GuiGraphics g, String label, int x, int y, int w, int mx, int my) {
        boolean active = label.equals(page);
        float v = active ? 1f : hv("s:" + label, Ui.inside(mx, my, x, y, w, 17));
        float a = hv("sa:" + label, active);
        int bg = Ui.mix(0x00123A38, Ui.mix(Ui.ROW_HOVER, Ui.SELECTED, a), Math.max(v, a));
        Ui.rr(g, x, y, w, 17, 5, Ui.ca(bg, frameA));
        if (a > 0.02f) {
            Ui.glow(g, x + 2, y + 4, 3, 9, 1, Ui.ACCENT, frameA * a * 0.9f);
            Ui.rr(g, x + 2, y + 4, 3, 9, 1, Ui.ca(Ui.ACCENT, frameA * a));
        }
        Ui.text(g, font, label, x + 12 + (int) (v * 2f), y + 5, Ui.ca(Ui.mix(Ui.DIM, Ui.TEXT, v), frameA));
        hits.add(new Hit(x, y, w, 17, () -> go(label, null), false));
        return y + 19;
    }

    /** 0..1: плавное появление i-го элемента списка после смены страницы. */
    private float stagger(int i) {
        long base = pageAt == 0 ? openAt : pageAt;
        return Ui.ease((nowNs - base - i * 45_000_000L) / 220e6f);
    }

    private int drawModuleList(GuiGraphics g, int mx, int my) {
        int y = cy;
        Ui.bold(g, font, page, cx, y, c(Ui.TEXT));
        y += 16;
        int i = 0;
        for (Module m : Registry.MODULES) {
            if (!m.category.equals(page)) continue;
            float st = stagger(i++);
            float save = curA;
            curA = save * st;
            int x = cx + (int) ((1f - st) * 16f);
            boolean over = Ui.inside(mx, my, x, y, cw, 32) && inContent(mx, my);
            float v = hv("m:" + m.id, over);
            Ui.rr(g, x, y, cw, 32, 7, c(Ui.mix(Ui.ROW, Ui.ROW_HOVER, v)));
            Ui.rr(g, x + 1, y + 7, 2, 18, 1, c(Ui.mix(Ui.ACCENT_DEEP, Ui.ACCENT, v)));
            Ui.bold(g, font, m.name, x + 11, y + 5, c(Ui.ACCENT_LIGHT));
            t(g, Ui.trim(font, m.shortDesc, cw - 40), x + 11, y + 18, Ui.DIM);
            t(g, ">", x + cw - 13 + (int) (v * 3f), y + 12, Ui.mix(Ui.DIM, Ui.ACCENT_LIGHT, v));
            hits.add(new Hit(x, y, cw, 32, () -> go(page, m), true));
            curA = save;
            y += 37;
        }
        return y;
    }

    private int drawDetail(GuiGraphics g, int mx, int my, Module m) {
        int y = cy;
        button(g, "< Назад", cx, y, 60, 17, mx, my, () -> go(page, null), false);
        Ui.bold(g, font, m.name, cx + 70, y + 5, c(Ui.ACCENT_LIGHT));
        y += 28;

        Ui.bold(g, font, "Как пользоваться", cx, y, c(Ui.TEXT));
        y += 14;
        y = wrapped(g, m.howTo, cx, y, cw, Ui.DIM);
        y += 8;

        if (!m.commands.isEmpty()) {
            Ui.bold(g, font, "Команды", cx, y, c(Ui.TEXT));
            y += 14;
            for (String cmd : m.commands) {
                Ui.rr(g, cx, y, cw, 18, 5, c(Ui.ROW));
                t(g, Ui.trim(font, cmd, cw - 16), cx + 8, y + 5, Ui.DIM);
                y += 21;
            }
            y += 6;
        }

        if (m.open != null) {
            button(g, m.openLabel, cx, y, Math.min(cw, 200), 21, mx, my, m.open, true);
            y += 30;
        }

        if (!m.binds.isEmpty()) {
            Ui.bold(g, font, "Бинды", cx, y, c(Ui.TEXT));
            y += 14;
            for (Bind b : m.binds) {
                y = bindRow(g, b, y, mx, my, cx);
            }
        }
        return y + 4;
    }

    private int drawBindsPage(GuiGraphics g, int mx, int my) {
        int y = cy;
        Ui.bold(g, font, "Бинды", cx, y, c(Ui.TEXT));
        y += 14;
        t(g, "Клик по клавише, затем нажми новую. Delete: убрать.", cx, y, Ui.DIM);
        y += 17;
        int i = 0;
        for (Bind b : Registry.allBinds()) {
            float st = stagger(i++);
            float save = curA;
            curA = save * st;
            y = bindRow(g, b, y, mx, my, cx + (int) ((1f - st) * 16f));
            curA = save;
        }
        return y + 4;
    }

    private int bindRow(GuiGraphics g, Bind b, int y, int mx, int my, int x0) {
        Ui.rr(g, x0, y, cw, 25, 6, c(Ui.ROW));
        t(g, Ui.trim(font, b.label, cw - 86), x0 + 10, y + 9, Ui.TEXT);
        boolean wait = listening == b;
        String name = wait ? "..." : keyName(b.get.getAsInt());
        int bw = Math.max(48, Ui.width(font, name) + 18);
        int bx = x0 + cw - bw - 5;
        boolean over = Ui.inside(mx, my, bx, y + 4, bw, 17) && inContent(mx, my);
        float v = hv("b:" + b.id, over || wait);
        if (wait) {
            Ui.glow(g, bx, y + 4, bw, 17, 5, Ui.ACCENT, curA * 0.8f);
        }
        int fill = wait ? Ui.ACCENT : Ui.mix(Ui.FIELD, Ui.SELECTED, v);
        Ui.rr(g, bx, y + 4, bw, 17, 5, c(fill));
        int col = wait ? Ui.ON_ACCENT : (b.get.getAsInt() <= 0 ? Ui.DIM : Ui.ACCENT_LIGHT);
        t(g, name, bx + (bw - Ui.width(font, name)) / 2, y + 9, col);
        hits.add(new Hit(bx, y + 4, bw, 17, () -> listening = b, true));
        return y + 29;
    }

    // ---------- ввод ----------

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        double mx = event.x();
        double my = event.y();
        if (!closing && event.button() == 0) {
            for (int i = hits.size() - 1; i >= 0; i--) {
                Hit h = hits.get(i);
                if (Ui.inside((int) mx, (int) my, h.x, h.y, h.w, h.h)
                        && (!h.scrolled || inContent((int) mx, (int) my))) {
                    h.action.run();
                    return true;
                }
            }
        }
        listening = null;
        return super.mouseClicked(event, doubleClick);
    }

    @Override
    public boolean mouseScrolled(double mx, double my, double scrollX, double scrollY) {
        scrollTarget = Math.max(0f, scrollTarget - (float) (scrollY * 22));
        return true;
    }

    @Override
    public boolean keyPressed(KeyEvent event) {
        int key = event.key();
        if (listening != null) {
            if (key == InputConstants.KEY_ESCAPE) {
                listening = null;
            } else {
                int code = key == InputConstants.KEY_DELETE || key == InputConstants.KEY_BACKSPACE ? 0 : key;
                listening.set.accept(code);
                listening = null;
            }
            return true;
        }
        if (key == InputConstants.KEY_ESCAPE) {
            if (!closing) {
                closing = true;
                closeAt = System.nanoTime();
            }
            return true;
        }
        return super.keyPressed(event);
    }

    // ---------- мелочи ----------

    private void go(String newPage, Module m) {
        page = newPage;
        selected = m;
        scroll = 0f;
        scrollTarget = 0f;
        listening = null;
        pageAt = System.nanoTime();
    }

    private float hv(String key, boolean on) {
        float v = hov.getOrDefault(key, 0f);
        v += ((on ? 1f : 0f) - v) * k;
        hov.put(key, v);
        return v;
    }

    private int c(int color) {
        return Ui.ca(color, curA);
    }

    private void t(GuiGraphics g, String s, int x, int y, int color) {
        Ui.text(g, font, s, x, y, c(color));
    }

    private void button(GuiGraphics g, String label, int x, int y, int w, int h, int mx, int my,
                        Runnable action, boolean filled) {
        boolean over = Ui.inside(mx, my, x, y, w, h) && inContent(mx, my);
        float v = hv("btn:" + label + x + ":" + y, over);
        if (filled) {
            Ui.glow(g, x, y, w, h, 5, Ui.ACCENT, curA * v * 0.9f);
        }
        int fill = filled ? Ui.mix(Ui.ACCENT, Ui.ACCENT_LIGHT, v) : Ui.mix(Ui.ROW, Ui.SELECTED, v);
        Ui.rr(g, x, y, w, h, 5, c(fill));
        int tw = filled ? Ui.boldWidth(font, label) : Ui.width(font, label);
        if (filled) {
            Ui.bold(g, font, label, x + (w - tw) / 2, y + (h - 8) / 2, c(Ui.ON_ACCENT));
        } else {
            t(g, label, x + (w - tw) / 2, y + (h - 8) / 2, Ui.ACCENT_LIGHT);
        }
        hits.add(new Hit(x, y, w, h, action, true));
    }

    private int wrapped(GuiGraphics g, String s, int x, int y, int w, int color) {
        for (FormattedCharSequence line : font.split(Fonts.regular(s), w)) {
            g.drawString(font, line, x, y, c(color), false);
            y += 11;
        }
        return y;
    }

    private boolean inContent(int mx, int my) {
        return Ui.inside(mx, my, ax, ay, cw, ch);
    }

    private static String keyName(int code) {
        if (code <= 0) return "нет";
        return InputConstants.Type.KEYSYM.getOrCreate(code).getDisplayName().getString();
    }
}
