package jeu.persos;

import static jeu.base.Dessin.*;
import java.awt.Color;
import java.awt.GradientPaint;
import java.awt.Graphics2D;
import java.awt.RadialGradientPaint;
import java.awt.geom.Path2D;
import java.awt.geom.Point2D;
import java.awt.image.BufferedImage;
import java.util.*;
import jeu.base.Dessin;
import jeu.base.Images;
import jeu.base.Monde;
import jeu.monstres.Monstre;

/** La tenue unique de Lassie : la queue ondule, une étoile file parfois derrière elle, et son orage fait tomber le ciel. */
public final class Celeste {
    private static final int PAS = 24, HAUT = 33;                       // la queue commence à cette ligne
    private static final Set<Integer> QUEUE = Set.of(0x1A1E4A, 0x2A3272, 0x3A44A0, 0x202662, 0x6A7AD8, 0xB8C8FF, 0x7A8FE0, 0xFFFFFF, 0xFFE14D);
    private static final Map<String, BufferedImage> ONDULEES = new HashMap<>();
    private static final Map<BufferedImage, int[][]> BORDS = new HashMap<>();

    static boolean porte(Joueur j) { return j.tenue != null && j.tenue.id().equals("lassie_celeste"); }

    /** Le premier et le dernier pixel de la queue, ligne par ligne (contour de gauche compris) ; null où il n'y en a pas. */
    private static int[][] bords(BufferedImage img) {
        return BORDS.computeIfAbsent(img, c -> {
            int[][] b = new int[img.getHeight()][];
            int marge = img.getHeight() == 80 ? 3 : 0;                        // la toile de la boxeuse est plus grande : tout y est décalé
            for (int y = haut(img); y < img.getHeight(); y++) {
                int x = 0;
                while (x < 16 + marge && img.getRGB(x, y) >>> 24 < 200) x++;
                int debut = x;
                while (x < 20 + marge && noir(img.getRGB(x, y))) x++;                 // son contour
                int peau = x;
                while (x < 24 + marge && QUEUE.contains(img.getRGB(x, y) & 0xffffff) && img.getRGB(x, y) >>> 24 > 200) x++;
                if (x - peau >= 2 && debut < 16 + marge) b[y] = new int[] { debut, x - 1 };
            }
            return b;
        });
    }
    private static int haut(BufferedImage img) { return img.getHeight() == 80 ? HAUT + 8 : HAUT; }
    private static boolean noir(int p) { return p >>> 24 > 200 && (p >> 16 & 255) < 8 && (p >> 8 & 255) < 8 && (p & 255) < 8; }

    /** L'image avec la queue à ce moment de son balancement : chaque ligne glisse un peu, la pointe plus que la base. */
    public static BufferedImage onduler(BufferedImage img, double t) {
        int pas = Math.floorMod((int) Math.floor(t / 2.4 * PAS), PAS);
        return ONDULEES.computeIfAbsent(System.identityHashCode(img) + "+" + pas, c -> {
            BufferedImage r = Images.vide(img.getWidth(), img.getHeight());
            Graphics2D g = r.createGraphics();
            g.drawImage(img, 0, 0, null);
            g.dispose();
            int[][] bords = bords(img);
            for (int y = haut(img); y < bords.length; y++) {
                if (bords[y] == null) continue;
                int de = bords[y][0], a = bords[y][1];
                double q = (y - haut(img)) / (double) (bords.length - haut(img));
                int s = (int) Math.round(3.2 * Math.sqrt(q) * Math.sin(2 * Math.PI * pas / PAS - q * 3.4));
                for (int x = Math.max(0, de + Math.min(0, s)); x <= a; x++) r.setRGB(x, y, x < de + s ? 0 : img.getRGB(Math.min(a, x - s), y));
            }
            return r;
        });
    }

    /* ---------- Les étoiles filantes ---------- */
    private static final String[] DESSIN = {
        ".......#.......", "......#o#......", "......#o#......", ".....#ooo#.....", "#####owooo#####", "#ooooowwoooooo#", ".#oooowoooooo#.",
        "..##ooooooo##..", "...#ooooooo#...", "...#ooooooo#...", "..#oooo#oooo#..", "..#ooo#.#ooo#..", ".#oo##...##oo#.", ".###.......###." };
    private static final BufferedImage ETOILE = etoile();
    private static BufferedImage etoile() {
        BufferedImage r = Images.vide(15, 14);
        for (int y = 0; y < 14; y++) for (int x = 0; x < 15; x++) switch (DESSIN[y].charAt(x)) {
            case '#' -> r.setRGB(x, y, 0xff2a2f8a);
            case 'o' -> r.setRGB(x, y, 0xffffe14d);
            case 'w' -> r.setRGB(x, y, 0xffffffff);
            default -> { }
        }
        return r;
    }
    /** Une vraie étoile à cinq branches, et sa longue traînée qui repart d'où elle vient (ux, uy : sa direction). gros : la taille d'un pixel. */
    private static void filante(Graphics2D g, double x, double y, double ux, double uy, double longueur, double gros, double opacite, double t) {
        double[] larges = { 5.5 * gros, 3.4 * gros, 1.3 * gros };
        int[] couleurs = { 0x3A44FF, 0x7FB4FF, 0xFFFFFF };
        for (int c = 0; c < 3; c++) {
            double l = longueur * (1 - c * 0.22);
            Path2D cone = new Path2D.Double();
            cone.moveTo(x - uy * larges[c], y + ux * larges[c]); cone.lineTo(x + uy * larges[c], y - ux * larges[c]); cone.lineTo(x + ux * l, y + uy * l); cone.closePath();
            alpha(g, opacite);
            g.setPaint(new GradientPaint((float) x, (float) y, new Color(0xE6000000 | couleurs[c], true), (float) (x + ux * l), (float) (y + uy * l), new Color(couleurs[c], true)));
            g.fill(cone);
        }
        for (int k = 1; k < 5; k++) {   // de la poussière d'étoile, qui scintille dans son sillage
            double d = longueur * (0.18 * k + 0.05), cote = (k % 2 == 0 ? 1 : -1) * (3 + k) * gros;
            alpha(g, opacite * (1 - k / 6.0) * (0.55 + 0.45 * Math.sin(t * 26 + k * 2)));
            couleur(g, k % 2 == 0 ? "#ffffff" : "#ffe14d");
            Dessin.etoile(g, x + ux * d - uy * cote, y + uy * d + ux * cote, 3 * gros);
        }
        alpha(g, opacite);
        g.setPaint(new RadialGradientPaint(new Point2D.Double(x, y), (float) (19 * gros), new float[] { 0.25f, 1 }, new Color[] { new Color(255, 240, 150, 190), new Color(255, 240, 150, 0) }));
        ovale(g, x, y, 19 * gros, 19 * gros);
        alpha(g, opacite);
        image(g, ETOILE, x - 7.5 * gros, y - 7 * gros, 15 * gros, 14 * gros);
        alpha(g, 1);
    }

