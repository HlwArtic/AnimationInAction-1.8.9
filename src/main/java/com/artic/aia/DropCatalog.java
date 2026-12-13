package com.artic.aia;

import com.artic.aia.AIAConfig;
import com.artic.aia.Category;
import com.artic.aia.DropEntry;
import com.artic.aia.ItemLook;
import com.artic.aia.Rarity;
import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.regex.Pattern;
import net.minecraftforge.common.config.Configuration;

public final class DropCatalog {
    public static final List<DropEntry> ALL = new ArrayList<DropEntry>();
    private static final Map<Category, List<DropEntry>> BY_CAT = new EnumMap<Category, List<DropEntry>>(Category.class);
    private static final Map<Category, List<Row>> ROWS = new EnumMap<Category, List<Row>>(Category.class);
    private static final Random RNG = new Random();
    private static boolean built;

    private DropCatalog() {
    }

    /*
     * WARNING - Removed try catching itself - possible behaviour change.
     */
    private static synchronized void build() {
        if (built) {
            return;
        }
        built = true;
        for (Category category : Category.values()) {
            BY_CAT.put(category, new ArrayList());
        }
        BufferedReader r = null;
        try {
            String line;
            InputStream in = DropCatalog.class.getResourceAsStream("/assets/animationinaction/drops.tsv");
            if (in == null) {
                AIAConfig.log("drops.tsv is missing from the jar!");
                return;
            }
            r = new BufferedReader(new InputStreamReader(in, "UTF-8"));
            while ((line = r.readLine()) != null) {
                String[] stringArray;
                if (line.isEmpty() || line.charAt(0) == '#' || (stringArray = line.split("\t", -1)).length < 9) continue;
                try {
                    Category cat = Category.valueOf(stringArray[1]);
                    Rarity rar = Rarity.valueOf(stringArray[3]);
                    Pattern p = stringArray[4].isEmpty() ? null : Pattern.compile(stringArray[4], 2);
                    DropEntry d = new DropEntry(cat, stringArray[0], stringArray[2], p, rar, ItemLook.parse(stringArray[7], stringArray[8]));
                    if (!stringArray[5].isEmpty()) {
                        d.headers = stringArray[5].split("\\|");
                    }
                    for (String f : stringArray[6].split(",")) {
                        if ((f = f.trim()).equals("book")) {
                            d.book = true;
                            continue;
                        }
                        if (f.equals("inv")) {
                            d.preferInventory = true;
                            continue;
                        }
                        if (f.equals("catch")) {
                            d.generic = true;
                            continue;
                        }
                        if (f.equals("fixed")) {
                            d.fixedRarity = true;
                            continue;
                        }
                        if (f.startsWith("group:")) {
                            d.group = f.substring(6);
                            continue;
                        }
                        if (!f.startsWith("section:")) continue;
                        d.section = f.substring(8);
                    }
                    if (p == null) {
                        d.generic = true;
                    }
                    ALL.add(d);
                    BY_CAT.get((Object)cat).add(d);
                }
                catch (Exception bad) {
                    AIAConfig.log("bad drops.tsv line: " + line.substring(0, Math.min(60, line.length())) + " -> " + bad);
                }
            }
        }
        catch (Exception e) {
            AIAConfig.log("could not read drops.tsv: " + e);
        }
        finally {
            if (r != null) {
                try {
                    r.close();
                }
                catch (Exception exception) {}
            }
        }
        DropCatalog.buildRows();
    }

    private static void buildRows() {
        for (Category c : Category.values()) {
            ArrayList<Row> rows = new ArrayList<Row>();
            LinkedHashMap<String, ArrayList<DropEntry>> groups = new LinkedHashMap<String, ArrayList<DropEntry>>();
            ArrayList<Object> order = new ArrayList<Object>();
            for (DropEntry dropEntry : BY_CAT.get((Object)c)) {
                if (dropEntry.section != null) {
                    order.add(dropEntry.section);
                }
                if (dropEntry.group == null) {
                    order.add(dropEntry);
                    continue;
                }
                ArrayList<DropEntry> g = (ArrayList<DropEntry>)groups.get(dropEntry.group);
                if (g == null) {
                    g = new ArrayList<DropEntry>();
                    groups.put(dropEntry.group, g);
                    order.add(g);
                }
                g.add(dropEntry);
            }
            for (Object o : order) {
                Row r;
                if (o instanceof String) {
                    r = new Row((String)o, null, true);
                } else if (o instanceof DropEntry) {
                    DropEntry d = (DropEntry)o;
                    r = new Row(d.name, null, false);
                    r.members.add(d);
                } else {
                    List g = (List)o;
                    r = new Row("All " + DropCatalog.titleCase(((DropEntry)g.get(0)).group) + " (" + g.size() + ")", DropCatalog.summarize(g), false);
                    r.members.addAll(g);
                }
                rows.add(r);
            }
            ROWS.put(c, rows);
        }
    }

