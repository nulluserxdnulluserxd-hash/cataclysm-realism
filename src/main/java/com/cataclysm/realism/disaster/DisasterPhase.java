package com.cataclysm.realism.disaster;

public enum DisasterPhase {
    CALM("Calm"),
    PRECURSOR("Watch / Precursor"),
    ACTIVE_PEAK("Warning / Active Peak"),
    AFTERMATH("Aftermath / Recovery");

    public final String label;

    DisasterPhase(String label) {
        this.label = label;
    }
}
