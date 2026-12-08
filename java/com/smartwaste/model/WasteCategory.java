package com.smartwaste.model;

public enum WasteCategory {
    HOUSEHOLD("Household Waste"),
    PLASTIC("Plastic Waste"),
    FOOD("Food Waste"),
    CONSTRUCTION("Construction Waste"),
    E_WASTE("E-Waste"),
    MEDICAL("Medical Waste"),
    OVERFLOWING_BIN("Overflowing Bin"),
    ILLEGAL_DUMPING("Illegal Dumping"),
    STREET("Street Waste"),
    OTHER("Other");

    private final String label;

    WasteCategory(String label) { this.label = label; }

    public String label() { return label; }

    /** Returns null when the text is not a valid category. */
    public static WasteCategory parse(String text) {
        if (text == null) return null;
        try {
            return valueOf(text.trim().toUpperCase());
        } catch (IllegalArgumentException e) {
            return null;
        }
    }
}