    private static String titleCase(String key) {
        StringBuilder sb = new StringBuilder();
        for (String w : key.split("_")) {
            if (w.isEmpty()) continue;
            if (sb.length() > 0) {
                sb.append(' ');
            }
            sb.append(Character.toUpperCase(w.charAt(0))).append(w.substring(1));
        }
        return sb.toString();
    }

    private static String summarize(List<DropEntry> g) {
        int suf;
        int pre;
        ArrayList<String[]> words = new ArrayList<String[]>();
        int min = Integer.MAX_VALUE;
        for (DropEntry m : g) {
            String[] w = m.name.split("\\s+");
            words.add(w);
            min = Math.min(min, w.length);
        }
        for (pre = 0; pre < min - 1; ++pre) {
            boolean same = true;
            for (String[] w : words) {
                if (w[pre].equals(((String[])words.get(0))[pre])) continue;
                same = false;
                break;
            }
            if (!same) break;
        }
        for (suf = 0; suf < min - 1 - pre; ++suf) {
            boolean same = true;
            for (String[] w : words) {
                if (w[w.length - 1 - suf].equals(((String[])words.get(0))[((String[])words.get(0)).length - 1 - suf])) continue;
                same = false;
                break;
            }
            if (!same) break;
        }
        StringBuilder sb = new StringBuilder();
        for (String[] w : words) {
            if (sb.length() > 0) {
                sb.append(", ");
            }
            for (int i = pre; i < w.length - suf; ++i) {
                sb.append(i > pre ? " " : "").append(w[i]);
            }
        }
        return sb.toString();
    }

    public static List<Row> rows(Category c) {
        DropCatalog.build();
        return ROWS.get((Object)c);
    }

    public static List<DropEntry> byCategory(Category c) {
        DropCatalog.build();
        return BY_CAT.get((Object)c);
    }

    public static DropEntry byId(String id) {
        DropCatalog.build();
        for (DropEntry d : ALL) {
            if (!d.id.equalsIgnoreCase(id)) continue;
            return d;
        }
        return null;
    }

    public static void init() {
        DropCatalog.build();
        Configuration cfg = AIAConfig.cfg;
        for (DropEntry d : ALL) {
            String en = cfg.getString(d.id + "_enabled", "drops", "true", d.name + " animation on/off");
            d.enabled = Boolean.parseBoolean(en);
            String r = cfg.getString(d.id + "_rarity", "drops", "AUTO", d.name + " rarity: AUTO (from chat colour) or " + DropCatalog.rarityList());
            d.override = null;
            for (Rarity x : Rarity.values()) {
                if (!x.name().equalsIgnoreCase(r.trim())) continue;
                d.override = x;
            }
        }
        for (Category c : Category.values()) {
            for (Row row : DropCatalog.rows(c)) {
                if (!row.isGroup()) continue;
                boolean on = row.lead().enabled;
                Rarity o = row.lead().override;
                for (DropEntry m : row.members) {
                    m.enabled = on;
                    m.override = o;
                }
            }
        }
        cfg.save();
    }

    public static void saveInto(Configuration cfg) {
        for (DropEntry d : ALL) {
            cfg.get("drops", d.id + "_enabled", "true").set(String.valueOf(d.enabled));
            cfg.get("drops", d.id + "_rarity", "AUTO").set(d.override == null ? "AUTO" : d.override.name());
        }
    }

    private static String rarityList() {
        StringBuilder sb = new StringBuilder();
        for (Rarity r : Rarity.values()) {
            sb.append(sb.length() == 0 ? "" : ", ").append(r.name());
        }
        return sb.toString();
    }

    public static final class Row {
        public final String label;
        public final String summary;
        public final boolean header;
        public final List<DropEntry> members = new ArrayList<DropEntry>();

        Row(String label, String summary, boolean header) {
            this.label = label;
            this.summary = summary;
            this.header = header;
        }

        public boolean isHeader() {
            return this.header;
        }

        public DropEntry lead() {
            return this.members.get(0);
        }

        public boolean enabled() {
            return !this.header && this.lead().enabled;
        }

        public void setEnabled(boolean on) {
            for (DropEntry m : this.members) {
                m.enabled = on;
            }
        }

        public void cycleRarity(boolean forward) {
            if (this.header) {
                return;
            }
            this.lead().cycleRarity(forward);
            Rarity o = this.lead().override;
            for (DropEntry m : this.members) {
                m.override = o;
            }
        }

        public DropEntry previewTarget() {
            return this.members.get(RNG.nextInt(this.members.size()));
        }

        public boolean isGroup() {
            return this.members.size() > 1;
        }
    }
}

