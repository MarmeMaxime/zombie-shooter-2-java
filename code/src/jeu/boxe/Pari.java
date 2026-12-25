package jeu.boxe;

import java.util.List;
import jeu.partie.Triche;
import jeu.progression.Progres;
import jeu.progression.Sauvegarde;

/** Des crânes misés sur un combat de bots. La mise part, et la sauvegarde avec, avant le premier coup : fermer le jeu ne la rend pas. */
public record Pari(int cote, int mise, double taux) {
    /** Les chances du premier sur le second, en centièmes, mesurées sur plus de 27 000 combats simulés par affiche ; à refaire si un style de bot change. */
    private static final double[][] NORMAL = { { 50, 94.2, 75.6, 67.2, 34.9, 59.1 }, { 5.8, 50, 49.1, 18.1, 11.1, 88.7 }, { 24.4, 50.9, 50, 33.9, 16.6, 34.6 }, { 32.8, 81.9, 66.1, 50, 29.5, 16 }, { 65.1, 88.9, 83.4, 70.5, 50, 78.4 }, { 40.9, 11.3, 65.4, 84, 21.6, 50 } },
        HARDCORE = { { 50, 91.8, 71.8, 65.7, 34.8, 66 }, { 8.2, 50, 28.5, 23.4, 6.9, 82.6 }, { 28.2, 71.5, 50, 38.9, 16.7, 16.3 }, { 34.3, 76.6, 61.1, 50, 28.2, 36 }, { 65.2, 93.1, 83.3, 71.8, 50, 71.2 }, { 34, 17.4, 83.7, 64, 28.8, 50 } };
    private static final double RENDU = 0.9, MOINS = 1.02;   // la maison garde un dixième ; un grand favori rapporte tout de même un peu

    // Ce qu'on prépare, gardé d'un combat à l'autre
    public static int choix = -1;                 // sur qui, ou -1
    private static int prevue;

    public static double chances(Pugiliste a, Pugiliste b, boolean hardcore) { return (hardcore ? HARDCORE : NORMAL)[a.ordinal()][b.ordinal()]; }
    public static double taux(Pugiliste a, Pugiliste b, boolean hardcore) { return Math.max(MOINS, Math.round(RENDU * 10000 / chances(a, b, hardcore)) / 100.0); }
    public static int cranes() { return Progres.compte("cranes"); }
    /** Avec une triche ou le bot parfait, on saurait qui gagne. */
    public static boolean ouverts() { return !Triche.actives() && !Parfait.actif; }
    public static int prevue() { return Math.min(prevue, cranes()); }
    public static void miser(long n) { prevue = (int) Math.max(0, Math.min(cranes(), n)); }
    /** Prend la mise ; null si on ne parie pas. */
    public static Pari prendre(List<Pugiliste> l, boolean hardcore) {
        int n = prevue();
        if (!ouverts() || choix < 0 || n == 0) return null;
        Progres.plus("cranes", -n);
        Sauvegarde.sauver();
        return new Pari(choix, n, taux(l.get(choix), l.get(1 - choix), hardcore));
    }
    /** Mise comprise. */
    public int gain() { return gain(mise, taux); }
    public static int gain(int mise, double taux) { return (int) Math.min(Integer.MAX_VALUE, Math.round(mise * taux)); }
    void payer() { Progres.plus("cranes", gain()); Progres.verifierSucces(); Sauvegarde.sauver(); }
    public static String ecrire(double taux) { return "×" + String.format(java.util.Locale.FRANCE, "%.2f", taux); }
}
