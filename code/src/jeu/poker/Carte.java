package jeu.poker;

import java.util.ArrayList;
import java.util.List;

/** Une carte : de 2 à 14 (l'as), et sa couleur. */
public record Carte(int valeur, Couleur couleur) {
    public enum Couleur {
        PIQUE, COEUR, CARREAU, TREFLE;
        public boolean rouge() { return this == COEUR || this == CARREAU; }
    }
    /** Ce qui est écrit dans son coin. */
    public String nom() { return switch (valeur) { case 11 -> "V"; case 12 -> "D"; case 13 -> "R"; case 14 -> "A"; default -> "" + valeur; }; }

    /** Les 52, dans l'ordre. */
    static List<Carte> paquet() {
        List<Carte> l = new ArrayList<>(52);
        for (Couleur c : Couleur.values()) for (int v = 2; v <= 14; v++) l.add(new Carte(v, c));
        return l;
    }
}
