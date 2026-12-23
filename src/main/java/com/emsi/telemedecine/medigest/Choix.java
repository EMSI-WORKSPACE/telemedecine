package com.emsi.telemedecine.medigest;

/** Combo box entry: id + label. */
public record Choix(Long id, String libelle) {
    @Override
    public String toString() {
        return libelle;
    }
}
