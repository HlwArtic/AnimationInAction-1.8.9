package com.artic.aia;

import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.regex.Pattern;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ServerData;
import net.minecraft.item.ItemStack;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;

/**
 * Triggers drop animations for items that the server never announces in chat.
 *
 * Which items are watched is listed (by catalog id) in assets/animationinaction/invdetect.txt.
 * Each client tick the main inventory is scanned; when the total count of a watched item goes UP
 * while no GUI is open, its animation is played. Counts are re-baselined silently while a GUI is
 * open, for a moment after one closes, and for a few seconds after joining a world or respawning,
 * so chest/bazaar/auction withdrawals and inventory syncs never count as drops.
 */
public class InventoryDetector {
    private static final Pattern CODES = Pattern.compile("\u00a7[0-9a-fk-orA-FK-OR]");
    private static final int SETTLE_TICKS = 100;
    private static final int GUI_GRACE_TICKS = 15;
    private static final long RECENT_MS = 6000L;
    private static final Map<String, Long> FIRED = new HashMap<String, Long>();
    private static Set<String> watchedIds;
    private static final Set<String> ONLY_IDS = new HashSet<String>();

    private final List<DropEntry> watched = new ArrayList<DropEntry>();
    private int watchedForSize = -1;
    private Map<String, Integer> baseline = new HashMap<String, Integer>();
    private Object lastWorld;
    private Object lastPlayer;
    private int settle;
    private int grace;
    private boolean guiWasOpen;
    private boolean reportedError;

    /** ids of catalog entries that are detected from the inventory instead of (or as well as) chat */
    private static synchronized Set<String> ids() {
        if (watchedIds == null) {
            Set<String> out = new HashSet<String>();
            InputStream in = null;
            try {
                in = InventoryDetector.class.getResourceAsStream("/assets/animationinaction/invdetect.txt");
                if (in != null) {
                    BufferedReader r = new BufferedReader(new InputStreamReader(in, "UTF-8"));
                    String line;
                    while ((line = r.readLine()) != null) {
                        line = line.trim();
                        if (line.isEmpty() || line.charAt(0) == '#') continue;
                        String[] parts = line.split("\\s+");
                        out.add(parts[0]);
                        if (parts.length > 1 && parts[1].equalsIgnoreCase("only")) {
                            ONLY_IDS.add(parts[0]);
                        }
                    }
                }
            }
            catch (Throwable t) {
                AIAConfig.log("invdetect.txt not readable: " + t);
            }
            finally {
                try { if (in != null) in.close(); } catch (Throwable ignored) { }
            }
            watchedIds = out;
        }
        return watchedIds;
    }

    /** items listed as "<id> only": chat lines for them are ignored, the animation comes from the inventory alone */
    public static boolean isInventoryOnly(String id) {
        InventoryDetector.ids();
        return ONLY_IDS.contains(id);
    }

    public static boolean isWatched(String id) {
        return InventoryDetector.ids().contains(id);
    }

    public static synchronized boolean firedRecently(String id) {
        Long t = FIRED.get(id);
        return t != null && System.currentTimeMillis() - t < RECENT_MS;
    }

    public static synchronized void markFired(String id) {
        FIRED.put(id, System.currentTimeMillis());
    }

    @SubscribeEvent
    public void onTick(TickEvent.ClientTickEvent e) {
        if (e.phase != TickEvent.Phase.END) {
            return;
        }
        try {
            this.tick();
        }
        catch (Throwable t) {
            if (!this.reportedError) {
                this.reportedError = true;
                AIAConfig.log("ERROR in InventoryDetector: " + t);
            }
        }
    }

