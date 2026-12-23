package jeu;

import java.util.List;

/** Des crânes misés sur un combat de bots. La mise part, et la sauvegarde avec, avant le premier coup : fermer le jeu ne la rend pas. */
record Pari(int cote, int mise, double taux) {
    /** Les chances du premier sur le second, en centièmes, mesurées sur 18 000 combats simulés par affiche ; à refaire si un style de bot change. */
    private static final double[][] NORMAL = { { 50, 94.6, 75.6, 58.8, 40.7 }, { 5.4, 50, 48.1, 17, 13.4 }, { 24.4, 51.9, 50, 24.4, 19.6 }, { 41.2, 83, 75.6, 50, 42.2 }, { 59.3, 86.6, 80.4, 57.8, 50 } },
        HARDCORE = { { 50, 92.1, 71, 56.2, 45 }, { 7.9, 50, 28.4, 15.8, 10.5 }, { 29, 71.6, 50, 31.7, 23.8 }, { 43.8, 84.2, 68.3, 50, 42.6 }, { 55, 89.5, 76.2, 57.4, 50 } };
    private static final double RENDU = 0.9, MOINS = 1.02;   // la maison garde un dixième ; un grand favori rapporte tout de même un peu

    // Ce qu'on prépare, gardé d'un combat à l'autre
    static int choix = -1;                 // sur qui, ou -1
    private static int prevue;

    static double chances(Pugiliste a, Pugiliste b, boolean hardcore) { return (hardcore ? HARDCORE : NORMAL)[a.ordinal()][b.ordinal()]; }
    static double taux(Pugiliste a, Pugiliste b, boolean hardcore) { return Math.max(MOINS, Math.round(RENDU * 10000 / chances(a, b, hardcore)) / 100.0); }
    static int cranes() { return Progres.compte("cranes"); }
    /** Avec une triche ou le bot parfait, on saurait qui gagne. */
    static boolean ouverts() { return !Triche.actives() && !Parfait.actif; }
    static int prevue() { return Math.min(prevue, cranes()); }
    static void miser(long n) { prevue = (int) Math.max(0, Math.min(cranes(), n)); }
    /** Prend la mise ; null si on ne parie pas. */
    static Pari prendre(List<Pugiliste> l, boolean hardcore) {
        int n = prevue();
        if (!ouverts() || choix < 0 || n == 0) return null;
        Progres.plus("cranes", -n);
        Sauvegarde.sauver();
        return new Pari(choix, n, taux(l.get(choix), l.get(1 - choix), hardcore));
    }
    /** Mise comprise. */
    int gain() { return gain(mise, taux); }
    static int gain(int mise, double taux) { return (int) Math.min(Integer.MAX_VALUE, Math.round(mise * taux)); }
    void payer() { Progres.plus("cranes", gain()); Progres.verifierSucces(); Sauvegarde.sauver(); }
    static String ecrire(double taux) { return "×" + String.format(java.util.Locale.FRANCE, "%.2f", taux); }
}
