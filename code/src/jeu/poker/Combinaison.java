package jeu.poker;

import java.util.ArrayList;
import java.util.List;

/** Ce que valent des cartes, sept au plus : la meilleure figure que cinq d'entre elles peuvent faire, puis ce qui départage deux figures pareilles. */
public record Combinaison(Figure figure, int force) implements Comparable<Combinaison> {
    /** De la plus faible à la plus forte. */
    public enum Figure {
        CARTE_HAUTE("Carte haute"), PAIRE("Paire"), DOUBLE_PAIRE("Double paire"), BRELAN("Brelan"), QUINTE("Suite"), COULEUR("Couleur"), FULL("Full"), CARRE("Carré"),
        QUINTE_FLUSH("Quinte flush"), QUINTE_ROYALE("Quinte flush royale");
        public final String nom;
        Figure(String nom) { this.nom = nom; }
    }
    private static final Figure[] FIGURES = Figure.values();

    public static Combinaison de(List<Carte> cartes) { int f = force(cartes); return new Combinaison(FIGURES[f >> 20], f); }

    /** Un seul nombre, plus grand pour une meilleure main : la figure, puis les valeurs de la plus importante à la moins importante. */
    static int force(List<Carte> l) {
        int[] combien = new int[15], couleurs = new int[4];       // couleurs : un bit par valeur présente
        int toutes = 0;
        for (Carte c : l) { combien[c.valeur()]++; int bit = 1 << c.valeur(); toutes |= bit; couleurs[c.couleur().ordinal()] |= bit; }
        for (int m : couleurs) if (Integer.bitCount(m) >= 5) {
            int s = suite(m);
            return s == 14 ? nombre(Figure.QUINTE_ROYALE, 14) : s > 0 ? nombre(Figure.QUINTE_FLUSH, s) : hautes(Figure.COULEUR, m, 5);   // (avec sept cartes, une couleur exclut le carré et le full)
        }
        int quatre = 0, trois = 0, deux = 0, encore = 0;           // encore : la deuxième paire (ou le deuxième brelan)
        for (int v = 14; v >= 2; v--) {
            if (combien[v] == 4 && quatre == 0) quatre = v;
            else if (combien[v] == 3 && trois == 0) trois = v;
            else if (combien[v] >= 2) { if (deux == 0) deux = v; else if (encore == 0) encore = v; }
        }
        if (quatre > 0) return hautes(Figure.CARRE, toutes, 1, quatre);
        if (trois > 0 && deux > 0) return nombre(Figure.FULL, trois, deux);
        int s = suite(toutes);
        if (s > 0) return nombre(Figure.QUINTE, s);
        if (trois > 0) return hautes(Figure.BRELAN, toutes, 2, trois);
        if (encore > 0) return hautes(Figure.DOUBLE_PAIRE, toutes, 1, deux, encore);
        return deux > 0 ? hautes(Figure.PAIRE, toutes, 3, deux) : hautes(Figure.CARTE_HAUTE, toutes, 5);
    }
    /** La plus haute de cinq valeurs qui se suivent, ou 0 ; dans A 2 3 4 5, l'as compte pour un. */
    private static int suite(int m) {
        if ((m & 1 << 14) != 0) m |= 2;
        for (int v = 14; v >= 5; v--) if ((m >> v - 4 & 31) == 31) return v;
        return 0;
    }
    private static int nombre(Figure f, int... valeurs) {
        int r = f.ordinal();
        for (int i = 0; i < 5; i++) r = r << 4 | (i < valeurs.length ? valeurs[i] : 0);
        return r;
    }
    /** La figure, puis les plus hautes des autres cartes. */
    private static int hautes(Figure f, int m, int combien, int... figure) {
        int[] l = java.util.Arrays.copyOf(figure, figure.length + combien);
        for (int v : figure) m &= ~(1 << v);
        for (int i = figure.length; i < l.length && m != 0; i++) { l[i] = 31 - Integer.numberOfLeadingZeros(m); m &= ~(1 << l[i]); }
        return nombre(f, l);
    }

    /** Les cinq qui font la meilleure main. */
    public static List<Carte> meilleures(List<Carte> l) {
        if (l.size() <= 5) return l;
        int force = force(l);
        for (int m = 0; m < 1 << l.size(); m++) {
            if (Integer.bitCount(m) != 5) continue;
            List<Carte> r = new ArrayList<>(5);
            for (int i = 0; i < l.size(); i++) if ((m >> i & 1) != 0) r.add(l.get(i));
            if (force(r) == force) return r;
        }
        return l;
    }
    /** Cette carte fait-elle partie de la figure de ces cinq-là ? (celles qui ne font que départager, non) */
    public static boolean compte(List<Carte> l, Carte c) {
        Combinaison k = de(l);
        return switch (k.figure) {
            case PAIRE, DOUBLE_PAIRE, BRELAN, CARRE -> l.stream().filter(q -> q.valeur() == c.valeur()).count() > 1;
            case CARTE_HAUTE -> l.stream().allMatch(q -> q.valeur() <= c.valeur());
            default -> true;
        };
    }
    @Override public int compareTo(Combinaison o) { return Integer.compare(force, o.force); }
}