    /** De temps en temps, une petite étoile file derrière elle. */
    public static void etoileFilante(Graphics2D g, double x, double y, double taille, double t) {
        double cycle = t % 7.3, q = (cycle - 2.2) / 0.75;
        if (q < 0 || q > 1) return;
        double s = taille / 64, haut = Math.floor(t / 7.3) % 3 * 5;
        trainee(g, x + (62 - 74 * q) * s, y + (-6 + haut + 26 * q) * s, 74, -26, s, Math.sin(q * Math.PI));
    }
    /** Un point de lumière et sa traînée, qui repart d'où il vient (dx, dy). */
    private static void trainee(Graphics2D g, double x, double y, double dx, double dy, double s, double opacite) {
        double n = Math.hypot(dx, dy);
        for (int k = 13; k >= 0; k--) {
            alpha(g, Monde.borner(opacite * (1 - k / 14.0), 0, 1));
            double c = k == 0 ? 2 : k < 5 ? 1.4 : 1;
            rect(g, x + dx / n * k * 1.5 * s - c * s / 2, y + dy / n * k * 1.5 * s - c * s / 2, c * s, c * s, k == 0 ? "#ffffff" : k < 4 ? "#ffe14d" : "#8a9cff");
        }
        alpha(g, 1);
    }

    /* ---------- Son orage : des étoiles filantes tombent avec la foudre ---------- */
    static final class Pluie {
        private static final class Etoile { double x, y, age, retard, gros; }
        private static final double CHUTE = 0.7, ECLAT = 0.45, DX = 330, DY = -330;
        private final List<Etoile> etoiles = new ArrayList<>();

        /** Une sur chaque zombie visé, et d'autres au hasard : elles se suivent, juste après les éclairs. */
        void tomber(List<Monstre> cibles) {
            for (Monstre z : cibles) ajouter(z.cx(), z.cy() + z.taille * 0.35, Monde.hasard(0.05, 0.45), 0.85);
            for (int k = 0; k < 12; k++) ajouter(Monde.largeur * Monde.hasard(0.12, 0.95), Monde.hasard(90, 385), Monde.hasard(0, 1.1), Monde.hasard(0.6, 0.9));
        }
        private void ajouter(double x, double y, double retard, double gros) { Etoile e = new Etoile(); e.x = x; e.y = y; e.retard = retard; e.gros = gros; etoiles.add(e); }
        void maj(double dt) {
            for (Etoile e : etoiles) if ((e.retard -= dt) <= 0) e.age += dt;
            etoiles.removeIf(e -> e.age > CHUTE + ECLAT);
        }
        void dessiner(Graphics2D g) {
            double n = Math.hypot(DX, DY);
            for (Etoile e : etoiles) {
                if (e.retard > 0) continue;
                if (e.age < CHUTE) { double reste = 1 - e.age / CHUTE; filante(g, e.x + DX * reste, e.y + DY * reste, DX / n, DY / n, 105 * e.gros, e.gros, 1, e.age + e.x); continue; }
                double q = (e.age - CHUTE) / ECLAT;
                alpha(g, 0.8 * (1 - q)); couleur(g, "#7fb4ff"); contour(g, e.x, e.y, (6 + 22 * q) * e.gros, (3 + 11 * q) * e.gros, 2 * (1 - q) + 0.5);
                couleur(g, "#ffffff"); Dessin.etoile(g, e.x, e.y, 20 * e.gros * (1 - q));
                for (int k = 0; k < 6; k++) {
                    double angle = k * Math.PI / 3 + e.x, loin = 28 * e.gros * Math.sqrt(q);
                    couleur(g, k % 2 == 0 ? "#ffffff" : "#ffe14d");
                    Dessin.etoile(g, e.x + Math.cos(angle) * loin, e.y + Math.sin(angle) * loin * 0.6 - 8 * e.gros * Math.sin(q * Math.PI), (5 * (1 - q) + 1) * e.gros);
                }
            }
            alpha(g, 1);
        }
    }

    private Celeste() { }
}
