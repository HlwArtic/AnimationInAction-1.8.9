package com.artic.aia;

import com.artic.aia.AIAConfig;
import com.artic.aia.ItemLook;
import com.artic.aia.Sprites;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.InputStream;
import java.util.Base64;
import java.util.HashMap;
import java.util.Map;
import javax.imageio.ImageIO;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.client.renderer.texture.ITextureObject;
import net.minecraft.util.ResourceLocation;

public final class CustomSkulls
implements ItemLook.CustomProvider {
    private final Map<String, String> values = new HashMap<String, String>();

    @Override
    public String textureValue(String spec) {
        String cached = this.values.get(spec);
        if (cached != null) {
            return cached;
        }
        String v = null;
        try {
            v = this.create(spec);
        }
        catch (Throwable t) {
            AIAConfig.log("custom head failed (" + spec + "): " + t);
        }
        if (v != null) {
            this.values.put(spec, v);
        }
        return v;
    }

    private String create(String spec) throws Exception {
        BufferedImage img = spec.startsWith("file:") ? CustomSkulls.readBundled(spec.substring(5)) : (spec.startsWith("sprite:") ? CustomSkulls.fromSprite(spec.substring(7)) : null);
        if (img == null) {
            return null;
        }
        String name = "aia" + Integer.toHexString(spec.hashCode()) + Integer.toHexString(spec.length());
        Minecraft.getMinecraft().getTextureManager().loadTexture(new ResourceLocation("skins/" + name), (ITextureObject)new DynamicTexture(img));
        String json = "{\"textures\":{\"SKIN\":{\"url\":\"http://textures.minecraft.net/texture/" + name + "\"}}}";
        return Base64.getEncoder().encodeToString(json.getBytes("UTF-8"));
    }

    private static BufferedImage readBundled(String name) throws Exception {
        InputStream in = CustomSkulls.class.getResourceAsStream("/assets/animationinaction/skulls/" + name + ".png");
        if (in == null) {
            return null;
        }
        try {
            BufferedImage bufferedImage = ImageIO.read(in);
            return bufferedImage;
        }
        finally {
            in.close();
        }
    }

    private static BufferedImage fromSprite(String spec) {
        int[][] faces;
        String[] p = spec.split("\\|");
        int damage = 0;
        try {
            if (p.length > 1) {
                damage = Integer.parseInt(p[1].trim());
            }
        }
        catch (NumberFormatException numberFormatException) {
            // empty catch block
        }
        BufferedImage sprite = Sprites.read(p[0], damage, false);
        if (sprite == null) {
            return null;
        }
        long r = 0L;
        long g = 0L;
        long b = 0L;
        long n = 0L;
        for (int y = 0; y < sprite.getHeight(); ++y) {
            for (int x = 0; x < sprite.getWidth(); ++x) {
                int c = sprite.getRGB(x, y);
                if ((c >>> 24 & 0xFF) <= 128) continue;
                r += (long)(c >> 16 & 0xFF);
                g += (long)(c >> 8 & 0xFF);
                b += (long)(c & 0xFF);
                ++n;
            }
        }
        Color bg = n == 0L ? new Color(0x303030) : new Color((int)((double)(r / n) * 0.5), (int)((double)(g / n) * 0.5), (int)((double)(b / n) * 0.5));
        BufferedImage skin = new BufferedImage(128, 128, 2);
        Graphics2D gr = skin.createGraphics();
        gr.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR);
        for (int[] f : faces = new int[][]{{16, 0}, {32, 0}, {0, 16}, {16, 16}, {32, 16}, {48, 16}}) {
            gr.setColor(bg);
            gr.fillRect(f[0], f[1], 16, 16);
            gr.drawImage(sprite, f[0], f[1], 16, 16, null);
        }
        gr.dispose();
        return skin;
    }
}

