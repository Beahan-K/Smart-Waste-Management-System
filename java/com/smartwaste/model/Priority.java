package com.smartwaste.model;

public enum Priority {
    LOW, MEDIUM, HIGH, CRITICAL;

    public static Priority parse(String text) {
        if (text == null) return null;
        try {
            return valueOf(text.trim().toUpperCase());
        } catch (IllegalArgumentException e) {
            return null;
        }
    }
}
