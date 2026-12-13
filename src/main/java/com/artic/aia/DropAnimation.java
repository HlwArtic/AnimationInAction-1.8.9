package com.artic.aia;

import com.artic.aia.AIAConfig;
import com.artic.aia.DropEntry;
import com.artic.aia.Fx;
import com.artic.aia.Rarity;
import com.artic.aia.VoxelModel;
import java.util.Random;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.FontRenderer;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.RenderHelper;
import net.minecraft.client.renderer.WorldRenderer;
import net.minecraft.client.renderer.entity.RenderItem;
import net.minecraft.item.ItemStack;
import org.lwjgl.opengl.GL11;

public class DropAnimation {
    final DropEntry entry;
    final String name;
    final Rarity rarity;
    final ItemStack stack;
    final VoxelModel voxel;
    final float dur;
    long startMs = -1L;
    private static final int SPIKES = 26;
    private static final int STREAKS = 7;
    private static final int SPARKS = 14;
    private final float[] spikeOff = new float[26];
    private final float[] spikeLen = new float[26];
    private final float[] spikePh = new float[26];
    private final float[] stAng = new float[7];
    private final float[] stPer = new float[7];
    private final float[] stOff = new float[7];
    private final float[] stSweep = new float[7];
    private final float[] stLen = new float[7];
    private final float[] stW = new float[7];
    private final float[] spAng = new float[14];
    private final float[] spRad = new float[14];
    private final float[] spPh = new float[14];
    private final float[] spSz = new float[14];

    DropAnimation(DropEntry entry, String name, Rarity rarity, ItemStack stack, VoxelModel voxel) {
        int i;
        this.entry = entry;
        this.name = name;
        this.rarity = rarity;
        this.stack = stack;
        this.voxel = voxel;
        this.dur = AIAConfig.durationSec;
        Random r = new Random(System.nanoTime() ^ (long)name.hashCode());
        for (i = 0; i < 26; ++i) {
            this.spikeOff[i] = (float)((double)r.nextFloat() * 0.18);
            this.spikeLen[i] = 0.8f + r.nextFloat() * 1.2f;
            this.spikePh[i] = r.nextFloat() * 6.28f;
        }
        for (i = 0; i < 7; ++i) {
            this.stAng[i] = r.nextFloat() * 6.2832f;
            this.stPer[i] = 0.9f + r.nextFloat() * 1.1f;
            this.stOff[i] = r.nextFloat();
            this.stSweep[i] = (float)(r.nextBoolean() ? 1 : -1) * (0.15f + r.nextFloat() * 0.35f);
            this.stLen[i] = 0.55f + r.nextFloat() * 0.45f;
            this.stW[i] = 0.012f + r.nextFloat() * 0.02f;
        }
        for (i = 0; i < 14; ++i) {
            this.spAng[i] = r.nextFloat() * 6.2832f;
            this.spRad[i] = 1.1f + r.nextFloat() * 1.5f;
            this.spPh[i] = r.nextFloat();
            this.spSz[i] = 0.5f + r.nextFloat() * 0.9f;
        }
    }

    boolean finished(long now) {
        return this.startMs >= 0L && (float)(now - this.startMs) / 1000.0f >= this.dur;
    }

    private static float clamp01(float v) {
        return v < 0.0f ? 0.0f : (v > 1.0f ? 1.0f : v);
    }

    private static float easeOutBack(float p) {
        float c1 = 1.70158f;
        float c3 = c1 + 1.0f;
        float q = p - 1.0f;
        return 1.0f + c3 * q * q * q + c1 * q * q;
    }

