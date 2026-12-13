package com.artic.aia;

import com.artic.aia.AIAConfig;
import com.artic.aia.ItemLook;
import com.artic.aia.Sprites;
import java.awt.image.BufferedImage;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.WorldRenderer;
import net.minecraft.client.renderer.vertex.DefaultVertexFormats;

final class VoxelModel {
    private static final int N = 16;
    private static final int DEPTH = 3;
    private static final Map<String, VoxelModel> CACHE = new HashMap<String, VoxelModel>();
    private final boolean[][] solid = new boolean[16][16];
    private final int[][] rgb = new int[16][16];

    private VoxelModel() {
    }

    static VoxelModel get(ItemLook look) {
        String key = look.itemName + "|" + look.damage + "|" + look.tint;
        VoxelModel m = CACHE.get(key);
        if (m != null) {
            return m;
        }
        try {
            m = VoxelModel.build(look);
        }
        catch (Throwable t) {
            AIAConfig.log("voxel model failed for " + key + ": " + t);
        }
        if (m != null) {
            CACHE.put(key, m);
        }
        return m;
    }

    private static VoxelModel build(ItemLook look) {
        BufferedImage base = Sprites.read(look.itemName, look.damage, false);
        if (base == null) {
            return null;
        }
        BufferedImage over = look.tint >= 0 ? Sprites.read(look.itemName, look.damage, true) : null;
        VoxelModel m = new VoxelModel();
        boolean overlayTint = look.itemName != null && look.itemName.endsWith("firework_charge");
        boolean any = false;
        for (int y = 0; y < 16; ++y) {
            for (int x = 0; x < 16; ++x) {
                int oc;
                boolean on;
                int c = base.getRGB(Math.min(base.getWidth() - 1, (int)(((float)x + 0.5f) * (float)base.getWidth() / 16.0f)), Math.min(base.getHeight() - 1, (int)(((float)y + 0.5f) * (float)base.getHeight() / 16.0f)));
                int r = c >> 16 & 0xFF;
                int g = c >> 8 & 0xFF;
                int b = c & 0xFF;
                boolean bl = on = (c >>> 24 & 0xFF) >= 128;
                if (look.tint >= 0 && !overlayTint) {
                    r = r * (look.tint >> 16 & 0xFF) / 255;
                    g = g * (look.tint >> 8 & 0xFF) / 255;
                    b = b * (look.tint & 0xFF) / 255;
                }
                if (over != null && ((oc = over.getRGB(Math.min(over.getWidth() - 1, (int)(((float)x + 0.5f) * (float)over.getWidth() / 16.0f)), Math.min(over.getHeight() - 1, (int)(((float)y + 0.5f) * (float)over.getHeight() / 16.0f)))) >>> 24 & 0xFF) >= 128) {
                    r = oc >> 16 & 0xFF;
                    g = oc >> 8 & 0xFF;
                    b = oc & 0xFF;
                    if (overlayTint) {
                        r = r * (look.tint >> 16 & 0xFF) / 255;
                        g = g * (look.tint >> 8 & 0xFF) / 255;
                        b = b * (look.tint & 0xFF) / 255;
                    }
                    on = true;
                }
                m.solid[x][y] = on;
                m.rgb[x][y] = r << 16 | g << 8 | b;
                any |= on;
            }
        }
        return any ? m : null;
    }

    private static float shade(float d) {
        d = Math.max(0.0f, d);
        return 0.5f + 0.5f * Math.min(1.0f, d / 0.8f);
    }

