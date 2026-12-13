package com.artic.aia;

import com.artic.aia.AIAConfig;
import com.artic.aia.AnimationManager;
import com.artic.aia.Category;
import com.artic.aia.DropCatalog;
import com.artic.aia.DropEntry;
import com.artic.aia.Rarity;
import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ServerData;
import net.minecraftforge.client.event.ClientChatReceivedEvent;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;

public class ChatDetector {
    private static final String CODE = "\u00a7[0-9a-fk-orA-FK-OR]";
    private static final Pattern CODES = Pattern.compile("\u00a7[0-9a-fk-orA-FK-OR]");
    private static final Pattern STYLE_ONLY_PREFIX = Pattern.compile("(?:\\s|\u00a7[0-9a-fk-orA-FK-OR])*");
    private static final Pattern HAS_STYLE = Pattern.compile(".*\u00a7[0-9a-fA-FlL].*", 32);
    private static final Pattern NAME_COLOUR = Pattern.compile("\u00a7([0-9a-fA-F])");
    private static final Pattern MF_TAIL = Pattern.compile("\\s*\\([^()]*(?:Magic\\s*Find|\\bMF\\b|\u272f)[^()]*\\)\\s*$", 2);
    private static final Pattern LEADING_JUNK = Pattern.compile("^[\\s:!\\-\u2013\u2014]+");
    private static final Pattern OTHER_PLAYER = Pattern.compile("(?:^|\\s)(?:\\[[^\\]]{1,12}\\]\\s*)?([A-Za-z0-9_]{3,16})\\s+(?:has\\s+)?(?:found|got|obtained|received|unlocked|dropped|opened|looted)\\b", 2);
    private static final Pattern DROP_HEADER = Pattern.compile("^((?:[A-Z]{2,}\\s+){0,3}(?:DROP|CROP|CATCH|FIND|REWARD|PRISTINE)!)");
    private static final Pattern UNLOCK = Pattern.compile("^(?:\\[[^\\]]{1,16}\\]\\s*)*([A-Za-z0-9_]{3,16})\\s+(?:has\\s+)?(?:unlocked|obtained|received|looted|earned|claimed)\\s+(.+?)\\s*!?\\s*$", 2);
    private static final Pattern YOU_FOUND = Pattern.compile("^You\\s+(?:have\\s+)?(?:just\\s+)?(?:found|obtained|got|received|uncovered|unearthed|dug\\s+out|discovered|collected|mined|looted|fished\\s+up|caught)\\s+(.+?)\\s*!?\\s*$", 2);
    private static final Pattern ANY_STYLE = Pattern.compile(".*\u00a7[0-9a-fA-FlLrR].*", 32);
    private static final Pattern TRAILING_COUNT = Pattern.compile("(?:\\s*\\(\\d+\\))+\\s*$");
    private static final Pattern QTY_WRAP = Pattern.compile("^\\(\\s*(?:\\d+\\s*[xX]\\s*)?(.+?)\\s*\\)$");
    private static final Pattern QTY_PREFIX = Pattern.compile("^\\d+\\s*[xX]\\s+");
    private static final Pattern LEAD_IN = Pattern.compile("^(?:(?:you\\s+)?(?:dug\\s+out|found|got|obtained|received|caught|fished\\s+up|looted|unearthed)\\s+)?(?:an?\\s+|the\\s+)?", 2);
    private static final Pattern QTY_SUFFIX = Pattern.compile("\\s*\\(?\\s*(?:[xX]\\s*\\d[\\d,]*|\\d[\\d,]*\\s*[xX])\\s*\\)?\\s*$");
    private static final Pattern END_PUNCT = Pattern.compile("[\\s.!]+$");
    private final Map<String, Long> recent = new HashMap<String, Long>();

    public ChatDetector() {
        // items the server never announces in chat are detected from the inventory instead
        MinecraftForge.EVENT_BUS.register((Object)new InventoryDetector());
    }

    @SubscribeEvent
    public void onChat(ClientChatReceivedEvent e) {
        if (e.type == 2 || e.message == null) {
            return;
        }
        try {
            this.handle(e.message.getFormattedText());
        }
        catch (Throwable t) {
            AIAConfig.log("ERROR in ChatDetector: " + t);
        }
    }

