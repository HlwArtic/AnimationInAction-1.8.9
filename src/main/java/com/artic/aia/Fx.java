package com.artic.aia;

import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.WorldRenderer;
import net.minecraft.client.renderer.vertex.DefaultVertexFormats;

final class Fx {
    private static final double TAU = Math.PI * 2;

    private Fx() {
    }

    static void begin() {
        GlStateManager.disableTexture2D();
        GlStateManager.disableLighting();
        GlStateManager.disableCull();
        GlStateManager.disableAlpha();
        GlStateManager.enableBlend();
        GlStateManager.blendFunc((int)770, (int)1);
    }

    static void end() {
        GlStateManager.blendFunc((int)770, (int)771);
        GlStateManager.enableAlpha();
        GlStateManager.enableCull();
        GlStateManager.enableTexture2D();
        GlStateManager.color((float)1.0f, (float)1.0f, (float)1.0f, (float)1.0f);
    }

    private static int a255(float a) {
        int v = (int)(a * 255.0f);
        return v < 0 ? 0 : (v > 255 ? 255 : v);
    }

    static void glow(float cx, float cy, float r, int rgb, float alpha) {
        if (alpha <= 0.002f || r <= 0.0f) {
            return;
        }
        int R = rgb >> 16 & 0xFF;
        int G = rgb >> 8 & 0xFF;
        int B = rgb & 0xFF;
        int A = Fx.a255(alpha);
        WorldRenderer wr = Tessellator.getInstance().getWorldRenderer();
        wr.begin(6, DefaultVertexFormats.POSITION_COLOR);
        wr.pos((double)cx, (double)cy, 0.0).color(R, G, B, A).endVertex();
        int seg = 40;
        for (int i = 0; i <= seg; ++i) {
            double ang = (double)i * (Math.PI * 2) / (double)seg;
            wr.pos((double)cx + Math.cos(ang) * (double)r, (double)cy + Math.sin(ang) * (double)r, 0.0).color(R, G, B, 0).endVertex();
        }
        Tessellator.getInstance().draw();
    }

    static void ring(float cx, float cy, float r, float thick, int rgb, float alpha) {
        double s;
        double c;
        double ang;
        int i;
        if (alpha <= 0.002f || r <= 0.0f) {
            return;
        }
        int R = rgb >> 16 & 0xFF;
        int G = rgb >> 8 & 0xFF;
        int B = rgb & 0xFF;
        int A = Fx.a255(alpha);
        WorldRenderer wr = Tessellator.getInstance().getWorldRenderer();
        wr.begin(5, DefaultVertexFormats.POSITION_COLOR);
        int seg = 56;
        for (i = 0; i <= seg; ++i) {
            ang = (double)i * (Math.PI * 2) / (double)seg;
            c = Math.cos(ang);
            s = Math.sin(ang);
            wr.pos((double)cx + c * (double)(r - thick), (double)cy + s * (double)(r - thick), 0.0).color(R, G, B, 0).endVertex();
            wr.pos((double)cx + c * (double)r, (double)cy + s * (double)r, 0.0).color(R, G, B, A).endVertex();
        }
        Tessellator.getInstance().draw();
        wr.begin(5, DefaultVertexFormats.POSITION_COLOR);
        for (i = 0; i <= seg; ++i) {
            ang = (double)i * (Math.PI * 2) / (double)seg;
            c = Math.cos(ang);
            s = Math.sin(ang);
            wr.pos((double)cx + c * (double)r, (double)cy + s * (double)r, 0.0).color(R, G, B, A).endVertex();
            wr.pos((double)cx + c * (double)(r + thick), (double)cy + s * (double)(r + thick), 0.0).color(R, G, B, 0).endVertex();
        }
        Tessellator.getInstance().draw();
    }

    static WorldRenderer beginTris() {
        WorldRenderer wr = Tessellator.getInstance().getWorldRenderer();
        wr.begin(4, DefaultVertexFormats.POSITION_COLOR);
        return wr;
    }

    static void endTris() {
        Tessellator.getInstance().draw();
    }

    static void wedge(WorldRenderer wr, float cx, float cy, float ang, float len, float half, int rgb, float aApex, float aTip) {
        int R = rgb >> 16 & 0xFF;
        int G = rgb >> 8 & 0xFF;
        int B = rgb & 0xFF;
        wr.pos((double)cx, (double)cy, 0.0).color(R, G, B, Fx.a255(aApex)).endVertex();
        wr.pos((double)cx + Math.cos(ang - half) * (double)len, (double)cy + Math.sin(ang - half) * (double)len, 0.0).color(R, G, B, Fx.a255(aTip)).endVertex();
        wr.pos((double)cx + Math.cos(ang + half) * (double)len, (double)cy + Math.sin(ang + half) * (double)len, 0.0).color(R, G, B, Fx.a255(aTip)).endVertex();
    }

    static void sparkle(WorldRenderer wr, float x, float y, float s, float alpha) {
        int A = Fx.a255(alpha);
        int A0 = 0;
        float w = s * 0.14f;
        wr.pos((double)(x - s), (double)y, 0.0).color(255, 255, 255, A0).endVertex();
        wr.pos((double)x, (double)(y - w), 0.0).color(255, 255, 255, A).endVertex();
        wr.pos((double)(x + s), (double)y, 0.0).color(255, 255, 255, A0).endVertex();
        wr.pos((double)(x - s), (double)y, 0.0).color(255, 255, 255, A0).endVertex();
        wr.pos((double)(x + s), (double)y, 0.0).color(255, 255, 255, A0).endVertex();
        wr.pos((double)x, (double)(y + w), 0.0).color(255, 255, 255, A).endVertex();
        wr.pos((double)x, (double)(y - s), 0.0).color(255, 255, 255, A0).endVertex();
        wr.pos((double)(x - w), (double)y, 0.0).color(255, 255, 255, A).endVertex();
        wr.pos((double)x, (double)(y + s), 0.0).color(255, 255, 255, A0).endVertex();
        wr.pos((double)x, (double)(y - s), 0.0).color(255, 255, 255, A0).endVertex();
        wr.pos((double)x, (double)(y + s), 0.0).color(255, 255, 255, A0).endVertex();
        wr.pos((double)(x + w), (double)y, 0.0).color(255, 255, 255, A).endVertex();
    }
}

