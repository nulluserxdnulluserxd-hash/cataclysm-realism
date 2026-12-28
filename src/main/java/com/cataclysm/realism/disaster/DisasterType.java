package com.cataclysm.realism.disaster;

import java.util.Arrays;
import java.util.Optional;

public enum DisasterType {
    TORNADO("tornado", "Tornado / Waterspout", 0xFF3E6B5B, "EF"),
    EARTHQUAKE("earthquake", "Tectonic Earthquake", 0xFF8C6A4A, "MMI"),
    VOLCANO("volcano", "Volcanic Eruption", 0xFFD14924, "VEI"),
    TSUNAMI("tsunami", "Megatsunami", 0xFF1A5E7A, "LVL"),
    SUPERCELL("supercell", "Supercell Thunderstorm", 0xFF34495E, "CAT"),
    WILDFIRE("wildfire", "Firestorm Wildfire", 0xFFE66B1F, "LVL"),
    BLIZZARD("blizzard", "Polar Blizzard & Hail", 0xFFB8D4E8, "LVL"),
    METEOR("meteor", "Supersonic Meteor Impact", 0xFFFF9B26, "CLASS"),
    SINKHOLE("sinkhole", "Karst Sinkhole & Mudslide", 0xFF5D534A, "LVL");

    public final String id;
    public final String displayName;
    public final int themeColorArgb;
    public final String scalePrefix;

    DisasterType(String id, String displayName, int themeColorArgb, String scalePrefix) {
        this.id = id;
        this.displayName = displayName;
        this.themeColorArgb = themeColorArgb;
        this.scalePrefix = scalePrefix;
    }

    public static Optional<DisasterType> byId(String id) {
        if (id == null) return Optional.empty();
        return Arrays.stream(values()).filter(t -> t.id.equalsIgnoreCase(id)).findFirst();
    }
}