    private void handle(String formatted) {
        String rest;
        Matcher hm;
        String plain = CODES.matcher(formatted).replaceAll("").trim();
        if (AIAConfig.debug) {
            AIAConfig.log("LINE  " + formatted.replace('\u00a7', '&'));
        }
        if (!AIAConfig.master || !ChatDetector.serverAllowed()) {
            return;
        }
        Minecraft mc = Minecraft.getMinecraft();
        String me = mc.thePlayer != null ? mc.thePlayer.getName() : "";
        String header = null;
        for (String h : AIAConfig.headers()) {
            if (!plain.startsWith(h)) continue;
            header = h;
            break;
        }
        if (header == null && (hm = DROP_HEADER.matcher(plain)).find()) {
            header = hm.group(1);
        }
        if (header != null) {
            Matcher om;
            if (AIAConfig.strict) {
                int idx = formatted.indexOf(header);
                if (idx < 0) {
                    ChatDetector.reject("header is split by formatting codes");
                    return;
                }
                String prefix = formatted.substring(0, idx);
                if (!STYLE_ONLY_PREFIX.matcher(prefix).matches()) {
                    ChatDetector.reject("text before header");
                    return;
                }
                if (!HAS_STYLE.matcher(prefix).matches()) {
                    ChatDetector.reject("header carries no colour/bold (not a server line)");
                    return;
                }
            }
            if ((om = OTHER_PLAYER.matcher(rest = LEADING_JUNK.matcher(plain.substring(header.length())).replaceFirst("").trim())).find()) {
                String who = om.group(1);
                if (!who.equalsIgnoreCase("you") && !who.equalsIgnoreCase(me)) {
                    ChatDetector.reject("line is about another player: " + who);
                    return;
                }
                rest = LEADING_JUNK.matcher(rest.substring(om.end())).replaceFirst("").trim();
            }
        } else {
            Matcher um = UNLOCK.matcher(plain);
            if (um.find()) {
                if (AIAConfig.strict && !ANY_STYLE.matcher(formatted).matches()) {
                    ChatDetector.reject("unlock line has no server formatting");
                    return;
                }
                if (!um.group(1).equalsIgnoreCase(me)) {
                    ChatDetector.reject("someone else unlocked it: " + um.group(1));
                    return;
                }
                header = "unlocked";
                rest = um.group(2).trim();
            } else {
                Matcher ym = YOU_FOUND.matcher(plain);
                if (!ym.find()) {
                    return;
                }
                if (AIAConfig.strict && !ANY_STYLE.matcher(formatted).matches()) {
                    ChatDetector.reject("found line has no server formatting");
                    return;
                }
                header = "you found";
                rest = ym.group(1).trim();
            }
        }
        long now = System.currentTimeMillis();
        Long last = this.recent.get(plain);
        if (last != null && now - last < 2500L) {
            ChatDetector.reject("duplicate within 2.5s");
            return;
        }
        this.recent.put(plain, now);
        if (this.recent.size() > 64) {
            Iterator<Map.Entry<String, Long>> it = this.recent.entrySet().iterator();
            while (it.hasNext()) {
                if (now - it.next().getValue() <= 10000L) continue;
                it.remove();
            }
        }
        String body = ChatDetector.cleanBody(rest);
        DropEntry match = null;
        for (DropEntry d : DropCatalog.ALL) {
            if (!d.matches(header, body)) continue;
            match = d;
            break;
        }
        if (match == null) {
            if (AIAConfig.debug) {
                AIAConfig.log("  -> drop line, but no catalog entry matches: " + body);
            }
            return;
        }
        if (!match.enabled) {
            if (AIAConfig.debug) {
                AIAConfig.log("  -> matched " + match.id + " but it is switched off");
            }
            return;
        }
        String name = match.name;
        if (match.category == Category.PETS) {
            name = match.name;
        } else if (!match.book && match.pattern != null) {
            Matcher nm = match.pattern.matcher(body);
            if (nm.find() && !nm.group().trim().isEmpty() && nm.group().trim().length() <= 40) {
                name = nm.group().trim();
            }
        } else if (!match.book && !body.isEmpty() && body.length() <= 40) {
            name = body;
        }
        Rarity rarity = match.override;
        if (rarity == null && !match.fixedRarity) {
            rarity = ChatDetector.detectRarity(formatted, header, name);
        }
        if (rarity == null) {
            rarity = match.defaultRarity;
        }
        if (match.id.endsWith("_exp_boost")) {
            char tier = ChatDetector.nameColour(formatted, name);
            if (tier == 'f' || tier == 'a' || tier == '7') {
                ChatDetector.reject("exp boost below Rare (20%/30%) is ignored");
                return;
            }
            if (tier == '9') {
                name = name + " (40%)";
            } else if (tier == '5') {
                name = name + " (50%)";
            }
        }
        if (InventoryDetector.isInventoryOnly(match.id)) {
            ChatDetector.reject(match.id + " is animated from the inventory only, chat line ignored");
            return;
        }
        if (AIAConfig.debug) {
            AIAConfig.log("  -> TRIGGER " + match.id + " as \"" + name + "\" (" + (Object)((Object)rarity) + ")");
        }
        if (InventoryDetector.isWatched(match.id)) {
            if (InventoryDetector.firedRecently(match.id)) {
                ChatDetector.reject("inventory detection already played " + match.id);
                return;
            }
            InventoryDetector.markFired(match.id);
        }
        AnimationManager.INSTANCE.submit(match, name, rarity, false);
    }