    void render(Minecraft mc, int w, int h) {
        float f;
        int fa;
        int alpha;
        float ta;
        long now = Minecraft.getSystemTime();
        if (this.startMs < 0L) {
            this.startMs = now;
        }
        float t = (float)(now - this.startMs) / 1000.0f;
        float D = this.dur;
        float flashIn = 0.22f;
        float burstEnd = 0.62f;
        float outStart = Math.max(1.12f, D - 1.0f);
        float outFlash = Math.max(outStart + 0.2f, D - 0.45f);
        boolean depthWas = GL11.glIsEnabled((int)2929);
        boolean lightWas = GL11.glIsEnabled((int)2896);
        GlStateManager.disableLighting();
        GlStateManager.disableDepth();
        GlStateManager.enableBlend();
        GlStateManager.tryBlendFuncSeparate((int)770, (int)771, (int)1, (int)0);
        float S = AIAConfig.size;
        float R = 8.0f * S;
        float cx = (float)w / 2.0f;
        float cy = (float)h * 0.42f + (float)Math.sin(t * 1.7f) * 3.0f;
        if (AIAConfig.dim) {
            int a;
            float d = DropAnimation.clamp01(t / 0.4f);
            if (t > D - 0.5f) {
                d *= DropAnimation.clamp01((D - t) / 0.5f);
            }
            if ((a = (int)(d * 0.6f * 255.0f)) > 0) {
                Gui.drawRect((int)0, (int)0, (int)w, (int)h, (int)(a << 24));
            }
        }
        float appear = t < 0.22f ? 0.0f : DropAnimation.clamp01((t - 0.22f) / 0.3f);
        float boost = t < 0.22f ? 0.0f : 1.0f + 1.6f * (float)Math.exp(-(t - 0.22f) * 3.2f);
        float fxs = (t >= outFlash ? 0.0f : appear * boost) * AIAConfig.rayIntensity;
        float pop = t < 0.22f ? 0.0f : (t < 0.62f ? DropAnimation.easeOutBack((t - 0.22f) / 0.4f) : (t < outFlash ? 1.0f : 0.0f));
        float pulse = 0.85f + 0.15f * (float)Math.sin(t * 4.0f);
        if (fxs > 0.01f) {
            this.drawRays(cx, cy, R, t, fxs, pulse, 0.22f, w, h);
        }
        if (pop > 0.02f) {
            float angle = t * AIAConfig.spinSpeed;
            this.drawItem(mc, cx, cy, S * pop, angle);
        }
        if (fxs > 0.01f) {
            this.drawSparkles(cx, cy, R, t, fxs);
        }
        float f2 = ta = t < 0.62f ? 0.0f : DropAnimation.clamp01((t - 0.62f) / 0.3f);
        if (t > outStart) {
            ta *= DropAnimation.clamp01((outFlash - t) / (outFlash - outStart));
        }
        if ((alpha = (int)(ta * 255.0f)) > 8) {
            FontRenderer fr = mc.fontRendererObj;
            float ns = Math.max(1.4f, Math.min(2.6f, 0.6f + S * 0.2f));
            float ty = cy + R + 10.0f;
            DropAnimation.drawCentered(fr, this.name, cx, ty, ns, alpha << 24 | this.rarity.primary);
            DropAnimation.drawCentered(fr, this.rarity.label, cx, ty + 9.0f * ns + 3.0f, ns * 0.6f, alpha << 24 | this.rarity.secondary);
        }
        if (AIAConfig.flash && (fa = (int)(DropAnimation.clamp01(f = t < 0.22f ? t / 0.22f : (t < 0.62f ? 1.0f - (t - 0.22f) / 0.4f : (t >= outStart && t < outFlash ? (t - outStart) / (outFlash - outStart) : (t >= outFlash ? 1.0f - (t - outFlash) / Math.max(0.05f, D - outFlash) : 0.0f)))) * 0.92f * 255.0f)) > 0) {
            Gui.drawRect((int)0, (int)0, (int)w, (int)h, (int)(fa << 24 | 0xFFFFFF));
        }
        if (lightWas) {
            GlStateManager.enableLighting();
        } else {
            GlStateManager.disableLighting();
        }
        if (depthWas) {
            GlStateManager.enableDepth();
        } else {
            GlStateManager.disableDepth();
        }
        GlStateManager.enableAlpha();
        GlStateManager.enableTexture2D();
        GlStateManager.enableBlend();
        GlStateManager.tryBlendFuncSeparate((int)770, (int)771, (int)1, (int)0);
        GlStateManager.color((float)1.0f, (float)1.0f, (float)1.0f, (float)1.0f);
    }

