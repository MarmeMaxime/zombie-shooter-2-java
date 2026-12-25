package jeu.boutique;

import java.awt.Color;
import java.awt.image.BufferedImage;
import jeu.base.Confort;

/** Monsieur Andrée de près : il parle, il cligne des yeux, il retient son souffle, et il réagit à ce qui sort de la caisse. */
final class PortraitAndree extends SceneAndree {
    enum Humeur { CALME, ATTENTE, PRESQUE, SOURCIL, MONOCLE, DOUBLON }
    private static final int COTE = 32, X = 16;
    private final BufferedImage image = new BufferedImage(COTE, COTE, BufferedImage.TYPE_INT_RGB);
    private Humeur humeur = Humeur.CALME;
    private double age, tension;

    void humeur(Humeur h) { if (h != humeur) age = 0; humeur = h; }
    /** De 0 à 1 : la roulette ralentit. */
    void tendre(double v) { tension = v; }

    BufferedImage image(double dt, boolean bouche) {
        t += dt; age += dt;
        g = image.createGraphics();
        for (int x = 0; x < COTE; x += 8) { r(x, 0, 8, COTE, x / 8 % 2 == 0 ? "#4a2a18" : "#432615"); r(x, 0, 1, COTE, "#2c180d"); }
        int y = 3 + (humeur == Humeur.PRESQUE && age < 1.2 ? 1 : 0);
        int dx = humeur == Humeur.ATTENTE && tension > 0.5 ? (int) Math.round(Confort.doux(Math.sin(t * 40) * 0.7)) : 0;
        boolean cligne = humeur == Humeur.PRESQUE || humeur == Humeur.CALME && t % 3.7 < 0.13 || humeur == Humeur.DOUBLON && age % 2.6 > 2.45;
        int regard = switch (humeur) {
            case ATTENTE -> (int) (t * (9 - 6 * tension)) % 3 - 1;            // il suit la roulette des yeux
            case DOUBLON -> age % 2.6 < 1.3 ? -1 : 1;                          // personne ne regarde ?
            case CALME -> t % 9 > 7.6 ? t % 9 > 8.3 ? 1 : -1 : 0;
            default -> 0;
        };
        boolean ebahi = humeur == Humeur.MONOCLE && age > 0.15;
        andree(X + dx, y, COTE - y - TETE.length + 1, cligne, bouche || ebahi, regard, ebahi || humeur == Humeur.ATTENTE && tension > 0.3, 99, 99);
        switch (humeur) {
            case ATTENTE -> souffle(X + dx, y);
            case PRESQUE -> grimace(X, y);
            case SOURCIL -> { r(X, y + 8, 4, 1, "#f0c8a4"); int haut = (int) Math.round(entre(age, 0.1, 0.35) * 2); r(X, y + 8 - haut, 4, 1, "#faf7f0"); r(X - 5, y + 9, 3, 1, "#faf7f0"); r(X - 5, y + 8, 3, 1, "#f0c8a4"); }
            case MONOCLE -> monocle(X, y);
            case DOUBLON -> ranger(X, y);
            default -> { }
        }
        g.dispose();
        return image;
    }
    /** Il gonfle les joues, il rougit, il transpire. */
    private void souffle(int x, int y) {
        voile(x - 7, y + 5, 14, 11, new Color(230, 60, 40, (int) (70 * tension)));
        if (tension > 0.25) for (int s : new int[] { x - 9, x + 6 }) { r(s, y + 12, 3, 4, "#1c1210"); r(s + (s < x ? 1 : 0), y + 12, 2, 4, "#f0a890"); }
        if (tension > 0.4) { double k = t * 1.3 % 1; r(x - 8, y + 5 + k * 9, 1, 2, "#a8e0ff"); r(x + 7, y + 4 + (k + 0.5) % 1 * 9, 1, 2, "#a8e0ff"); }
    }
    /** À une case près : les yeux fermés, les dents serrées. */
    private void grimace(int x, int y) {
        r(x - 6, y + 8, 5, 1, "#f0c8a4"); r(x - 1, y + 8, 6, 1, "#f0c8a4"); r(x - 6, y + 8, 2, 1, "#faf7f0"); r(x - 4, y + 9, 2, 1, "#faf7f0"); r(x, y + 8, 2, 1, "#faf7f0"); r(x + 2, y + 7, 2, 1, "#faf7f0");
        r(x - 5, y + 16, 8, 3, "#1c1210"); r(x - 4, y + 17, 6, 1, "#f4f0e6"); for (int k = 0; k < 3; k++) r(x - 3 + k * 2, y + 17, 1, 1, "#a8a29c");
    }
    /** Le monocle saute, et se balance au bout de sa chaîne. */
    private void monocle(int x, int y) {
        if (age < 0.15) return;
        r(x - 1, y + 9, 5, 1, "#f0c8a4"); r(x - 2, y + 10, 7, 2, "#f0c8a4"); r(x - 1, y + 12, 5, 1, "#dca47e"); r(x + 4, y + 12, 1, 4, "#dca47e");
        r(x, y + 9, 4, 3, "#fdfdfd"); r(x + 1, y + 10, 2, 2, "#1c1210");                      // l'œil, tout rond
        r(x - 6, y + 9, 3, 3, "#fdfdfd"); r(x - 5, y + 10, 2, 2, "#1c1210");
        double k = entre(age, 0.15, 0.55), chute = k * k * 13, rebond = age > 0.55 ? Math.abs(Math.sin((age - 0.55) * 9)) * 4 * Math.exp(-(age - 0.55) * 2.5) : 0, bal = age > 0.55 ? Math.sin((age - 0.55) * 5) * 3 * Math.exp(-(age - 0.55) * 0.7) : 0;
        double mx = x + 6 + bal, my = y + 9 + chute - rebond;
        for (int q = 0; q <= 8; q++) r(x + 7 + (mx - x - 5) * q / 8, y + 13 + (my - y - 13) * q / 8, 1, 1, "#c8963c");
        r(mx, my, 5, 5, "#e8bc58"); r(mx + 1, my + 1, 3, 3, "#d4ecf0"); r(mx + 1, my + 1, 1, 1, "#ffffff");
    }
    /** Le doublon disparaît dans le gilet. */
    private void ranger(int x, int y) {
        double k = entre(age, 0.3, 1.5), mx = x + 14 - k * 13, my = y + 20 + k * 3;
        if (k >= 1) { if (age < 2.4) { r(x + 2, y + 24, 6, 5, "#1c1210"); r(x + 3, y + 25, 4, 4, "#c8a26c"); } return; }
        r(mx + 1, my - 5, 7, 7, "#1c1210"); r(mx + 2, my - 4, 5, 5, "#c8a26c"); r(mx + 3, my - 6, 3, 2, "#8c683c"); r(mx + 4, my - 2, 1, 2, "#5a3418");
        main(mx, my);
    }
}
