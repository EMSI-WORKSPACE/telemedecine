package com.emsi.telemedecine.helper;

public final class StringHelper {
    private StringHelper() {}

    public static boolean isBlank(String s) { return s == null || s.isBlank(); }

    public static String capitalize(String s) {
        if (isBlank(s)) return "";
        String t = s.trim().toLowerCase();
        return Character.toUpperCase(t.charAt(0)) + t.substring(1);
    }

    public static String fullName(String prenom, String nom) {
        return (capitalize(prenom) + " " + (nom == null ? "" : nom.trim().toUpperCase())).trim();
    }
}