package atalass.client;

import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;

/** Общие цвета и рисование: бирюзово-чёрный стиль, скруглённые панели, свечение, плавные переходы. */
final class Ui {
    static final int ACCENT = 0xFF19E6C8;
    static final int ACCENT_LIGHT = 0xFF6CF5E0;
    static final int ACCENT_DEEP = 0xFF0E8F7E;
    static final int TEXT = 0xFFE9FFFB;
    static final int DIM = 0xFF7FA6A1;
    static final int PANEL = 0xF00A1214;
    static final int PANEL_EDGE = 0x7019E6C8;
    static final int ROW = 0xFF111C1F;
    static final int ROW_HOVER = 0xFF18292D;
    static final int SELECTED = 0xFF123A38;
    static final int FIELD = 0xFF0B1315;
    static final int OK = 0xFF58E0A5;
    static final int WARN = 0xFFFFD66B;
    static final int BAD = 0xFFFF6B7A;
    /** Тёмный текст на бирюзовых кнопках. */
    static final int ON_ACCENT = 0xFF03110F;

    static final long OPEN_MS = 300;
    static final long CLOSE_MS = 170;

    static int ca(int color, float a) {
        float k = Math.max(0f, Math.min(1f, a));
        int al = (int) ((color >>> 24) * k);
        return (al << 24) | (color & 0xFFFFFF);
    }

    static int mix(int c1, int c2, float t) {
        float k = Math.max(0f, Math.min(1f, t));
        int a = (int) (((c1 >>> 24) & 255) * (1 - k) + ((c2 >>> 24) & 255) * k);
        int r = (int) (((c1 >>> 16) & 255) * (1 - k) + ((c2 >>> 16) & 255) * k);
        int g = (int) (((c1 >>> 8) & 255) * (1 - k) + ((c2 >>> 8) & 255) * k);
        int b = (int) ((c1 & 255) * (1 - k) + ((c2 & 255) * k));
        return (a << 24) | (r << 16) | (g << 8) | b;
    }

    /** 0..1 -> плавное замедление в конце. */
    static float ease(float t) {
        float k = Math.max(0f, Math.min(1f, t));
        float inv = 1f - k;
        return 1f - inv * inv * inv;
    }

    /** 0..1 -> лёгкий «пружинный» выезд (чуть перелетает и возвращается). */
    static float back(float t) {
        float k = Math.max(0f, Math.min(1f, t));
        float c1 = 1.4f;
        float c3 = c1 + 1f;
        float u = k - 1f;
        return 1f + c3 * u * u * u + c1 * u * u;
    }

    /** Медленная пульсация 0..1 для свечения. */
    static float pulse(long nowNs, float seconds) {
        double t = (nowNs / 1e9) / seconds;
        return (float) (0.5 + 0.5 * Math.sin(t * Math.PI * 2));
    }

    /** Закрашенный прямоугольник со скруглёнными углами. */
    static void rr(GuiGraphics g, int x, int y, int w, int h, int r, int color) {
        if ((color >>> 24) == 0) return;
        int rad = Math.max(0, Math.min(r, Math.min(w, h) / 2));
        for (int i = 0; i < rad; i++) {
            double d = rad - i - 0.5;
            int dx = rad - (int) Math.round(Math.sqrt((double) rad * rad - d * d));
            g.fill(x + dx, y + i, x + w - dx, y + i + 1, color);
            g.fill(x + dx, y + h - 1 - i, x + w - dx, y + h - i, color);
        }
        g.fill(x, y + rad, x + w, y + h - rad, color);
    }

    /** Панель с тонкой рамкой. */
    static void frame(GuiGraphics g, int x, int y, int w, int h, int r, int fill, int edge) {
        rr(g, x, y, w, h, r, edge);
        rr(g, x + 1, y + 1, w - 2, h - 2, Math.max(0, r - 1), fill);
    }

    /** Мягкое свечение вокруг панели: несколько прозрачных рамок, от большой к маленькой. */
    static void glow(GuiGraphics g, int x, int y, int w, int h, int r, int color, float strength) {
        for (int i = 8; i >= 1; i--) {
            float a = strength * 0.022f * (9 - i) / 4f;
            rr(g, x - i, y - i, w + i * 2, h + i * 2, r + i, ca(color, a));
        }
    }

    /** Фон за окном: затемнение и бирюзовая дымка снизу. */
    static void backdrop(GuiGraphics g, int w, int h, float e, long nowNs) {
        g.fill(0, 0, w, h, ca(0x66000000, e));
        float p = 0.75f + 0.25f * pulse(nowNs, 5f);
        g.fillGradient(0, h / 3, w, h, ca(0x0019E6C8, e), ca(0x4019E6C8, e * p * 0.55f));
    }

    /** Тонкая линия, по которой бежит светлое пятно. */
    static void shimmer(GuiGraphics g, int x, int y, int w, long nowNs, float a) {
        double t = (nowNs / 1e9) / 3.2;
        float head = (float) (t - Math.floor(t));
        for (int i = 0; i < w; i += 2) {
            float pos = i / (float) w;
            float d = Math.abs(pos - head);
            d = Math.min(d, 1f - d);
            float k = Math.max(0f, 1f - d * 5f);
            int col = mix(ca(ACCENT, 0.25f), ca(ACCENT_LIGHT, 1f), k);
            g.fill(x + i, y, x + Math.min(w, i + 2), y + 1, ca(col, a));
        }
    }

    static void text(GuiGraphics g, Font f, String s, int x, int y, int color) {
        g.drawString(f, Fonts.regular(s), x, y, color, false);
    }

    static void bold(GuiGraphics g, Font f, String s, int x, int y, int color) {
        g.drawString(f, Fonts.bold(s), x, y, color, false);
    }

    static int width(Font f, String s) {
        return f.width(Fonts.regular(s));
    }

    static int boldWidth(Font f, String s) {
        return f.width(Fonts.bold(s));
    }

    /** Обрезает строку многоточием, чтобы она влезла в maxWidth. */
    static String trim(Font f, String s, int maxWidth) {
        if (width(f, s) <= maxWidth) return s;
        int dots = width(f, "...");
        int end = s.length();
        while (end > 0 && width(f, s.substring(0, end)) + dots > maxWidth) {
            end--;
        }
        return s.substring(0, end) + "...";
    }

    /** Крупный жирный заголовок со свечением. */
    static void title(GuiGraphics g, Font f, String s, int x, int y, float scale, int color, float a) {
        var pose = g.pose();
        pose.pushMatrix();
        pose.translate((float) x, (float) y);
        pose.scale(scale, scale);
        var c = Fonts.bold(s);
        int glow = ca(ACCENT, 0.30f * a);
        g.drawString(f, c, 1, 0, glow, false);
        g.drawString(f, c, -1, 0, glow, false);
        g.drawString(f, c, 0, 1, glow, false);
        g.drawString(f, c, 0, -1, glow, false);
        g.drawString(f, c, 0, 0, ca(color, a), false);
        pose.popMatrix();
    }

    static boolean inside(int mx, int my, int x, int y, int w, int h) {
        return mx >= x && mx < x + w && my >= y && my < y + h;
    }

    private Ui() {
    }
}
