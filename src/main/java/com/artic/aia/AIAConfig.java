package com.artic.aia;

import com.artic.aia.DropCatalog;
import java.io.File;
import java.io.FileWriter;
import java.io.IOException;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.Date;
import net.minecraftforge.common.config.Configuration;

public final class AIAConfig {
    public static Configuration cfg;
    public static File dir;
    public static File logFile;
    public static boolean master;
    public static boolean flash;
    public static boolean dim;
    public static boolean sound;
    public static boolean aboveGui;
    public static boolean strict;
    public static boolean debug;
    public static float durationSec;
    public static float size;
    public static float spinSpeed;
    public static float rayIntensity;
    public static float volume;
    public static int queueLimit;
    public static String serverFilter;
    private static final String DEFAULT_HEADERS = "INSANE RARE DROP!|CRAZY RARE DROP!|VERY RARE DROP!|INSANE DROP!|RARE DROP!|PET DROP!|RARE REWARD!";
    private static String headerRaw;
    private static String[] headerList;

    private AIAConfig() {
    }

    public static void init(File configRoot) {
        dir = new File(configRoot, "animationinaction");
        dir.mkdirs();
        logFile = new File(dir, "chatlog.txt");
        cfg = new Configuration(new File(dir, "animationinaction.cfg"));
        AIAConfig.load();
    }

    private static String get(String key, String def, String comment) {
        return cfg.getString(key, "general", def, comment);
    }

    private static void put(String key, String val) {
        cfg.get("general", key, val).set(val);
    }

    private static float f(String s, float def, float min, float max) {
        try {
            float v = Float.parseFloat(s.trim());
            return Math.max(min, Math.min(max, v));
        }
        catch (Exception e) {
            return def;
        }
    }

    public static void load() {
        master = Boolean.parseBoolean(AIAConfig.get("enabled", "true", "Master switch"));
        flash = Boolean.parseBoolean(AIAConfig.get("screenFlash", "true", "White flashes at the start/end of the animation"));
        dim = Boolean.parseBoolean(AIAConfig.get("dimBackground", "true", "Darken the screen behind the item"));
        sound = Boolean.parseBoolean(AIAConfig.get("sound", "true", "Play a sound when an animation starts"));
        aboveGui = Boolean.parseBoolean(AIAConfig.get("showOverMenus", "true", "Also draw while a menu/chest GUI is open"));
        strict = Boolean.parseBoolean(AIAConfig.get("strictAntiSpoof", "true", "Only react to lines that START with a drop header AND carry the server's colour/bold formatting. Lines typed by players always start with their name, so pasted fakes are ignored."));
        debug = Boolean.parseBoolean(AIAConfig.get("debugLogChat", "false", "Write every chat line (with & colour codes) to chatlog.txt"));
        durationSec = AIAConfig.f(AIAConfig.get("durationSeconds", "5.5", "3 - 10"), 5.5f, 3.0f, 10.0f);
        size = AIAConfig.f(AIAConfig.get("itemSize", "7", "3 - 12"), 7.0f, 3.0f, 12.0f);
        spinSpeed = AIAConfig.f(AIAConfig.get("spinSpeedDegPerSec", "30", "30 - 360"), 30.0f, 30.0f, 360.0f);
        rayIntensity = AIAConfig.f(AIAConfig.get("rayIntensity", "1.0", "0.2 - 2"), 1.0f, 0.2f, 2.0f);
        volume = AIAConfig.f(AIAConfig.get("soundVolume", "0.6", "0 - 1"), 0.6f, 0.0f, 1.0f);
        int ver = Math.round(AIAConfig.f(AIAConfig.get("configVersion", "1", "internal - do not edit"), 1.0f, 0.0f, 99.0f));
        if (ver < 2) {
            spinSpeed = 30.0f;
        }
        AIAConfig.put("configVersion", "2");
        queueLimit = Math.round(AIAConfig.f(AIAConfig.get("queueLimit", "5", "1 - 10"), 5.0f, 1.0f, 10.0f));
        serverFilter = AIAConfig.get("onlyOnServerContaining", "", "Leave empty to work on every server. Example: fakepixel (matches against the server address you joined with)");
        headerRaw = AIAConfig.get("dropHeaders", headerRaw, "Chat lines must START with one of these (separated by |) to be treated as a drop. Edit if your server words them differently.");
        AIAConfig.rebuildHeaders();
        StringBuilder merged = new StringBuilder(headerRaw);
        for (String d : DEFAULT_HEADERS.split("\\|")) {
            boolean have = false;
            for (String h : headerList) {
                if (!h.equalsIgnoreCase(d)) continue;
                have = true;
            }
            if (have) continue;
            merged.append('|').append(d);
        }
        if (!merged.toString().equals(headerRaw)) {
            headerRaw = merged.toString();
            AIAConfig.put("dropHeaders", headerRaw);
            AIAConfig.rebuildHeaders();
        }
        cfg.save();
    }

    public static void save() {
        AIAConfig.put("enabled", String.valueOf(master));
        AIAConfig.put("screenFlash", String.valueOf(flash));
        AIAConfig.put("dimBackground", String.valueOf(dim));
        AIAConfig.put("sound", String.valueOf(sound));
        AIAConfig.put("showOverMenus", String.valueOf(aboveGui));
        AIAConfig.put("strictAntiSpoof", String.valueOf(strict));
        AIAConfig.put("debugLogChat", String.valueOf(debug));
        AIAConfig.put("durationSeconds", String.valueOf(durationSec));
        AIAConfig.put("itemSize", String.valueOf(size));
        AIAConfig.put("spinSpeedDegPerSec", String.valueOf(spinSpeed));
        AIAConfig.put("rayIntensity", String.valueOf(rayIntensity));
        AIAConfig.put("soundVolume", String.valueOf(volume));
        AIAConfig.put("queueLimit", String.valueOf(queueLimit));
        DropCatalog.saveInto(cfg);
        cfg.save();
    }

    private static void rebuildHeaders() {
        ArrayList<String> out = new ArrayList<String>();
        for (String s : headerRaw.split("\\|")) {
            String t = s.trim();
            if (t.isEmpty()) continue;
            out.add(t);
        }
        Collections.sort(out, new Comparator<String>(){

            @Override
            public int compare(String a, String b) {
                return b.length() - a.length();
            }
        });
        headerList = out.toArray(new String[out.size()]);
    }

    public static String[] headers() {
        if (headerList == null) {
            AIAConfig.rebuildHeaders();
        }
        return headerList;
    }

    public static synchronized void log(String line) {
        if (logFile == null) {
            return;
        }
        FileWriter w = null;
        try {
            w = new FileWriter(logFile, true);
            w.write(new SimpleDateFormat("HH:mm:ss").format(new Date()) + "  " + line + "\n");
        }
        catch (IOException iOException) {
        }
        finally {
            if (w != null) {
                try {
                    w.close();
                }
                catch (IOException iOException) {}
            }
        }
    }

    static {
        master = true;
        flash = true;
        dim = true;
        sound = true;
        aboveGui = true;
        strict = true;
        debug = false;
        durationSec = 5.5f;
        size = 7.0f;
        spinSpeed = 30.0f;
        rayIntensity = 1.0f;
        volume = 0.6f;
        queueLimit = 5;
        serverFilter = "";
        headerRaw = DEFAULT_HEADERS;
    }
}

