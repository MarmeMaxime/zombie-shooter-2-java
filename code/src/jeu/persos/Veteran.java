package jeu.persos;

import static jeu.base.Dessin.*;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.util.HashMap;
import java.util.Map;
import jeu.base.Dessin;
import jeu.base.Images;

/** La tenue unique de Brutus : le corps, le béret, les médailles et la chèvre bougent chacun à leur rythme. */
final class Veteran {
    private static final int MARGE = 10, HAUT = 36, COTE = 64;   // de la place autour de lui, pour une chèvre qui saute
    static final double BELE = 1.12;                             // après l'onde de choc, la chèvre retombe et proteste
    private static final String[] PENDULE = { "3", "3", "2", "1", "1", "1", "2", "3" };
    private static final Map<String, BufferedImage> IMAGES = new HashMap<>();

    /** Les morceaux d'une image, de l'arrière vers l'avant : « nom x y » ; b, le buste baissé de b pixels. */
    private static final class Pile {
        private final StringBuilder cle = new StringBuilder();
        private final java.util.List<Object[]> morceaux = new java.util.ArrayList<>();
        void poser(String nom, double x, double y) { ajouter(nom, (int) Math.round(x), (int) Math.round(y), 0, COTE); }
        void corps(String nom, int x, int b) { ajouter(nom, x, 0, 40, COTE); ajouter(nom, x, b, 0, 40); }
        void chevre(String nom, double x, double y) { ajouter("chevre/" + nom, (int) Math.round(x) - 8, (int) Math.round(y) - 10, 0, 30); }
        private void ajouter(String nom, int x, int y, int de, int a) {
            cle.append(nom).append(x).append(',').append(y).append(',').append(de).append(' ');
            morceaux.add(new Object[] { nom, x, y, de, a });
        }
        BufferedImage image() {
            BufferedImage deja = IMAGES.get(cle.toString());
            if (deja != null) return deja;
            BufferedImage r = Images.vide(COTE + 2 * MARGE, COTE + HAUT);
            Graphics2D g = r.createGraphics();
            for (Object[] m : morceaux) {
                BufferedImage q = Images.une("tenues/brutus/veteran/pieces/" + m[0]);
                int de = (int) m[3], a = (int) m[4];
                g.drawImage(q.getSubimage(0, de, q.getWidth(), a - de), MARGE + (int) m[1], HAUT + (int) m[2] + de, null);
            }
            g.dispose();
            IMAGES.put(cle.toString(), r);
            return r;
        }
    }

