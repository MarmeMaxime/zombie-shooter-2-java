package jeu.campagne;

import static jeu.base.Dessin.*;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import jeu.base.Images;
import jeu.base.Monde;
import jeu.partie.Orateur;
import jeu.partie.Partie;
import jeu.persos.Perso;

/** Le chapitre 5 : devant les archives, dedans, et le labo que la caméra traverse. */
public final class LieuxRage {
    public static final double LABO = 2600, CUVE_X = 2330, CUVE_Y = 16;     // le labo tient dans une seule image, tout en longueur
    private static final Object[][] ETAPES = { { "cages", 690.0 }, { "rage", 1240.0 }, { "traces", 1560.0 }, { "cuve", LABO } };
    private static final double TRAJET = 2.4;
    private LieuxRage() { }

    private static double doux(double f) { f = Monde.borner(f, 0, 1); return f * f * (3 - 2 * f); }
    private static void soldat(Graphics2D g, EcranScene s, boolean marche, double x, double y, double t) {
        teinte(g, 0x140E0A, 0.33); rect(g, x + 18, y + 60, 30, 4);
        Decors.perso(g, s.perso, marche, x, y + (marche ? 0 : Math.round((Math.sin(t * 1.7) + 1) / 2)), false, t);
    }

    static void batiment(Graphics2D g, double l, double t, EcranScene s) {
        Partie.dessinerDecor(g, "batiment", Math.max(Math.round(l), 600));
        soldat(g, s, false, Math.round(l * 0.24), 150, t);
    }
    /** Le courant saute pendant qu'on en parle. */
    static void archives(Graphics2D g, double l, double t, EcranScene s) {
        double w = Math.max(Math.round(l), 600), noir = s.depuis("lumieres");
        Partie.dessinerDecor(g, "archives", w);
        boolean eteint = noir >= 0 && (noir < 0.12 || noir > 0.3 && noir < 0.4 || noir > 0.7 && noir % 5 < 3.2);
        for (double part : new double[] { 0.12, 0.4, 0.7, 0.93 }) image(g, Images.une("campagne/objets/plafonnier-" + (eteint ? "eteint" : "allume")), Math.round(part * w) - 30, 46, 60, 20);
        soldat(g, s, false, 60, 130, t);
        if (eteint) { teinte(g, 0x04060E, 0.72); rect(g, 0, 0, w, Monde.HAUTEUR); }
    }

    /** Le fond du labo, sa cuve brisée comprise ; x : ce qu'on voit au bord gauche. */
    public static void fondLabo(Graphics2D g, double x, double t) {
        image(g, Images.une("decors/labo"), -x, 0, LABO, Monde.HAUTEUR);
        BufferedImage[] cuve = Images.toutes("campagne/objets/cuve-patient");
        image(g, cuve[(int) (t / 0.25) % cuve.length], CUVE_X - x, CUVE_Y, 150, 152);
    }
    static void labo(Graphics2D g, double l, double t, EcranScene s) {
        double x = 40 * doux(t / 4), chute = s.depuis("chute");
        boolean marche = t < 4;
        for (Object[] e : ETAPES) {
            double a = s.depuis((String) e[0]);
            if (a < 0) continue;
            x += (Math.min(LABO - l, (double) e[1]) - x) * doux(a / TRAJET);
            marche = a < TRAJET;
        }
        fondLabo(g, x, t);
        for (double trou : new double[] { 360, 900, 1500, 1960, 2090, 2220, 2520 }) image(g, Images.une("campagne/objets/tuyau1"), trou - x, 44, 56, 40);
        soldat(g, s, marche, 70 + (l * 0.54 - 70) * doux(s.depuis("cuve") / TRAJET), 176, t);
        if (chute < 0) return;
        double haut = Math.min(1, chute / 0.32), px = l - 150;   // il tombe du plafond
        teinte(g, 0x140E0A, 0.4 * haut); ovale(g, px + 62, 262, 52 * haut, 9 * haut);
        BufferedImage[] cri = Images.toutes("monstres/patientzero/cri");
        image(g, cri[chute < 0.5 ? 0 : 1 + (int) (chute / 0.12) % (cri.length - 1)], px, -140 + 280 * haut * haut, 128, 128);
        if (haut >= 1 && chute < 1) for (int k = 0; k < 9; k++) { teinte(g, 0xC8D4D4, 0.5 * (1 - chute)); ovale(g, px + 62 + (k - 4) * (8 + chute * 34), 262 - k % 3 * 6 * chute, 6 + chute * 8, 5 + chute * 6); }
    }
}
