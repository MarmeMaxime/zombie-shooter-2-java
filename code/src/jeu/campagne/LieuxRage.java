package jeu.campagne;

import static jeu.base.Dessin.*;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import jeu.base.Confort;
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
        double x = 40 * doux(t / 4), chute = s.depuis("plafond");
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
        double bave = s.depuis("bave") % 1.1, y = 40 + 460 * bave * bave;   // ça goutte sur le Soldat
        if (bave > 0 && y < 184 && !surprise(chute) && chute < SOL) rect(g, l * 0.54 + 28, Math.round(y), 2, 6, "#e8f4ee");
        if (chute < 0) return;
        plafond(g, l, l * 0.54, chute);
    }

    /* ---------- « Au-dessus de toi » : la lumière lâche, un œil s'ouvre au plafond, et il est là ---------- */
    static final double NOIR = 1.3, OEIL = 1.9, FACE = 2.9, SOL = 3.45;
    /** On ne lit plus : on regarde. */
    static boolean surprise(double a) { return a >= NOIR && a < SOL + 0.35; }

    private static void plafond(Graphics2D g, double l, double sx, double a) {
        BufferedImage[] cri = Images.toutes("monstres/patientzero/cri");
        if (a < NOIR) {
            if (a > 0.5 && (int) (a * 14) % 3 == 0) { teinte(g, 0x04060E, Confort.doux(0.5)); rect(g, 0, 0, l, Monde.HAUTEUR); }
            return;
        }
        if (a < FACE) {
            teinte(g, 0x020308, 0.96); rect(g, 0, 0, l, Monde.HAUTEUR);
            double ouvert = Monde.borner((a - OEIL) / 0.25, 0, 1);
            if (ouvert > 0) {   // accroché au plafond, la tête en bas
                alpha(g, 0.16 * ouvert); image(g, cri[0], sx + 8, 172, 128, -128); alpha(g, 1);
                rect(g, sx + 21, 93 - 2 * ouvert, 5, 4 * ouvert, "#ffd23a");
                rect(g, sx + 22, 93 - ouvert, 2, 2 * ouvert, "#ff2010");
            }
            return;
        }
        if (a < SOL) {   // nez à nez
            double e = 6 + 4 * doux((a - FACE) / 0.3), s = Confort.doux(6);
            rect(g, 0, 0, l, Monde.HAUTEUR, "#0a0206");
            image(g, cri[1], l / 2 - 25 * e + (Math.random() - 0.5) * s, 190 - 55 * e + (Math.random() - 0.5) * s, 128 * e, 128 * e);
            return;
        }
        double t = a - SOL, px = l - 150;
        teinte(g, 0x140E0A, 0.4); ovale(g, px + 62, 262, 52, 9);
        image(g, cri[t < 0.25 ? 0 : 1 + (int) (t / 0.12) % (cri.length - 1)], px, 140, 128, 128);
        if (t < 1) for (int k = 0; k < 9; k++) { teinte(g, 0xC8D4D4, 0.5 * (1 - t)); ovale(g, px + 62 + (k - 4) * (8 + t * 34), 262 - k % 3 * 6 * t, 6 + t * 8, 5 + t * 6); }
        if (t < 0.3) { teinte(g, 0xFFFFFF, Confort.doux(0.7) * (1 - t / 0.3)); rect(g, 0, 0, l, Monde.HAUTEUR); }
    }
}
