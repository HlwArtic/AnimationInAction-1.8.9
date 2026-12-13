package com.artic.aia;

import com.artic.aia.AIAConfig;
import com.artic.aia.DropAnimation;
import com.artic.aia.DropCatalog;
import com.artic.aia.DropEntry;
import com.artic.aia.ItemLook;
import com.artic.aia.Rarity;
import com.artic.aia.SkullTextures;
import com.artic.aia.SoundPlayer;
import com.artic.aia.VoxelModel;
import java.util.Iterator;
import java.util.LinkedList;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.ScaledResolution;
import net.minecraft.item.ItemStack;
import net.minecraft.util.EnumChatFormatting;
import net.minecraftforge.client.event.GuiScreenEvent;
import net.minecraftforge.client.event.RenderGameOverlayEvent;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;

public class AnimationManager {
    public static final AnimationManager INSTANCE = new AnimationManager();
    private static final int MAX_WAIT_TICKS = 10;
    private final LinkedList<Pending> pending = new LinkedList();
    private final LinkedList<DropAnimation> queue = new LinkedList();
    private DropAnimation current;
    private int warmIdx;
    private int warmTick;

    public void submit(DropEntry entry, String name, Rarity rarity, boolean immediate) {
        Pending p = new Pending(entry, name, rarity);
        if (!immediate && this.needsInventory(entry)) {
            this.pending.add(p);
        } else {
            this.enqueue(this.build(p));
        }
    }

    private boolean needsInventory(DropEntry e) {
        return e.preferInventory;
    }

    private void enqueue(DropAnimation a) {
        if (this.queue.size() >= Math.max(1, AIAConfig.queueLimit)) {
            return;
        }
        this.queue.add(a);
    }

    private DropAnimation build(Pending p) {
        DropEntry e = p.entry;
        ItemLook look = e.look;
        ItemStack st = null;
        VoxelModel vox = null;
        if (e.preferInventory) {
            st = this.findInInventory(p);
        }
        if (st == null) {
            st = look.stack().copy();
            if (look.mode() == ItemLook.Mode.VOXEL) {
                vox = VoxelModel.get(look);
            }
        }
        st.stackSize = 1;
        SkullTextures.warm(st);
        return new DropAnimation(e, p.name, p.rarity, st, vox);
    }

    @SubscribeEvent
    public void onTick(TickEvent.ClientTickEvent e) {
        if (e.phase != TickEvent.Phase.END) {
            return;
        }
        Minecraft mc = Minecraft.getMinecraft();
        if (mc.thePlayer == null || mc.theWorld == null) {
            this.pending.clear();
            this.queue.clear();
            this.current = null;
            this.warmIdx = 0;
            return;
        }
        if ((++this.warmTick & 1) == 0 && this.warmIdx < DropCatalog.ALL.size()) {
            DropEntry d = DropCatalog.ALL.get(this.warmIdx++);
            if (d.enabled && d.look.hasTexture()) {
                SkullTextures.warm(d.look.stack());
            }
        }
        Iterator it = this.pending.iterator();
        while (it.hasNext()) {
            Pending p = (Pending)it.next();
            ++p.age;
            if (this.findInInventory(p) == null && p.age < 10) continue;
            it.remove();
            this.enqueue(this.build(p));
        }
        if (this.current != null && this.current.finished(Minecraft.getSystemTime())) {
            this.current = null;
        }
        if (this.current == null && !this.queue.isEmpty()) {
            this.current = this.queue.poll();
            SoundPlayer.play(this.current.rarity);
        }
    }

    @SubscribeEvent
    public void onOverlay(RenderGameOverlayEvent.Post e) {
        if (e.type != RenderGameOverlayEvent.ElementType.ALL) {
            return;
        }
        Minecraft mc = Minecraft.getMinecraft();
        if (mc.currentScreen != null && AIAConfig.aboveGui) {
            return;
        }
        this.draw(mc, e.resolution);
    }

    @SubscribeEvent
    public void onScreen(GuiScreenEvent.DrawScreenEvent.Post e) {
        if (!AIAConfig.aboveGui) {
            return;
        }
        Minecraft mc = Minecraft.getMinecraft();
        this.draw(mc, new ScaledResolution(mc));
    }

    private void draw(Minecraft mc, ScaledResolution sr) {
        DropAnimation a = this.current;
        if (a == null) {
            return;
        }
        if (a.finished(Minecraft.getSystemTime())) {
            return;
        }
        a.render(mc, sr.getScaledWidth(), sr.getScaledHeight());
    }

    private static String strip(String s) {
        String r = EnumChatFormatting.getTextWithoutFormattingCodes((String)s);
        return r == null ? "" : r.trim();
    }

    private ItemStack findInInventory(Pending p) {
        Minecraft mc = Minecraft.getMinecraft();
        if (mc.thePlayer == null) {
            return null;
        }
        ItemStack[] inv = mc.thePlayer.inventory.mainInventory;
        String want = p.name.toLowerCase();
        boolean usePattern = p.entry.pattern != null && !p.entry.generic;
        for (ItemStack st : inv) {
            if (st == null || st.getItem() == null) continue;
            String n = AnimationManager.strip(st.getDisplayName());
            String nl = n.toLowerCase();
            if (nl.equals(want) || want.length() > 3 && nl.contains(want)) {
                return st.copy();
            }
            if (!usePattern || !p.entry.pattern.matcher(n).find()) continue;
            return st.copy();
        }
        return null;
    }

    private static class Pending {
        final DropEntry entry;
        final String name;
        final Rarity rarity;
        int age;

        Pending(DropEntry e, String n, Rarity r) {
            this.entry = e;
            this.name = n;
            this.rarity = r;
        }
    }
}

