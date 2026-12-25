package jeu.ecrans;

import static jeu.base.Dessin.*;
import java.awt.*;
import java.awt.geom.Point2D;
import java.awt.image.BufferedImage;
import java.util.function.Consumer;
import jeu.base.Images;
import jeu.base.Monde;

/** Les pièces du camp, derrière les écrans : dessinées une fois par largeur, puis éclairées par une lampe qui vacille un peu. */
public enum Lieu {
    /** La tente de commandement : une toile, des poteaux, une grande carte. */
    TENTE(0xffd890, p -> {
        int l = p.l;
        p.r(0, 0, l, 200, 0x4a4c30);
        for (int x = p.c % 46 - 46; x < l; x += 46) {                       // les lés de toile, avec leurs plis
            p.degrade(x, 0, 22, 166, 0x585a3a, 0x40422a); p.r(x + 22, 0, 2, 166, 0x34361f); p.r(x + 24, 0, 1, 166, 0x64664a);
            for (int y = 6; y < 166; y += 7) p.r(x + 20, y, 1, 3, 0x74765a);
            for (int k = 0; k < 4; k++) p.r(x + 30 + k * 4, 0, 1, 30 + (x * 7 + k * 41) % 90, 0x3d3f27);
        }
        for (int x = 0; x < l; x++) { int c = Math.abs((x + 1000 - p.c) % 40 - 20); p.r(x, 0, 1, 7 + c / 4, 0x33351f); p.r(x, 7 + c / 4, 1, 1, 0x6c6e4e); }   // le lambrequin
        p.plancher(166, 0x5a4028, 0x4a3420, 0x33230f);
        for (int s = -1; s <= 1; s += 2) {                                  // les poteaux et leurs cordes
            int x = p.c + s * (l / 2 - 13);
            p.r(x - 3, 0, 7, 170, 0x6a4a28); p.r(x - 3, 0, 2, 170, 0x86623a); p.r(x + 3, 0, 1, 170, 0x452e16);
            for (int y : new int[] { 20, 24, 28, 120, 124 }) p.r(x - 4, y, 9, 2, 0xb09a68);
        }
        p.r(p.c - 92, 28, 184, 116, 0x2f2413); p.r(p.c - 90, 30, 180, 112, 0x9a8a5e); // la carte
        for (int i = 0; i < 7; i++) for (int x = 0; x < 180; x++) p.r(p.c - 90 + x, (int) (42 + i * 15 + 6 * Math.sin(x / 17.0 + i * 1.9) + 4 * Math.sin(x / 7.0 + i)), 1, 1, 0x80714a);
        for (int x = 0; x < 180; x += 6) p.r(p.c - 90 + x, 88 + (int) (9 * Math.sin(x / 30.0)), 4, 2, 0x5a4a2c);
        for (int[] q : new int[][] { { -60, 60 }, { -14, 98 }, { 30, 52 }, { 66, 110 } }) { p.r(p.c + q[0], q[1], 4, 4, 0xb02a20); p.r(p.c + q[0] + 1, q[1] + 4, 1, 4, 0x5a1a10); }
        p.caisse(p.c - l / 2 + 22, 158, 40, 30); p.caisse(p.c - l / 2 + 30, 136, 26, 22); p.caisse(p.c + l / 2 - 66, 160, 42, 28);
        p.caisse(p.c + l / 2 - 58, 142, 24, 18);
        p.lampes(8, 0x8a7a4a);
    }),
    /** Le vestiaire : des casiers cabossés sur du carrelage. */
    CASIERS(0xcfe4ff, p -> {
        int l = p.l;
        p.r(0, 0, l, 200, 0x2c3a40); p.r(0, 14, l, 3, 0x46585f); p.r(0, 17, l, 1, 0x1c262a);
        for (int x = p.c % 34 - 34, n = 0; x < l; x += 34, n++) {
            p.degrade(x, 20, 33, 146, 0x47616a, 0x35494f); p.r(x, 20, 1, 146, 0x68868f); p.r(x + 32, 20, 2, 146, 0x18211f);
            for (int k = 0; k < 4; k++) { p.r(x + 9, 30 + k * 4, 15, 1, 0x1d282c); p.r(x + 9, 142 + k * 4, 15, 1, 0x1d282c); }
            p.r(x + 25, 84, 3, 11, 0x9fb0b4); p.r(x + 26, 86, 1, 7, 0x4a585c);
            p.r(x + 11, 52, 11, 7, n % 3 == 0 ? 0xc9a83a : 0x8fa0a4); p.r(x + 13, 55, 7, 1, 0x2a3438);
            if (n % 4 == 1) { p.r(x + 6, 104, 9, 1, 0x26343a); p.r(x + 8, 105, 5, 3, 0x2c3c42); }
            if (n % 5 == 2) { p.r(x + 5, 120, 2, 9, 0x7a4a2a); p.r(x + 7, 124, 2, 8, 0x6a3e22); }
        }
        p.carrelage(166, 0x5d6a6c, 0x4a5658, 0x384244);
        p.r(p.c - 120, 168, 240, 6, 0x8a5f35); p.r(p.c - 120, 168, 240, 1, 0xb07e48); p.r(p.c - 120, 174, 240, 1, 0x3e2812); // le banc
        for (int s : new int[] { -100, -4, 92 }) p.r(p.c + s, 175, 8, 15, 0x39464a);
        p.lampes(6, 0x9aa8ac);
    }),
    /** Chez Gégé : la brique, les cordes du ring, les sacs. */
    SALLE(0xffc890, p -> {
        int l = p.l;
        p.r(0, 0, l, 200, 0x33160f);
        for (int y = 0; y < 170; y += 8) for (int x = p.c % 18 - 27 + y / 8 % 2 * 9; x < l; x += 18) {
            int n = Math.abs(x * 31 + y * 57 - p.c * 31) % 7;
            p.r(x, y, 17, 7, n == 0 ? 0x7a3a28 : n < 3 ? 0x63291c : 0x6c3022); p.r(x, y, 17, 1, 0x84452f);
        }
        p.degrade(0, 132, l, 34, 0x2a3f5e, 0x1d2c44); p.r(0, 130, l, 2, 0x4c6a94);
        for (int s = -1; s <= 1; s += 2) {
            int x = p.c + s * (l / 2 - 24);                                    // les sacs, tout au bord
            p.r(x, 0, 1, 40, 0x8a8a90); p.r(x - 11, 40, 23, 88, 0x8a2018); p.r(x - 11, 40, 5, 88, 0xb03426); p.r(x + 8, 40, 4, 88, 0x55120c);
            p.r(x - 11, 38, 23, 4, 0x1c1c20); p.r(x - 11, 76, 23, 9, 0xc8b898); p.r(x - 11, 124, 23, 4, 0x1c1c20);
            for (int k = 0; k < 2; k++) affiche(p, p.c + s * (62 + k * 52) - 17, 26, k + (s > 0 ? 2 : 0));
        }
        p.plancher(166, 0x6a4a30, 0x583c26, 0x3a2614);
        int[] c = { 0xc23a2e, 0xd8d0c0, 0x3a6ab0 };
        for (int k = 0; k < 3; k++) { p.r(0, 146 + k * 13, l, 3, c[k]); p.r(0, 148 + k * 13, l, 1, 0x20140e); }
        p.lampes(6, 0x5a4a3a);
    }),
    /** L'arrière-boutique : des planches et des étagères trop pleines. */
    RESERVE(0xffcf80, p -> {
        int l = p.l;
        for (int x = p.c % 20 - 20, n = 0; x < l; x += 20, n++) { p.r(x, 0, 20, 200, n % 3 == 0 ? 0x3e2918 : n % 3 == 1 ? 0x452e1a : 0x3a2615); p.r(x + 19, 0, 1, 200, 0x24160a); p.r(x + 6 + n * 5 % 9, 12 + n * 37 % 120, 2, 4, 0x2a1a0c); }
        String[] mot = { "", "", "" };
        for (int e = 0; e < 3; e++) {
            int y = 40 + e * 48;
            int x = p.c - l / 2 - 4 - e * 11, n = e * 5;
            while (x < l) {
                n++;
                switch (n * 7 % 5) {
                    case 0 -> { p.caisse(x, y - 26, 34, 26); x += 37; }
                    case 1 -> { for (int k = 0; k < 3; k++) { int[] q = { 0x7a9a5a, 0xb07a3a, 0x9a4a3a }; p.r(x + k * 11, y - 15, 9, 15, 0x5f7270); p.r(x + k * 11 + 1, y - 11, 7, 10, q[(n + k) % 3]); p.r(x + k * 11, y - 17, 9, 3, 0xb0a080); p.r(x + k * 11 + 1, y - 13, 1, 11, 0xc8d8d0); } x += 36; }
                    case 2 -> { p.r(x, y - 20, 28, 20, 0x9a8458); p.r(x + 2, y - 23, 22, 4, 0xb09a68); p.r(x + 8, y - 13, 11, 8, 0x6a5834); x += 32; }
                    case 3 -> { p.r(x, y - 11, 30, 11, 0x5a6a4a); p.r(x, y - 11, 30, 2, 0x74865e); p.r(x + 12, y - 7, 6, 3, 0xc8b050); x += 34; }
                    default -> { for (int k = 0; k < 4; k++) { p.r(x + k * 6, y - 19 + k % 2 * 3, 5, 19 - k % 2 * 3, new int[] { 0x8a3228, 0x2c5a6a, 0x9a7a2c, 0x4a5a34 }[k]); p.r(x + k * 6 + 1, y - 13, 3, 1, 0xd8c890); } x += 28; }
                }
            }
            p.r(0, y, l, 5, 0x7a5430); p.r(0, y, l, 1, 0xa07444); p.r(0, y + 5, l, 4, 0x20140a);
        }
        p.plancher(168, 0x5e422a, 0x4e3620, 0x342210);
        p.lampes(5, 0xb08a40);
    }),
    /** Le bureau : un grand tableau de liège, des photos reliées par du fil rouge, des dossiers. */
    BUREAU(0xffe0a8, p -> {
        int l = p.l;
        p.degrade(0, 0, l, 166, 0x3c4a44, 0x2e3a36);
        p.r(0, 120, l, 46, 0x3a2a1c); p.r(0, 119, l, 2, 0x6e5034); for (int x = p.c % 30 - 30; x < l; x += 30) { p.r(x, 126, 26, 34, 0x453222); p.r(x, 126, 26, 1, 0x5c4430); }
        int g = p.c - l / 2 + 6, d = l - 12;
        p.r(g, 6, d, 108, 0x6a4a28); p.r(g + 3, 9, d - 6, 102, 0x8a6840);
        for (int k = 0; k < l * 2; k++) p.r(g + 3 + k * 97 % (d - 6), 9 + k * 61 % 102, 1, 1, k % 2 == 0 ? 0x7a5a34 : 0x9c784c);
        int[][] q = new int[l / 34 + 1][];
        for (int k = 0; k < q.length; k++) {
            int x = g + 10 + k * 34, y = 14 + k * 53 % 62;
            q[k] = new int[] { x + 11, y + 2 };
            if (x + 24 > g + d) { q[k] = null; continue; }
            p.r(x + 1, y + 1, 23, 28, 0x5e4426); p.r(x, y, 23, 28, 0xcfc6ac);
            if (k % 3 == 2) for (int m = 0; m < 5; m++) p.r(x + 3, y + 7 + m * 4, 17 - m * 5 % 8, 1, 0x7a705a);
            else { p.r(x + 2, y + 4, 19, 17, 0x38403c); p.r(x + 8, y + 8, 6, 6, 0x181c1a); p.r(x + 5, y + 14, 12, 7, 0x181c1a); }
        }
        for (int k = 1; k < q.length; k++) if (q[k] != null) { p.trait(q[k - 1][0], q[k - 1][1], q[k][0], q[k][1], 0xb02a20); p.r(q[k][0] - 1, q[k][1] - 1, 3, 3, 0xd83a2c); }
        p.plancher(166, 0x54422f, 0x463626, 0x2e2216);
        for (int s = -1; s <= 1; s += 2) for (int k = 0; k < 3; k++) { int x = p.c + s * (l / 2 - 30) - 20 + k * 3; p.r(x, 178 - k * 7, 40 - k * 4, 7, new int[] { 0xa8854a, 0x8a9a6a, 0xb8a070 }[k]); p.r(x, 178 - k * 7, 40 - k * 4, 1, 0xd8c08a); p.r(x + 6, 181 - k * 7, 10, 2, 0xe8e0c8); }
        p.lampes(5, 0x8a7a4a);
    });

