package jeu.base;

/** Les dimensions du monde. Sa hauteur vaut toujours 400 ; sa largeur suit la forme de l'écran.
 *  echelleX multiplie les vitesses horizontales : on traverse l'écran dans le même temps partout. */
public final class Monde {
    public static final double HAUTEUR = 400, MARGE_HAUT = 20, MARGE_BAS = 80;
    public static final double Y_MIN = MARGE_HAUT, Y_MAX = HAUTEUR - MARGE_BAS;
    public static double largeur = 711, echelleX = 711 / 800.0;

    public static void regler(double l) { largeur = l; echelleX = l / 800; }
    public static double borner(double v, double min, double max) { return Math.max(min, Math.min(max, v)); }
    public static double hasard(double a, double b) { return a + Math.random() * (b - a); }
    public static double yAuHasard() { return hasard(Y_MIN, Y_MAX); }

    private Monde() { }
}