    private void drawRays(float cx, float cy, float R, float t, float fxs, float pulse, float flashIn, int w, int h) {
        int c1 = this.rarity.primary;
        int c2 = this.rarity.secondary;
        float maxLen = (float)Math.max(w, h) * 0.65f;
        float since = Math.max(0.0f, t - flashIn);
        Fx.begin();
        float bubble = DropAnimation.clamp01(1.0f - since / 0.7f);
        if (bubble > 0.0f) {
            Fx.glow(cx, cy, R * (1.6f + since * 1.5f), 0xFFFFFF, 0.45f * bubble);
        }
        if (since > 0.0f && since < 0.9f) {
            float p = since / 0.9f;
            Fx.ring(cx, cy, R * (0.7f + 2.6f * p), 3.0f + 5.0f * p, c2, (1.0f - p) * 0.8f * AIAConfig.rayIntensity);
        }
        Fx.glow(cx, cy, R * 2.7f, c1, 0.3f * fxs * pulse);
        Fx.glow(cx, cy, R * 1.6f, c2, 0.5f * fxs * pulse);
        Fx.glow(cx, cy, R * 0.95f, 0xFFFFFF, 0.55f * fxs * pulse);
        WorldRenderer wr = Fx.beginTris();
        for (int i = 0; i < 26; ++i) {
            float ang = (float)i * 0.24166153f + this.spikeOff[i] + t * 0.35f;
            float len = R * (1.2f + this.spikeLen[i] * 1.1f) * (0.82f + 0.18f * (float)Math.sin(t * 5.0f + this.spikePh[i]));
            float half = 0.016f + 0.01f * (float)(i % 3);
            int col = i % 3 == 0 ? 0xFFFFFF : (i % 3 == 1 ? c2 : c1);
            Fx.wedge(wr, cx, cy, ang, len, half, col, 0.95f * Math.min(1.0f, fxs), 0.0f);
        }
        for (int k = 0; k < 7; ++k) {
            float ph = (t / this.stPer[k] + this.stOff[k]) % 1.0f;
            float life = (float)Math.sin(Math.PI * (double)ph);
            if (life <= 0.02f) continue;
            float ang = this.stAng[k] + (ph - 0.5f) * this.stSweep[k];
            float len = Math.min(maxLen, maxLen * this.stLen[k]);
            int col = k % 3 == 0 ? c1 : (k % 3 == 1 ? c2 : 0xFFFFFF);
            Fx.wedge(wr, cx, cy, ang, len, this.stW[k], col, 0.9f * life * Math.min(1.0f, fxs), 0.1f * life);
        }
        Fx.endTris();
        Fx.end();
    }

    private void drawSparkles(float cx, float cy, float R, float t, float fxs) {
        Fx.begin();
        WorldRenderer wr = Fx.beginTris();
        for (int i = 0; i < 14; ++i) {
            float ph = (t * 0.8f + this.spPh[i]) % 1.0f;
            float a = (float)Math.sin(Math.PI * (double)ph);
            if (a <= 0.05f) continue;
            float x = cx + (float)Math.cos(this.spAng[i] + t * 0.15f) * R * this.spRad[i];
            float y = cy + (float)Math.sin(this.spAng[i] + t * 0.15f) * R * this.spRad[i];
            Fx.sparkle(wr, x, y, (4.0f + R * 0.16f) * this.spSz[i] * a, Math.min(1.0f, a * fxs));
        }
        Fx.endTris();
        Fx.end();
    }

    private void drawItem(Minecraft mc, float cx, float cy, float s, float angleDeg) {
        if (this.voxel != null) {
            this.voxel.draw(cx, cy, s, angleDeg);
            return;
        }
        if (this.stack == null) {
            return;
        }
        RenderItem ri = mc.getRenderItem();
        float oldZ = ri.zLevel;
        ri.zLevel = 0.0f;
        GlStateManager.pushMatrix();
        GlStateManager.translate((float)cx, (float)cy, (float)0.0f);
        GlStateManager.enableDepth();
        GlStateManager.depthMask((boolean)true);
        GlStateManager.clear((int)256);
        RenderHelper.enableGUIStandardItemLighting();
        GlStateManager.scale((float)s, (float)s, (float)s);
        GlStateManager.rotate((float)angleDeg, (float)0.0f, (float)1.0f, (float)0.0f);
        GlStateManager.translate((float)-8.0f, (float)-8.0f, (float)-150.0f);
        ri.renderItemAndEffectIntoGUI(this.stack, 0, 0);
        GlStateManager.popMatrix();
        RenderHelper.disableStandardItemLighting();
        GlStateManager.disableRescaleNormal();
        GlStateManager.disableLighting();
        GlStateManager.disableDepth();
        ri.zLevel = oldZ;
    }

    private static void drawCentered(FontRenderer fr, String text, float cx, float y, float scale, int argb) {
        GlStateManager.pushMatrix();
        GlStateManager.translate((float)cx, (float)y, (float)0.0f);
        GlStateManager.scale((float)scale, (float)scale, (float)1.0f);
        fr.drawStringWithShadow(text, (float)(-fr.getStringWidth(text)) / 2.0f, 0.0f, argb);
        GlStateManager.popMatrix();
    }
}

