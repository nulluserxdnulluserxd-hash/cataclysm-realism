package com.cataclysm.realism.disaster;

import java.util.Locale;

public enum DisasterType {
    TORNADO,
    EARTHQUAKE,
    VOLCANO,
    TSUNAMI,
    SUPERCELL,
    WILDFIRE,
    BLIZZARD,
    METEOR,
    SINKHOLE;

    public static DisasterType fromString(String raw) {
        if (raw == null || raw.isBlank()) return null;
        try {
            return DisasterType.valueOf(raw.trim().toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException e) {
            return null;
        }
    }

    public String id() {
        return name().toLowerCase(Locale.ROOT);
    }
}
