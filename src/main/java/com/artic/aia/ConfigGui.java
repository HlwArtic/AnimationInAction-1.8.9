package com.artic.aia;

import com.artic.aia.AIAConfig;
import com.artic.aia.AnimationInAction;
import com.artic.aia.AnimationManager;
import com.artic.aia.Category;
import com.artic.aia.DropCatalog;
import com.artic.aia.DropEntry;
import com.artic.aia.Rarity;
import com.artic.aia.SoundPlayer;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;
import java.util.function.Supplier;
import net.minecraft.client.audio.ISound;
import net.minecraft.client.audio.PositionedSoundRecord;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.gui.ScaledResolution;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.RenderHelper;
import net.minecraft.util.ResourceLocation;
import org.lwjgl.input.Mouse;
import org.lwjgl.opengl.GL11;

public class ConfigGui
extends GuiScreen {
    private static final int HEADER_H = 30;
    private static final int SIDE_W = 112;
    private static final int ROW_H = 26;
    private static final int RB_W = 80;
    private static final int TB_W = 34;
    private static final int FLAKES = 90;
    private static final int SL_W = 100;
    private static final int C_TEXT = -1378305;
    private static final int C_DIM = -9468250;
    private static final int C_ICE = -7351297;
    private static final int C_ACCENT = -11549705;
    private final Category[] cats = Category.values();
    private final List<Setting> settings = new ArrayList<Setting>();
    private final float[] fx = new float[90];
    private final float[] fy = new float[90];
    private final float[] fs = new float[90];
    private final float[] fp = new float[90];
    private final Random rnd = new Random();
    private int tab;
    private int px;
    private int py;
    private int pw;
    private int ph;
    private int dragging = -1;
    private float scroll;
    private float scrollTarget;
    private long lastNanos = System.nanoTime();

    public ConfigGui() {
        this.settings.add(new Heading("Animation"));
        this.settings.add(new Toggle("Animations enabled", () -> AIAConfig.master, v -> {
            AIAConfig.master = v;
        }));
        this.settings.add(new Toggle("Screen flash", () -> AIAConfig.flash, v -> {
            AIAConfig.flash = v;
        }));
        this.settings.add(new Toggle("Dim background", () -> AIAConfig.dim, v -> {
            AIAConfig.dim = v;
        }));
        this.settings.add(new Slider("Animation length", 3.0f, 10.0f, 0.5f, "s", () -> Float.valueOf(AIAConfig.durationSec), v -> {
            AIAConfig.durationSec = v.floatValue();
        }));
        this.settings.add(new Slider("Item size", 3.0f, 12.0f, 0.5f, "", () -> Float.valueOf(AIAConfig.size), v -> {
            AIAConfig.size = v.floatValue();
        }));
        this.settings.add(new Slider("Spin speed", 30.0f, 360.0f, 10.0f, " deg/s", () -> Float.valueOf(AIAConfig.spinSpeed), v -> {
            AIAConfig.spinSpeed = v.floatValue();
        }));
        this.settings.add(new Slider("Ray intensity", 0.2f, 2.0f, 0.1f, "x", () -> Float.valueOf(AIAConfig.rayIntensity), v -> {
            AIAConfig.rayIntensity = v.floatValue();
        }));
        this.settings.add(new Slider("Queue limit", 1.0f, 10.0f, 1.0f, "", () -> Float.valueOf(AIAConfig.queueLimit), v -> {
            AIAConfig.queueLimit = Math.round(v.floatValue());
        }));
        this.settings.add(new Action("Preview a random drop", "Play", new Runnable(){

            @Override
            public void run() {
                ArrayList<DropEntry> pool = new ArrayList<DropEntry>();
                for (DropEntry d : DropCatalog.ALL) {
                    if (d.generic) continue;
                    pool.add(d);
                }
                DropEntry d = (DropEntry)pool.get(ConfigGui.this.rnd.nextInt(pool.size()));
                AnimationManager.INSTANCE.submit(d, d.name, d.effectiveDefault(), true);
            }
        }));
        this.settings.add(new Heading("Sound"));
        this.settings.add(new Toggle("Play sound", () -> AIAConfig.sound, v -> {
            AIAConfig.sound = v;
        }));
        this.settings.add(new Slider("Sound volume", 0.0f, 1.0f, 0.05f, "", () -> Float.valueOf(AIAConfig.volume), v -> {
            AIAConfig.volume = v.floatValue();
        }));
        this.settings.add(new Action("Test the sound", "Play", new Runnable(){

            @Override
            public void run() {
                SoundPlayer.play(Rarity.LEGENDARY);
            }
        }));
        this.settings.add(new Heading("Detection & display"));
        this.settings.add(new Toggle("Show over open menus", () -> AIAConfig.aboveGui, v -> {
            AIAConfig.aboveGui = v;
        }));
        this.settings.add(new Toggle("Strict anti-spoof check", () -> AIAConfig.strict, v -> {
            AIAConfig.strict = v;
        }));
        this.settings.add(new Toggle("Debug: log chat lines", () -> AIAConfig.debug, v -> {
            AIAConfig.debug = v;
        }));
    }

    private int cX() {
        return this.px + 112 + 8;
    }

    private int cW() {
        return this.pw - 112 - 14;
    }

    private int listTop() {
        return this.py + 30 + 30;
    }

    private int listBottom() {
        return this.py + this.ph - 8;
    }

    private int tabH() {
        return Math.max(14, Math.min(22, (this.ph - 30 - 12) / this.cats.length));
    }

    private int rowCount() {
        return this.tab == 0 ? this.settings.size() : DropCatalog.rows(this.cats[this.tab]).size();
    }

    private float maxScroll() {
        return Math.max(0, this.rowCount() * 26 - (this.listBottom() - this.listTop()));
    }

    private int rowY(int i) {
        return this.listTop() + i * 26 - (int)this.scroll;
    }

    private int rowRight() {
        return this.cX() + this.cW() - 6;
    }

    private int sliderX() {
        return this.rowRight() - 8 - 40 - 100;
    }

    private static boolean in(int mx, int my, int x, int y, int w, int h) {
        return mx >= x && mx < x + w && my >= y && my < y + h;
    }

    public void initGui() {
        this.pw = Math.min(this.width - 12, 480);
        this.ph = Math.min(this.height - 12, 312);
        this.px = (this.width - this.pw) / 2;
        this.py = (this.height - this.ph) / 2;
        for (int i = 0; i < 90; ++i) {
            this.fx[i] = this.rnd.nextFloat() * (float)this.width;
            this.fy[i] = this.rnd.nextFloat() * (float)this.height;
            this.fs[i] = 10.0f + this.rnd.nextFloat() * 32.0f;
            this.fp[i] = this.rnd.nextFloat() * 6.28f;
        }
    }

    public boolean doesGuiPauseGame() {
        return false;
    }

    public void onGuiClosed() {
        AIAConfig.save();
    }

    private void click() {
        this.mc.getSoundHandler().playSound((ISound)PositionedSoundRecord.create((ResourceLocation)new ResourceLocation("gui.button.press"), (float)1.0f));
    }

    public void drawScreen(int mx, int my, float pt) {
        long nowN = System.nanoTime();
        float dt = Math.min(0.1f, (float)(nowN - this.lastNanos) / 1.0E9f);
        this.lastNanos = nowN;
        this.scrollTarget = Math.max(0.0f, Math.min(this.maxScroll(), this.scrollTarget));
        this.scroll += (this.scrollTarget - this.scroll) * Math.min(1.0f, dt * 14.0f);
        if (Math.abs(this.scrollTarget - this.scroll) < 0.05f) {
            this.scroll = this.scrollTarget;
        }
        this.drawGradientRect(0, 0, this.width, this.height, -536341464, -266319240);
        this.stepSnow(dt);
        this.drawSnow(false);
        ConfigGui.drawRect((int)(this.px - 1), (int)(this.py - 1), (int)(this.px + this.pw + 1), (int)(this.py + this.ph + 1), (int)-6628097);
        this.drawGradientRect(this.px, this.py, this.px + this.pw, this.py + this.ph, -267311542, -267774160);
        ConfigGui.drawRect((int)(this.px + 1), (int)(this.py + 1), (int)(this.px + this.pw - 1), (int)(this.py + 2), (int)0x66FFFFFF);
        this.drawHeader(mx, my);
        this.drawSidebar(mx, my);
        this.drawContent(mx, my);
        this.drawSnow(true);
        super.drawScreen(mx, my, pt);
    }

    private void drawHeader(int mx, int my) {
        this.drawGradientRect(this.px + 1, this.py + 2, this.px + this.pw - 1, this.py + 30, -14922362, -15783342);
        int i = 0;
        for (int x = this.px + 6; x < this.px + this.pw - 10; x += 13) {
            int len = 4 + i * 7 % 5;
            for (int r = 0; r < len; ++r) {
                ConfigGui.drawRect((int)(x + r / 2), (int)(this.py + 30 + r), (int)(x + 7 - r / 2), (int)(this.py + 30 + r + 1), (int)-1326778369);
            }
            ++i;
        }
        this.drawSnowflake(this.px + 14, this.py + 15, 5, -1378305);
        String title = "Animation in Action";
        GlStateManager.pushMatrix();
        GlStateManager.translate((float)(this.px + 26), (float)(this.py + 8), (float)0.0f);
        GlStateManager.scale((float)1.5f, (float)1.5f, (float)1.0f);
        this.fontRendererObj.drawStringWithShadow(title, 0.0f, 0.0f, -1378305);
        GlStateManager.popMatrix();
        int tw = (int)((float)this.fontRendererObj.getStringWidth(title) * 1.5f);
        this.fontRendererObj.drawStringWithShadow("\u00a7omade by Artic ^-^", (float)(this.px + 26 + tw + 8), (float)(this.py + 14), -7351297);
        boolean hov = ConfigGui.in(mx, my, this.px + this.pw - 24, this.py + 7, 16, 16);
        ConfigGui.drawRect((int)(this.px + this.pw - 24), (int)(this.py + 7), (int)(this.px + this.pw - 8), (int)(this.py + 23), (int)(hov ? -2075307 : 0x55FFFFFF));
        this.fontRendererObj.drawStringWithShadow("x", (float)(this.px + this.pw - 18), (float)(this.py + 11), -1);
        int sx = this.px + this.pw - 24 - 8 - 26;
        this.drawSwitch(sx, this.py + 11, AIAConfig.master);
        String lab = "Enabled";
        this.fontRendererObj.drawStringWithShadow(lab, (float)(sx - this.fontRendererObj.getStringWidth(lab) - 5), (float)(this.py + 13), -1378305);
    }

    private void drawSidebar(int mx, int my) {
        ConfigGui.drawRect((int)(this.px + 3), (int)(this.py + 30 + 3), (int)(this.px + 112 + 1), (int)(this.py + this.ph - 3), (int)1711607327);
        int th = this.tabH();
        for (int i = 0; i < this.cats.length; ++i) {
            int ty = this.py + 30 + 6 + i * th;
            boolean sel = i == this.tab;
            boolean hov = ConfigGui.in(mx, my, this.px + 4, ty, 108, th - 1);
            if (sel) {
                this.drawGradientRect(this.px + 4, ty, this.px + 112, ty + th - 1, -13664320, -14854513);
                ConfigGui.drawRect((int)(this.px + 4), (int)ty, (int)(this.px + 6), (int)(ty + th - 1), (int)-1);
            } else if (hov) {
                ConfigGui.drawRect((int)(this.px + 4), (int)ty, (int)(this.px + 112), (int)(ty + th - 1), (int)0x33FFFFFF);
            }
            int tx = this.px + 10;
            if (th >= 18) {
                RenderHelper.enableGUIStandardItemLighting();
                this.mc.getRenderItem().renderItemAndEffectIntoGUI(this.cats[i].icon, tx, ty + (th - 16) / 2);
                RenderHelper.disableStandardItemLighting();
                GlStateManager.disableLighting();
                tx += 20;
            }
            String t = this.fontRendererObj.trimStringToWidth(this.cats[i].title, 112 - (tx - this.px) - 3);
            this.fontRendererObj.drawStringWithShadow(t, (float)tx, (float)(ty + (th - 8) / 2), sel ? -1 : -4598032);
        }
    }

    private void drawContent(int mx, int my) {
        int cx = this.cX();
        int cw = this.cW();
        GlStateManager.pushMatrix();
        GlStateManager.translate((float)cx, (float)(this.py + 30 + 8), (float)0.0f);
        GlStateManager.scale((float)1.25f, (float)1.25f, (float)1.0f);
        this.fontRendererObj.drawStringWithShadow(this.cats[this.tab].title, 0.0f, 0.0f, -1378305);
        GlStateManager.popMatrix();
        if (this.tab == 0) {
            this.fontRendererObj.drawStringWithShadow("How animations look and trigger", (float)cx, (float)(this.py + 30 + 21), -7351297);
        } else {
            List<DropCatalog.Row> list = DropCatalog.rows(this.cats[this.tab]);
            int on = 0;
            int total = 0;
            for (DropCatalog.Row r : list) {
                if (r.isHeader()) continue;
                ++total;
                if (!r.enabled()) continue;
                ++on;
            }
            this.fontRendererObj.drawStringWithShadow(on + "/" + total + " animations enabled  -  click a row to toggle, rarity to cycle", (float)cx, (float)(this.py + 30 + 21), -7351297);
            int by = this.py + 30 + 6;
            this.drawBtn(this.rowRight() - 124 - 4, by, 62, 13, "Enable all", -1378305, ConfigGui.in(mx, my, this.rowRight() - 124 - 4, by, 62, 13));
            this.drawBtn(this.rowRight() - 62, by, 62, 13, "Disable all", -1378305, ConfigGui.in(mx, my, this.rowRight() - 62, by, 62, 13));
        }
        int top = this.listTop();
        int bottom = this.listBottom();
        this.scissor(cx - 2, top, cw + 2, bottom - top);
        if (this.tab == 0) {
            this.drawSettingRows(mx, my, top, bottom);
        } else {
            this.drawDropRows(mx, my, top, bottom);
        }
        GL11.glDisable((int)3089);
        float ms = this.maxScroll();
        if (ms > 0.0f) {
            int h = bottom - top;
            int thumb = Math.max(16, (int)((float)h * (float)h / (float)(this.rowCount() * 26)));
            int ty = top + (int)((float)(h - thumb) * (this.scroll / ms));
            ConfigGui.drawRect((int)(cx + cw - 4), (int)top, (int)(cx + cw - 1), (int)bottom, (int)0x33FFFFFF);
            ConfigGui.drawRect((int)(cx + cw - 4), (int)ty, (int)(cx + cw - 1), (int)(ty + thumb), (int)-6628097);
        }
    }

    private void drawDropRows(int mx, int my, int top, int bottom) {
        List<DropCatalog.Row> list = DropCatalog.rows(this.cats[this.tab]);
        int cx = this.cX();
        int cw = this.cW();
        for (int i = 0; i < list.size(); ++i) {
            int y = this.rowY(i);
            if (y + 26 < top || y > bottom) continue;
            DropCatalog.Row row = list.get(i);
            if (row.isHeader()) {
                this.fontRendererObj.drawStringWithShadow(row.label.toUpperCase(), (float)(cx + 4), (float)(y + 9), -7351297);
                ConfigGui.drawRect((int)cx, (int)(y + 26 - 6), (int)this.rowRight(), (int)(y + 26 - 5), (int)1715108789);
                continue;
            }
            DropEntry d = row.lead();
            boolean on = row.enabled();
            boolean hov = ConfigGui.in(mx, my, cx, y, cw - 6, 24) && my >= top && my < bottom;
            ConfigGui.drawRect((int)cx, (int)y, (int)this.rowRight(), (int)(y + 26 - 2), (int)(hov ? 0x40FFFFFF : ((i & 1) == 0 ? 0x26FFFFFF : 0x14FFFFFF)));
            this.drawSwitch(cx + 8, y + 7, on);
            this.drawRowIcon(d, cx + 40, y + 4);
            int nameCol = on ? 0xFF000000 | d.effectiveDefault().primary : -9468250;
            int tbX = this.rowRight() - 34 - 4;
            int rbX = tbX - 80 - 4;
            int textW = rbX - (cx + 62) - 6;
            String nm = this.fontRendererObj.trimStringToWidth(row.label, textW);
            if (row.summary != null) {
                this.fontRendererObj.drawStringWithShadow(nm, (float)(cx + 62), (float)(y + 3), nameCol);
                this.fontRendererObj.drawStringWithShadow(this.fontRendererObj.trimStringToWidth(row.summary, textW), (float)(cx + 62), (float)(y + 13), -7362876);
            } else {
                this.fontRendererObj.drawStringWithShadow(nm, (float)(cx + 62), (float)(y + 9), nameCol);
            }
            String rl = d.override == null ? "AUTO" : d.override.label;
            int rc = d.override == null ? -7351297 : 0xFF000000 | d.override.primary;
            this.drawBtn(rbX, y + 5, 80, 14, rl, rc, ConfigGui.in(mx, my, rbX, y + 5, 80, 14));
            this.drawBtn(tbX, y + 5, 34, 14, "Test", -1378305, ConfigGui.in(mx, my, tbX, y + 5, 34, 14));
        }
    }

    private void drawSettingRows(int mx, int my, int top, int bottom) {
        int cx = this.cX();
        int cw = this.cW();
        for (int i = 0; i < this.settings.size(); ++i) {
            int y = this.rowY(i);
            if (y + 26 < top || y > bottom) continue;
            Setting s = this.settings.get(i);
            if (s instanceof Heading) {
                this.fontRendererObj.drawStringWithShadow(s.label.toUpperCase(), (float)(cx + 4), (float)(y + 9), -7351297);
                ConfigGui.drawRect((int)cx, (int)(y + 26 - 6), (int)this.rowRight(), (int)(y + 26 - 5), (int)1715108789);
                continue;
            }
            boolean hov = ConfigGui.in(mx, my, cx, y, cw - 6, 24) && my >= top && my < bottom;
            ConfigGui.drawRect((int)cx, (int)y, (int)this.rowRight(), (int)(y + 26 - 2), (int)(hov ? 0x40FFFFFF : ((i & 1) == 0 ? 0x26FFFFFF : 0x14FFFFFF)));
            this.fontRendererObj.drawStringWithShadow(s.label, (float)(cx + 8), (float)(y + 9), -1378305);
            if (s instanceof Toggle) {
                this.drawSwitch(this.rowRight() - 8 - 26, y + 7, ((Toggle)s).get.getAsBoolean());
                continue;
            }
            if (s instanceof Slider) {
                Slider sl = (Slider)s;
                float v = sl.get.get().floatValue();
                float p = (v - sl.min) / (sl.max - sl.min);
                int tx = this.sliderX();
                ConfigGui.drawRect((int)tx, (int)(y + 11), (int)(tx + 100), (int)(y + 13), (int)-13417377);
                ConfigGui.drawRect((int)tx, (int)(y + 11), (int)(tx + (int)(100.0f * p)), (int)(y + 13), (int)-11549705);
                int kx = tx + (int)(100.0f * p);
                ConfigGui.drawRect((int)(kx - 2), (int)(y + 7), (int)(kx + 2), (int)(y + 17), (int)-1);
                this.fontRendererObj.drawStringWithShadow(sl.fmt(v), (float)(tx + 100 + 8), (float)(y + 9), -7351297);
                continue;
            }
            if (s instanceof Cycle) {
                int bw = 130;
                int bx = this.rowRight() - 8 - bw;
                String v = this.fontRendererObj.trimStringToWidth(((Cycle)s).value.get(), bw - 8);
                this.drawBtn(bx, y + 5, bw, 14, v, -7351297, ConfigGui.in(mx, my, bx, y + 5, bw, 14));
                continue;
            }
            if (!(s instanceof Action)) continue;
            Action a = (Action)s;
            int bx = this.rowRight() - 8 - 44;
            this.drawBtn(bx, y + 5, 44, 14, a.button, -1378305, ConfigGui.in(mx, my, bx, y + 5, 44, 14));
        }
    }

    private void drawRowIcon(DropEntry d, int x, int y) {
        RenderHelper.enableGUIStandardItemLighting();
        this.mc.getRenderItem().renderItemAndEffectIntoGUI(d.iconStack(), x, y);
        RenderHelper.disableStandardItemLighting();
        GlStateManager.disableLighting();
    }

    private void drawSwitch(int x, int y, boolean on) {
        ConfigGui.drawRect((int)(x - 1), (int)(y - 1), (int)(x + 27), (int)(y + 13), (int)(on ? -6628097 : -11903878));
        ConfigGui.drawRect((int)x, (int)y, (int)(x + 26), (int)(y + 12), (int)(on ? -13917216 : -14273459));
        int kx = on ? x + 15 : x + 1;
        ConfigGui.drawRect((int)kx, (int)(y + 1), (int)(kx + 10), (int)(y + 11), (int)-1);
    }

    private void drawBtn(int x, int y, int w, int h, String label, int color, boolean hover) {
        ConfigGui.drawRect((int)(x - 1), (int)(y - 1), (int)(x + w + 1), (int)(y + h + 1), (int)(hover ? -4200193 : -9455376));
        this.drawGradientRect(x, y, x + w, y + h, hover ? -13865042 : -14988160, hover ? -14723958 : -15583392);
        int tw = this.fontRendererObj.getStringWidth(label);
        this.fontRendererObj.drawStringWithShadow(label, (float)x + (float)(w - tw) / 2.0f, (float)y + (float)(h - 8) / 2.0f, color);
    }

    private void drawSnowflake(int cx, int cy, int r, int color) {
        ConfigGui.drawRect((int)(cx - r), (int)cy, (int)(cx + r + 1), (int)(cy + 1), (int)color);
        ConfigGui.drawRect((int)cx, (int)(cy - r), (int)(cx + 1), (int)(cy + r + 1), (int)color);
        for (int k = -(r - 1); k <= r - 1; ++k) {
            ConfigGui.drawRect((int)(cx + k), (int)(cy + k), (int)(cx + k + 1), (int)(cy + k + 1), (int)color);
            ConfigGui.drawRect((int)(cx + k), (int)(cy - k), (int)(cx + k + 1), (int)(cy - k + 1), (int)color);
        }
    }

    private void stepSnow(float dt) {
        double t = (double)System.nanoTime() / 1.0E9;
        for (int i = 0; i < 90; ++i) {
            int n = i;
            this.fy[n] = this.fy[n] + this.fs[i] * dt;
            int n2 = i;
            this.fx[n2] = this.fx[n2] + (float)Math.sin((double)this.fp[i] + t * 0.8) * 10.0f * dt;
            if (!(this.fy[i] > (float)(this.height + 2))) continue;
            this.fy[i] = -3.0f;
            this.fx[i] = this.rnd.nextFloat() * (float)this.width;
        }
    }

    private void drawSnow(boolean front) {
        for (int i = 0; i < 90; ++i) {
            if (front && i % 4 != 0) continue;
            int size = this.fs[i] > 28.0f ? 2 : 1;
            int a = front ? 110 : 70 + (int)this.fs[i] * 3;
            int x = (int)this.fx[i];
            int y = (int)this.fy[i];
            ConfigGui.drawRect((int)x, (int)y, (int)(x + size), (int)(y + size), (int)(Math.min(a, 255) << 24 | 0xFFFFFF));
        }
    }

    private void scissor(int x, int y, int w, int h) {
        ScaledResolution sr = new ScaledResolution(this.mc);
        int f = sr.getScaleFactor();
        GL11.glEnable((int)3089);
        GL11.glScissor((int)(x * f), (int)(this.mc.displayHeight - (y + h) * f), (int)(w * f), (int)(h * f));
    }

    public void handleMouseInput() throws IOException {
        super.handleMouseInput();
        int d = Mouse.getEventDWheel();
        if (d != 0) {
            this.scrollTarget -= Math.signum(d) * 26.0f * 1.5f;
        }
    }

    protected void keyTyped(char c, int key) throws IOException {
        if (AnimationInAction.openKey != null && key == AnimationInAction.openKey.getKeyCode()) {
            this.mc.displayGuiScreen(null);
            return;
        }
        super.keyTyped(c, key);
    }

    protected void mouseClicked(int mx, int my, int btn) throws IOException {
        super.mouseClicked(mx, my, btn);
        if (ConfigGui.in(mx, my, this.px + this.pw - 24, this.py + 7, 16, 16)) {
            this.click();
            this.mc.displayGuiScreen(null);
            return;
        }
        if (ConfigGui.in(mx, my, this.px + this.pw - 24 - 8 - 26, this.py + 11, 26, 12)) {
            this.click();
            AIAConfig.master = !AIAConfig.master;
            return;
        }
        int th = this.tabH();
        for (int i = 0; i < this.cats.length; ++i) {
            if (!ConfigGui.in(mx, my, this.px + 4, this.py + 30 + 6 + i * th, 108, th - 1)) continue;
            if (this.tab != i) {
                this.tab = i;
                this.scrollTarget = 0.0f;
                this.scroll = 0.0f;
                this.dragging = -1;
            }
            this.click();
            return;
        }
        if (this.tab != 0) {
            List<DropCatalog.Row> list = DropCatalog.rows(this.cats[this.tab]);
            int by = this.py + 30 + 6;
            if (ConfigGui.in(mx, my, this.rowRight() - 124 - 4, by, 62, 13)) {
                for (DropCatalog.Row r : list) {
                    r.setEnabled(true);
                }
                this.click();
                return;
            }
            if (ConfigGui.in(mx, my, this.rowRight() - 62, by, 62, 13)) {
                for (DropCatalog.Row r : list) {
                    r.setEnabled(false);
                }
                this.click();
                return;
            }
        }
        if (my < this.listTop() || my >= this.listBottom() || mx < this.cX() || mx >= this.rowRight()) {
            return;
        }
        int idx = (my - this.listTop() + (int)this.scroll) / 26;
        if (idx < 0 || idx >= this.rowCount()) {
            return;
        }
        int y = this.rowY(idx);
        if (this.tab == 0) {
            int bx;
            Setting s = this.settings.get(idx);
            if (s instanceof Toggle) {
                Toggle t = (Toggle)s;
                t.set.accept(!t.get.getAsBoolean());
                this.click();
            } else if (s instanceof Slider) {
                if (mx >= this.sliderX() - 4 && mx <= this.sliderX() + 100 + 4) {
                    this.dragging = idx;
                    this.applySlider((Slider)s, mx);
                }
            } else if (s instanceof Cycle) {
                int bw = 130;
                int bx2 = this.rowRight() - 8 - bw;
                if (ConfigGui.in(mx, my, bx2, y + 5, bw, 14)) {
                    this.click();
                    ((Cycle)s).step.accept(btn != 1);
                }
            } else if (s instanceof Action && ConfigGui.in(mx, my, bx = this.rowRight() - 8 - 44, y + 5, 44, 14)) {
                this.click();
                ((Action)s).run.run();
            }
        } else {
            DropCatalog.Row row = DropCatalog.rows(this.cats[this.tab]).get(idx);
            if (row.isHeader()) {
                return;
            }
            int tbX = this.rowRight() - 34 - 4;
            int rbX = tbX - 80 - 4;
            if (ConfigGui.in(mx, my, tbX, y + 5, 34, 14)) {
                this.click();
                DropEntry t = row.previewTarget();
                AnimationManager.INSTANCE.submit(t, t.name, t.effectiveDefault(), true);
            } else if (ConfigGui.in(mx, my, rbX, y + 5, 80, 14)) {
                this.click();
                row.cycleRarity(btn != 1);
            } else {
                this.click();
                row.setEnabled(!row.enabled());
            }
        }
    }

    private void applySlider(Slider s, int mx) {
        float p = Math.max(0.0f, Math.min(1.0f, (float)(mx - this.sliderX()) / 100.0f));
        float v = s.min + p * (s.max - s.min);
        v = s.min + (float)Math.round((v - s.min) / s.step) * s.step;
        s.set.accept(Float.valueOf(Math.max(s.min, Math.min(s.max, v))));
    }

    protected void mouseClickMove(int mx, int my, int btn, long time) {
        super.mouseClickMove(mx, my, btn, time);
        if (this.tab == 0 && this.dragging >= 0 && this.dragging < this.settings.size() && this.settings.get(this.dragging) instanceof Slider) {
            this.applySlider((Slider)this.settings.get(this.dragging), mx);
        }
    }

    protected void mouseReleased(int mx, int my, int state) {
        super.mouseReleased(mx, my, state);
        if (this.dragging >= 0) {
            this.dragging = -1;
            AIAConfig.save();
        }
    }

    private static class Heading
    extends Setting {
        Heading(String l) {
            super(l);
        }
    }

    private static class Toggle
    extends Setting {
        final BooleanSupplier get;
        final Consumer<Boolean> set;

        Toggle(String l, BooleanSupplier g, Consumer<Boolean> s) {
            super(l);
            this.get = g;
            this.set = s;
        }
    }

    private static class Slider
    extends Setting {
        final float min;
        final float max;
        final float step;
        final String unit;
        final Supplier<Float> get;
        final Consumer<Float> set;

        Slider(String l, float min, float max, float step, String unit, Supplier<Float> g, Consumer<Float> s) {
            super(l);
            this.min = min;
            this.max = max;
            this.step = step;
            this.unit = unit;
            this.get = g;
            this.set = s;
        }

        String fmt(float v) {
            return (this.step >= 1.0f ? String.valueOf(Math.round(v)) : String.format("%.2f", Float.valueOf(v)).replaceAll("0+$", "").replaceAll("\\.$", "")) + this.unit;
        }
    }

    private static class Action
    extends Setting {
        final String button;
        final Runnable run;

        Action(String l, String b, Runnable r) {
            super(l);
            this.button = b;
            this.run = r;
        }
    }

    private static abstract class Setting {
        final String label;

        Setting(String label) {
            this.label = label;
        }
    }

    private static class Cycle
    extends Setting {
        final Supplier<String> value;
        final Consumer<Boolean> step;

        Cycle(String l, Supplier<String> v, Consumer<Boolean> s) {
            super(l);
            this.value = v;
            this.step = s;
        }
    }
}