    private static final int P = 2;      // un pixel du décor
    private final Color lueur;
    private final Consumer<Pinceau> dessin;
    private BufferedImage image;

    Lieu(int lueur, Consumer<Pinceau> dessin) { this.lueur = new Color(lueur); this.dessin = dessin; }

    /** Remplit le monde (400 de haut), à partir de son milieu. t : pour la lampe et les poussières. */
    void dessiner(Graphics2D g, double t) {
        int l = (int) Math.ceil(Monde.largeur / P) + 1;
        if (image == null || image.getWidth() != l) {
            image = Images.vide(l, 200);
            Graphics2D i = image.createGraphics();
            dessin.accept(new Pinceau(i, l, l / 2));
            i.dispose();
        }
        image(g, image, 0, 0, l * P, 400);
        double m = Monde.largeur / 2, force = 0.24 + 0.02 * Math.sin(t * 2.3) + 0.015 * Math.sin(t * 7.1);
        g.setPaint(new RadialGradientPaint(new Point2D.Double(m, 10), 420, new float[] { 0, 1 }, new Color[] { voile(lueur, force), voile(lueur, 0) }));
        g.fillRect(0, 0, (int) Math.ceil(Monde.largeur), 400);
        for (int k = 0; k < 26; k++) {        // la poussière dans la lumière
            double x = (k * 73.7 + t * (3 + k % 4)) % Monde.largeur, y = (k * 47.3 + t * (4 + k % 3)) % 400;
            g.setColor(voile(lueur, 0.10 + 0.10 * Math.sin(t + k)));
            g.fillRect((int) x, (int) y, P, P);
        }
    }
    private static Color voile(Color c, double a) { return new Color(c.getRed(), c.getGreen(), c.getBlue(), (int) (255 * Math.max(0, a))); }