    private static String cleanBody(String rest) {
        Matcher q;
        String b = rest.trim();
        for (int i = 0; i < 4; ++i) {
            String before = b;
            b = TRAILING_COUNT.matcher(b).replaceFirst("");
            b = MF_TAIL.matcher(b).replaceFirst("");
            if ((b = b.trim()).equals(before)) break;
        }
        if ((q = QTY_WRAP.matcher(b)).find()) {
            b = q.group(1).trim();
        }
        b = QTY_PREFIX.matcher(b).replaceFirst("").trim();
        b = LEAD_IN.matcher(b).replaceFirst("").trim();
        b = QTY_SUFFIX.matcher(b).replaceFirst("").trim();
        return END_PUNCT.matcher(b).replaceFirst("").trim();
    }

    private static void reject(String why) {
        if (AIAConfig.debug) {
            AIAConfig.log("  -> rejected: " + why);
        }
    }

    private static Rarity detectRarity(String formatted, String header, String itemName) {
        int at;
        int n = at = itemName == null ? -1 : formatted.lastIndexOf(itemName);
        if (at < 0) {
            int idx = formatted.indexOf(header);
            if (idx < 0) {
                return null;
            }
            at = formatted.length();
            Matcher m = NAME_COLOUR.matcher(formatted.substring(idx + header.length()));
            while (m.find()) {
                Rarity r = Rarity.fromCode(m.group(1).charAt(0));
                if (r == null || r == Rarity.COMMON) continue;
                return r;
            }
            return null;
        }
        char colour = '\u0000';
        String before = formatted.substring(0, at);
        int i = 0;
        while (i + 1 < before.length()) {
            if (before.charAt(i) == '\u00a7') {
                char c = Character.toLowerCase(before.charAt(i + 1));
                if (c == 'r') {
                    colour = '\u0000';
                } else if (c >= '0' && c <= '9' || c >= 'a' && c <= 'f') {
                    colour = c;
                }
                ++i;
            }
            ++i;
        }
        if (colour == '\u0000') {
            return null;
        }
        Rarity r = Rarity.fromCode(colour);
        return r == null || r == Rarity.COMMON ? null : r;
    }

    private static char nameColour(String formatted, String itemName) {
        int at = itemName == null ? -1 : formatted.lastIndexOf(itemName);
        if (at < 0) {
            return '\u0000';
        }
        char colour = '\u0000';
        String before = formatted.substring(0, at);
        int i = 0;
        while (i + 1 < before.length()) {
            if (before.charAt(i) == '\u00a7') {
                char c = Character.toLowerCase(before.charAt(i + 1));
                if (c == 'r') {
                    colour = '\u0000';
                } else if (c >= '0' && c <= '9' || c >= 'a' && c <= 'f') {
                    colour = c;
                }
                ++i;
            }
            ++i;
        }
        return colour;
    }

    private static boolean serverAllowed() {
        String f;
        String string = f = AIAConfig.serverFilter == null ? "" : AIAConfig.serverFilter.trim().toLowerCase();
        if (f.isEmpty()) {
            return true;
        }
        ServerData sd = Minecraft.getMinecraft().getCurrentServerData();
        return sd != null && sd.serverIP != null && sd.serverIP.toLowerCase().contains(f);
    }
}

