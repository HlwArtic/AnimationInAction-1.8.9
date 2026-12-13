package com.artic.aia;

public enum Rarity {
    COMMON("COMMON", 'f', 0xFFFFFF, 0xD0D0D0),
    UNCOMMON("UNCOMMON", 'a', 0x55FF55, 0xB5FFB5),
    RARE("RARE", '9', 0x5577FF, 10533119),
    EPIC("EPIC", '5', 11545855, 14721279),
    LEGENDARY("LEGENDARY", '6', 0xFFAA00, 16769658),
    MYTHIC("MYTHIC", 'd', 14830591, 11563263),
    DIVINE("DIVINE", 'b', 0x55FFFF, 0xC8FFFF),
    SPECIAL("SPECIAL", 'c', 0xFF5555, 0xFFB0B0);

    public final String label;
    public final char code;
    public final int primary;
    public final int secondary;

    private Rarity(String label, char code, int primary, int secondary) {
        this.label = label;
        this.code = code;
        this.primary = primary;
        this.secondary = secondary;
    }

    public static Rarity fromCode(char c) {
        c = Character.toLowerCase(c);
        for (Rarity r : Rarity.values()) {
            if (r.code != c) continue;
            return r;
        }
        return null;
    }
}

