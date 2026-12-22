package jeu;

/** Les dimensions du monde. Sa hauteur vaut toujours 400 ; sa largeur suit la forme de l'écran.
 *  echelleX multiplie les vitesses horizontales : on traverse l'écran dans le même temps partout. */
final class Monde {
    static final double HAUTEUR = 400, MARGE_HAUT = 20, MARGE_BAS = 80;
    static final double Y_MIN = MARGE_HAUT, Y_MAX = HAUTEUR - MARGE_BAS;
    static double largeur = 711, echelleX = 711 / 800.0;

    static void regler(double l) { largeur = l; echelleX = l / 800; }
    static double borner(double v, double min, double max) { return Math.max(min, Math.min(max, v)); }
    static double hasard(double a, double b) { return a + Math.random() * (b - a); }
    static double yAuHasard() { return hasard(Y_MIN, Y_MAX); }

    private Monde() { }
}
