package jeu.poker;

import static jeu.base.Dessin.*;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import jeu.base.Images;
import jeu.base.Langue;

/** Ce qu'on pose sur la table : les cartes et les jetons. */
final class Tapis {
    /** La hauteur d'une carte pour une largeur de 1. */
    static final double RAPPORT = 62 / 44.0;
    private static final int[] JETONS = { 5000, 1000, 500, 100 };

    static void dos(Graphics2D g, double x, double y, double l) { image(g, Images.une("poker/cartes/dos"), x, y, l, l * RAPPORT); }
    /** Le valet, la dame et le roi ont d'autres lettres hors du français. */
    static void carte(Graphics2D g, Carte c, double x, double y, double l) {
        String langue = Langue.actuelle().code;
        boolean ailleurs = c.valeur() > 10 && c.valeur() < 14 && (langue.equals("en") || langue.equals("es"));
        image(g, Images.une("poker/cartes/" + (ailleurs ? "en/" : "") + c.couleur().name().toLowerCase() + "-" + c.nom()), x, y, l, l * RAPPORT);
    }
    /** Le pot, en piles de jetons ; bas : où elles sont posées. Rend où elles finissent. */
    static double jetons(Graphics2D g, int points, double x, double bas) {
        int reste = points;
        for (int v : JETONS) {
            int n = reste / v;
            reste %= v;
            if (n == 0) continue;
            BufferedImage i = Images.une("poker/jetons/" + (n > 1 ? "pile-" : "") + v);
            image(g, i, x, bas - i.getHeight() * 1.25, i.getWidth() * 1.25, i.getHeight() * 1.25);
            x += 28;
        }
        return x;
    }
    private Tapis() { }
}