    /** pas : l'image de la marche, ou -1 debout. tir, onde : depuis combien de secondes (négatif : jamais). */
    static BufferedImage image(int pas, double tir, double onde, double t) {
        if (tir < 0) tir = 99;
        if (onde < 0) onde = 99;
        double u = onde - 0.12, idee = t % 12;   // u : depuis qu'il crie ; idee : sa petite histoire, au repos
        boolean feu = tir < 0.3, marche = pas >= 0 && !feu, saute = onde < 2.2, remis = tir < 0.9, calme = !feu && !marche && !saute && !remis;
        boolean souffle = Math.sin(t * Math.PI) > 0.2, tiraille = calme && idee >= 5 && idee < 7.4;
        Pile p = new Pile();
        int recul = feu ? -(int) Math.round(2 * Math.max(0, 1 - tir / 0.15)) : 0;
        int b = marche ? pas % 4 == 0 ? 1 : 0 : feu ? tir < 0.12 ? 1 : 0 : saute ? u < 0 ? 3 : u < 0.45 ? 0 : u < 0.6 ? 2 : 0 : souffle ? 0 : 1;
        int tete = recul + (feu ? 3 : 0);
        if (feu) p.corps("corps-tir", recul, b);
        else if (marche) p.poser("pas" + (pas + 1), 0, 0);
        else p.corps(saute ? u >= 0 && u < 0.6 ? "corps-inspire" : "corps-arret" : souffle ? "corps-inspire" : "corps-arret", 0, b);

        String visage = null;
        if (saute) visage = u < 0 ? "visage2" : u < 0.6 ? "visage3" : u > 1 && u < 1.6 ? "visage4" : null;
        else if (remis && !feu && tir > 0.45) visage = "visage4";
        else if (tiraille && idee >= 5.9) visage = "visage2";
        else if (calme && idee >= 7.6 && idee < 8.6) visage = "visage4";
        else if (!feu && t % 3.1 < 0.12) visage = "visage1";
        if (visage != null) p.poser(visage, tete, b);

        if (marche) p.poser("medailles-cote" + PENDULE[pas], -1, b);
        else {
            int m = saute ? u < 0 || u > 1.3 ? 2 : (int) (u * 7) % 2 == 1 ? 1 : 3 : tir < 0.12 ? 1 : tir < 0.28 ? 3 : tir < 0.42 ? 1 : tir < 0.56 ? 3 : calme && t % 4 > 2.6 && t % 4 < 2.8 ? 4 : 2;
            p.poser("medailles" + m, recul + (feu ? 1 : 0), b + (feu ? 1 : 0));
        }

        double vole = saute && u >= 0 && u < 0.7 ? u / 0.7 : -1;
        String beret = tir > 0.04 && tir < 0.2 || saute && u >= 0.7 && u < 0.85 || marche && pas % 4 == 1 ? "beret2" : "beret1";
        if (tiraille) beret = idee < 5.6 ? "beret1" : idee < 6.1 || idee >= 6.4 && idee < 6.7 ? "beret3" : idee < 7.15 ? "beret4" : idee < 7.3 ? "beret2" : "beret1";
        p.poser(vole >= 0 ? "beret1" : beret, tete, vole >= 0 ? b - 36 * vole * (1 - vole) - 1 : b);

        double x = marche ? 6 : 2 + recul + (feu ? 2 : 0), y = 1 + b;
        double bond = saute && u >= 0 && u < 0.95 ? u / 0.95 : -1;
        String c;
        if (saute) {
            c = u < 0 ? "ecrasee" : bond >= 0 ? (int) (u * 9) % 2 == 1 ? "vol" : "vol2" : u < 1.15 ? "ecrasee" : u < 1.75 ? "bele" : "fiere";
            if (bond >= 0) y -= 104 * bond * (1 - bond);
        } else if (remis) {
            c = tir < 0.4 ? "sursaut" : tir < 0.52 ? "ecrasee" : "oreille";
            if (tir < 0.4) y -= 6 * Math.sin(Math.PI * tir / 0.4);
        } else if (marche) {
            double v = t % 5.76;
            c = v > 2.9 && v < 3.3 ? "cligne" : v > 3.8 && v < 4.6 ? "oreille" : pas % 4 < 2 ? "queue-mache" : "assise";
            y = 1 + (pas % 4 == 1 ? 1 : 0) - (pas % 4 == 2 ? 1 : 0);   // elle suit avec un temps de retard
        } else c = chevreCalme(idee);
        p.chevre(c, x, y);
        return p.image();
    }
    /** Elle mâche, mordille le béret, le lâche, fait la fière, puis s'endort. */
    private static String chevreCalme(double t) {
        boolean queue = (int) (t * 1.1) % 2 == 1;
        if (t < 4.4) return t % 2.3 < 0.12 ? "cligne" : t > 2 && t < 2.3 || t > 2.45 && t < 2.7 ? "oreille" : (int) (t * 3.2) % 2 == 1 ? queue ? "queue-mache" : "mache" : queue ? "queue" : "assise";
        if (t < 7.15) return t < 4.8 ? "assise" : t < 5.2 ? "penche" : t < 5.6 ? "mord" : t < 6.1 || t >= 6.4 && t < 6.7 ? "tire" : "tire-fort";
        if (t < 8.6) return t < 7.9 ? "fiere" : (int) (t * 5) % 2 == 1 ? "queue-mache" : "mache";
        return t < 9 ? "cligne" : t > 11.6 ? "oreille" : (int) (t * 0.9) % 2 == 1 ? "dort" : "dort-souffle";
    }

    static void dessiner(Graphics2D g, BufferedImage img, double x, double y, double taille) {
        double s = taille / COTE;
        Dessin.image(g, img, x - MARGE * s, y - HAUT * s, img.getWidth() * s, img.getHeight() * s);
    }

    private Veteran() { }
}