    void draw(float cx, float cy, float s, float angleDeg) {
        double rad = Math.toRadians(angleDeg);
        float cs = (float)Math.cos(rad);
        float sn = (float)Math.sin(rad);
        float lx = -0.42f;
        float ly = -0.55f;
        float lz = 0.72f;
        float bLeft = VoxelModel.shade(-cs * -0.42f + sn * 0.72f);
        float bRight = VoxelModel.shade(cs * -0.42f - sn * 0.72f);
        float bTop = VoxelModel.shade(0.55f);
        float bBottom = VoxelModel.shade(-0.55f);
        float bFront = VoxelModel.shade(sn * -0.42f + cs * 0.72f);
        float bBack = VoxelModel.shade(-sn * -0.42f - cs * 0.72f);
        GlStateManager.disableTexture2D();
        GlStateManager.disableLighting();
        GlStateManager.disableCull();
        GlStateManager.enableAlpha();
        GlStateManager.enableDepth();
        GlStateManager.depthMask((boolean)true);
        GlStateManager.clear((int)256);
        GlStateManager.color((float)1.0f, (float)1.0f, (float)1.0f, (float)1.0f);
        GlStateManager.pushMatrix();
        GlStateManager.translate((float)cx, (float)cy, (float)0.0f);
        GlStateManager.rotate((float)angleDeg, (float)0.0f, (float)1.0f, (float)0.0f);
        float x0 = -8.0f * s;
        float y0 = -8.0f * s;
        float zh = 1.5f * s;
        WorldRenderer wr = Tessellator.getInstance().getWorldRenderer();
        wr.begin(7, DefaultVertexFormats.POSITION_COLOR);
        for (int py = 0; py < 16; ++py) {
            for (int px = 0; px < 16; ++px) {
                if (!this.solid[px][py]) continue;
                int c = this.rgb[px][py];
                float X0 = x0 + (float)px * s;
                float X1 = X0 + s;
                float Y0 = y0 + (float)py * s;
                float Y1 = Y0 + s;
                VoxelModel.quad(wr, X0, Y0, zh, X0, Y1, zh, X1, Y1, zh, X1, Y0, zh, c, bFront);
                VoxelModel.quad(wr, X1, Y0, -zh, X1, Y1, -zh, X0, Y1, -zh, X0, Y0, -zh, c, bBack);
                if (px == 0 || !this.solid[px - 1][py]) {
                    VoxelModel.quad(wr, X0, Y0, -zh, X0, Y1, -zh, X0, Y1, zh, X0, Y0, zh, c, bLeft);
                }
                if (px == 15 || !this.solid[px + 1][py]) {
                    VoxelModel.quad(wr, X1, Y0, zh, X1, Y1, zh, X1, Y1, -zh, X1, Y0, -zh, c, bRight);
                }
                if (py == 0 || !this.solid[px][py - 1]) {
                    VoxelModel.quad(wr, X0, Y0, zh, X1, Y0, zh, X1, Y0, -zh, X0, Y0, -zh, c, bTop);
                }
                if (py != 15 && this.solid[px][py + 1]) continue;
                VoxelModel.quad(wr, X0, Y1, -zh, X1, Y1, -zh, X1, Y1, zh, X0, Y1, zh, c, bBottom);
            }
        }
        Tessellator.getInstance().draw();
        GlStateManager.popMatrix();
        GlStateManager.enableTexture2D();
        GlStateManager.enableCull();
        GlStateManager.disableDepth();
        GlStateManager.color((float)1.0f, (float)1.0f, (float)1.0f, (float)1.0f);
    }

    private static void quad(WorldRenderer wr, float ax, float ay, float az, float bx, float by, float bz, float cx, float cy, float cz, float dx, float dy, float dz, int rgb, float b) {
        int r = (int)((float)(rgb >> 16 & 0xFF) * b);
        int g = (int)((float)(rgb >> 8 & 0xFF) * b);
        int bl = (int)((float)(rgb & 0xFF) * b);
        wr.pos((double)ax, (double)ay, (double)az).color(r, g, bl, 255).endVertex();
        wr.pos((double)bx, (double)by, (double)bz).color(r, g, bl, 255).endVertex();
        wr.pos((double)cx, (double)cy, (double)cz).color(r, g, bl, 255).endVertex();
        wr.pos((double)dx, (double)dy, (double)dz).color(r, g, bl, 255).endVertex();
    }
}