    private void tick() {
        Minecraft mc = Minecraft.getMinecraft();
        Object player = mc.thePlayer;
        Object world = mc.theWorld;
        if (player == null || world == null) {
            this.lastPlayer = null;
            this.lastWorld = null;
            this.baseline = new HashMap<String, Integer>();
            return;
        }
        if (player != this.lastPlayer || world != this.lastWorld) {
            this.lastPlayer = player;
            this.lastWorld = world;
            this.baseline = new HashMap<String, Integer>();
            this.settle = 100;
        }
        this.refreshWatched();
        if (this.watched.isEmpty()) {
            return;
        }
        Map<String, String> shown = new HashMap<String, String>();
        Map<String, Integer> now = this.count(mc.thePlayer.inventory.mainInventory, shown);
        boolean gui = mc.currentScreen != null;
        if (gui) {
            this.guiWasOpen = true;
        } else if (this.guiWasOpen) {
            this.guiWasOpen = false;
            this.grace = 15;
        }
        if (this.settle > 0) {
            --this.settle;
            this.baseline = now;
            return;
        }
        if (gui) {
            this.baseline = now;
            return;
        }
        if (this.grace > 0) {
            --this.grace;
            this.baseline = now;
            return;
        }
        if (!AIAConfig.master || !InventoryDetector.serverAllowed()) {
            this.baseline = now;
            return;
        }
        Map<String, Integer> before = this.baseline;
        this.baseline = now;
        for (DropEntry d : this.watched) {
            Integer n = now.get(d.id);
            Integer o = before.get(d.id);
            if (n == null || n <= (o == null ? 0 : o)) continue;
            InventoryDetector.fire(d, shown.get(d.id), n - (o == null ? 0 : o));
        }
    }

    private void refreshWatched() {
        if (this.watchedForSize == DropCatalog.ALL.size()) {
            return;
        }
        this.watchedForSize = DropCatalog.ALL.size();
        this.watched.clear();
        Set<String> want = InventoryDetector.ids();
        for (DropEntry d : DropCatalog.ALL) {
            if (d.pattern != null && want.contains(d.id)) {
                this.watched.add(d);
            }
        }
    }

    private Map<String, Integer> count(ItemStack[] inv, Map<String, String> shown) {
        Map<String, Integer> out = new HashMap<String, Integer>();
        if (inv == null) {
            return out;
        }
        for (ItemStack st : inv) {
            if (st == null) continue;
            String raw = st.getDisplayName();
            if (raw == null) continue;
            String plain = CODES.matcher(raw).replaceAll("").trim();
            if (plain.isEmpty()) continue;
            for (DropEntry d : this.watched) {
                if (!d.pattern.matcher(plain).matches()) continue;
                Integer c = out.get(d.id);
                out.put(d.id, (c == null ? 0 : c) + Math.max(1, st.stackSize));
                if (!shown.containsKey(d.id)) {
                    shown.put(d.id, raw);
                }
                break;
            }
        }
        return out;
    }

    private static void fire(DropEntry d, String raw, int gained) {
        if (!d.enabled) {
            return;
        }
        if (InventoryDetector.firedRecently(d.id)) {
            if (AIAConfig.debug) {
                AIAConfig.log("INV   " + d.id + " gained but an animation for it just played (chat or inventory)");
            }
            return;
        }
        InventoryDetector.markFired(d.id);
        String plain = raw == null ? "" : CODES.matcher(raw).replaceAll("").trim();
        String name = !plain.isEmpty() && plain.length() <= 40 ? plain : d.name;
        Rarity rarity = d.override;
        if (rarity == null && !d.fixedRarity) {
            rarity = InventoryDetector.colourRarity(raw);
        }
        if (rarity == null) {
            rarity = d.defaultRarity;
        }
        if (AIAConfig.debug) {
            AIAConfig.log("INV   -> TRIGGER " + d.id + " as \"" + name + "\" (" + (Object)((Object)rarity) + ") +" + gained);
        }
        AnimationManager.INSTANCE.submit(d, name, rarity, false);
    }

    private static Rarity colourRarity(String raw) {
        if (raw == null) {
            return null;
        }
        for (int i = 0; i + 1 < raw.length(); ++i) {
            if (raw.charAt(i) != '\u00a7') continue;
            char c = Character.toLowerCase(raw.charAt(i + 1));
            if (c >= '0' && c <= '9' || c >= 'a' && c <= 'f') {
                Rarity r = Rarity.fromCode(c);
                return r == null || r == Rarity.COMMON ? null : r;
            }
        }
        return null;
    }

    private static boolean serverAllowed() {
        String f = AIAConfig.serverFilter == null ? "" : AIAConfig.serverFilter.trim().toLowerCase();
        if (f.isEmpty()) {
            return true;
        }
        ServerData sd = Minecraft.getMinecraft().getCurrentServerData();
        return sd != null && sd.serverIP != null && sd.serverIP.toLowerCase().contains(f);
    }
}