    private static void affiche(Pinceau p, int x, int y, int n) {
        int[] f = { 0xb8a070, 0x7a8a9a, 0xa87a4a, 0x9a9a70 };
        p.r(x + 2, y + 2, 34, 46, 0x2a100a); p.r(x, y, 34, 46, f[n]); p.r(x + 3, y + 4, 28, 5, 0x8a1c16); p.r(x + 3, y + 38, 28, 2, 0x3a2414); p.r(x + 6, y + 42, 22, 1, 0x3a2414);
        for (int s = 0; s < 2; s++) { int a = x + 6 + s * 14; p.r(a + 2, y + 13, 5, 5, 0x3a2414); p.r(a, y + 18, 9, 9, 0x3a2414); p.r(a + (s == 0 ? 7 : -1), y + 17, 4, 4, s == 0 ? 0xb02a20 : 0x2a5ab0); p.r(a + 1, y + 27, 3, 8, 0x3a2414); p.r(a + 6, y + 27, 3, 8, 0x3a2414); }
    }

    /** Des gros pixels. l : la largeur ; c : le milieu. */
    private record Pinceau(Graphics2D g, int l, int c) {
        void r(int x, int y, int large, int haut, int couleur) { g.setColor(new Color(couleur)); g.fillRect(x, y, large, haut); }
        void degrade(int x, int y, int large, int haut, int a, int b) { for (int k = 0; k < 8; k++) r(x, y + haut * k / 8, large, haut * (k + 1) / 8 - haut * k / 8, melange(a, b, k / 7.0)); }
        void trait(int x, int y, int x2, int y2, int couleur) { g.setColor(new Color(couleur)); g.drawLine(x, y, x2, y2); }
        static int melange(int a, int b, double k) { int s = 0; for (int d = 0; d < 24; d += 8) s |= (int) ((a >> d & 255) * (1 - k) + (b >> d & 255) * k) << d; return s; }
        void plancher(int y, int a, int b, int joint) {
            r(0, y, l, 200 - y, a); r(0, y, l, 2, joint);
            for (int k = 0, yy = y + 2; yy < 200; k++, yy += 8) { r(0, yy, l, 7, k % 2 == 0 ? a : b); r(0, yy + 7, l, 1, joint); for (int x = (k * 37 + c) % 70 - 70; x < l; x += 70) r(x, yy, 1, 7, joint); }
        }
        void carrelage(int y, int a, int b, int joint) { r(0, y, l, 200 - y, joint); for (int k = 0, yy = y + 2; yy < 200; k++, yy += 11) for (int x = c % 22 - 22, n = k; x < l; x += 22, n++) r(x, yy, 21, 10, n % 2 == 0 ? a : b); }
        void caisse(int x, int y, int large, int haut) {
            r(x, y, large, haut, 0x7a5a32); r(x, y, large, 1, 0xa8804c); r(x, y + haut - 1, large, 1, 0x3a2812);
            for (int k = 7; k < haut - 2; k += 7) r(x, y + k, large, 1, 0x4c3518);
            r(x, y, 3, haut, 0x926c3e); r(x + large - 3, y, 3, haut, 0x5c4222);
        }
        /** Une guirlande de lampes sous le plafond. */
        void lampes(int y, int metal) {
            for (int x = c % 64 - 64; x < l; x += 64) { for (int k = 0; k < 64; k++) r(x + k, y - 6 + (int) (4 * Math.sin(k / 64.0 * Math.PI)), 1, 1, 0x15120c); r(x - 3, y - 6, 7, 3, metal); r(x - 2, y - 3, 5, 5, 0xfff2c0); r(x - 1, y + 2, 3, 1, 0xffd870); }
        }
    }
}
