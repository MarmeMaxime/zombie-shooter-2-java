package jeu;

import java.awt.*;
import java.awt.geom.Path2D;
import java.awt.image.BufferedImage;
import java.util.*;
import java.util.List;

/** La réserve du torréfacteur, dessinée en petits pixels : le moulin, le sac de grains, les bocaux et Monsieur Andrée. */
final class SceneCafe {
    static final double OUVERTURE = 4.3;          // secondes entre le départ du moulin et l'objet (calé sur le suspense)
    private static final int L = 648, H = 100, SOL = 78, CX = L / 2;
    private static final String[] GRAINS = { "#3a2014", "#5a3420", "#7a4a2c", "#4a2a1a" };
    private static final class Poussiere { double x, y, vx, vy, age, vie = 1, poids, voile = 1; int taille = 2; String couleur; }

    private final BufferedImage image = new BufferedImage(L, H, BufferedImage.TYPE_INT_RGB), fond = new BufferedImage(L, H, BufferedImage.TYPE_INT_RGB);
    private Graphics2D g;
    private List<Poussiere> poussieres = new ArrayList<>();
    private double t, angle, mouture = -1;        // mouture : depuis combien de temps le moulin tourne (négatif : à l'arrêt)
    private Caisse.Objet objet;
    private boolean parle;

    SceneCafe() { g = fond.createGraphics(); preparerFond(); g.dispose(); }
    void moudre(Caisse.Objet o) { poussieres.clear(); objet = o; mouture = 0; }
    void ranger() { mouture = -1; poussieres.clear(); }

    /** Avance, puis rend l'image du moment. */
    BufferedImage image(double dt, boolean parle) {
        this.parle = parle;
        avancer(dt);
        g = image.createGraphics();
        dessiner();
        g.dispose();
        return image;
    }

    /* ---------- Outils ---------- */
    private void r(double x, double y, double l, double h, String c) { Dessin.couleur(g, c); g.fillRect((int) Math.round(x), (int) Math.round(y), (int) Math.round(l), (int) Math.round(h)); }
    private void voile(double x, double y, double l, double h, Color c) { g.setColor(c); g.fillRect((int) Math.round(x), (int) Math.round(y), (int) Math.round(l), (int) Math.round(h)); }
    private static double entre(double v, double a, double b) { return Monde.borner((v - a) / (b - a), 0, 1); }
    private static Color clair(String c, double a) { Color d = Color.decode(c); return new Color(d.getRed(), d.getGreen(), d.getBlue(), (int) (255 * Monde.borner(a, 0, 1))); }
    private void halo(double x, double y, double rayon, Color dedans) {
        Color bord = new Color(dedans.getRed(), dedans.getGreen(), dedans.getBlue(), 0);
        g.setPaint(new RadialGradientPaint((float) x, (float) y, (float) rayon, new float[] { 0, 1 }, new Color[] { dedans, bord }));
        g.fillRect((int) (x - rayon), (int) (y - rayon), (int) (2 * rayon), (int) (2 * rayon));
    }
    private Poussiere jeter(double x, double y, String c, double vx, double vy, double vie) {
        Poussiere p = new Poussiere();
        p.x = x; p.y = y; p.couleur = c; p.vx = vx; p.vy = vy; p.vie = vie;
        if (poussieres.size() < 260) poussieres.add(p);
        return p;
    }
    /** La manivelle accélère, puis s'arrête net. */
    private double elan() { return entre(mouture, 0.6, 2.4) * (1 - entre(mouture, 3.1, 3.35)); }

    /* ---------- Le décor fixe ---------- */
    // Une étagère de bocaux de grains, du plus clair au plus noir
    private void etagere(int x0, int x1, int y) {
        r(x0, y, x1 - x0, 3, "#6a4426"); r(x0, y, x1 - x0, 1, "#90603a"); voile(x0, y + 3, x1 - x0, 2, new Color(0, 0, 0, 89));
        for (int x = x0 + 4, k = 0; x + 12 < x1; x += 15, k++) {
            int h = 11 + (k * 5 + y) % 5;
            r(x, y - h, 11, h, "#120a06"); r(x + 1, y - h + 1, 9, h - 1, "#4c5450"); r(x + 1, y - h + 4, 9, h - 4, GRAINS[(k + y) % 4]);
            for (int p = 0; p < 7; p++) r(x + 1 + p * 4 % 9, y - h + 5 + p * 3 % (h - 5), 1, 1, GRAINS[(k + p + 1) % 4]);
            voile(x + 2, y - h + 2, 1, h - 4, new Color(255, 255, 255, 89));                          // le reflet du verre
            r(x + 1, y - h - 2, 9, 3, "#a87a30"); r(x + 1, y - h - 2, 9, 1, "#e0b860");   // le couvercle
        }
    }
    private void preparerFond() {
        for (int x = CX % 18 - 18, k = 0; x < L; x += 18, k++) {   // le mur en planches
            r(x, 0, 18, SOL, k % 2 != 0 ? "#2c1b13" : "#281811");
            r(x, 0, 1, SOL, "#180d08"); r(x + 1, 0, 1, SOL, "#362217");
            r(x + 6, 12 + k * 17 % 40, 1, 9, "#22140d"); r(x + 12, 30 + k * 11 % 34, 1, 7, "#22140d");
        }
        for (int y : new int[] { 24, 48 }) { etagere(6, CX - 53, y); etagere(CX + 53, L - 6, y); }
        r(0, SOL, L, H - SOL, "#4c2e1a"); r(0, SOL, L, 3, "#9a6840"); r(0, SOL, L, 1, "#c89060"); r(0, SOL + 3, L, 2, "#22120a");   // le comptoir
        for (int x = CX % 30 - 30; x < L; x += 30) { r(x, SOL + 5, 1, H, "#2a170c"); r(x + 1, SOL + 5, 1, H, "#63402a"); }
        r(0, H - 5, L, 2, "#b07a34"); r(0, H - 5, L, 1, "#e8bc68");                       // le filet de cuivre
        for (int k = 0; k < 14; k++) r((k * 53 + 17) % L, SOL - 1, 2, 1, GRAINS[k % 4]);   // des grains oubliés
    }

    /* ---------- Ce qui bouge ---------- */
    private void lampes() {
        for (int s : new int[] { -1, 1 }) {
            double x = CX + s * 42 + Math.round(Math.sin(t * 0.9 + s) * 1.2);
            r(CX + s * 42, 0, 1, 9, "#0c0604");
            r(x - 3, 8, 7, 2, "#8a2e20"); r(x - 6, 10, 13, 3, "#a83c2a"); r(x - 6, 10, 13, 1, "#d0624a"); r(x - 2, 13, 5, 2, "#fff0b8");
            halo(x, 28, 62, new Color(255, 190, 104, 107));
        }
    }

    // Le sac de jute se remplit avec les grains du joueur
    private static final int[] LARGEURS_SAC = { 28, 30, 29, 28, 29, 31, 32, 33, 34, 34, 34, 34, 34, 34, 34, 34, 34, 34, 34, 33, 33, 32, 32, 31, 30, 28 };
    private static final String[] TAMPON = { "..####..", ".##..##.", "##..####", "##.##.##", "####..##", ".##..##.", "..####.." };
    private void sac(int x) {
        int haut = SOL - 26, tas = (int) Math.round(Math.min(1, Progres.compte("grains") / (double) Caisse.GRAINS_PRIX) * 9);
        for (int k = 0; k < tas; k++) {
            int l = 26 - k * 2 - (k > 5 ? (k - 5) * 2 : 0);
            for (int i = 0; i < l; i++) r(x + 17 - (l >> 1) + i, haut - k, 1, 1, GRAINS[(i * 7 + k * 5) % 11 % 4]);
        }
        for (int y = 0; y < LARGEURS_SAC.length; y++) {
            int l = LARGEURS_SAC[y], x0 = x + 17 - (l >> 1);
            r(x0, haut + y, l, 1, "#160c06");
            for (int i = 1; i < l - 1; i++) r(x0 + i, haut + y, 1, 1, y < 3 ? (i + y) % 2 != 0 ? "#d8b884" : "#c4a06a" : i < 5 ? "#c8a26c" : i > l - 7 ? "#7e5c34" : (i + y) % 3 != 0 ? "#ac8550" : "#9c7644");
        }
        r(x + 5, haut + 3, 24, 1, "#5a3c1e");
        for (int j = 0; j < TAMPON.length; j++) for (int i = 0; i < 8; i++) if (TAMPON[j].charAt(i) == '#') r(x + 13 + i, haut + 10 + j, 1, 1, "#5a3418");
    }

    /* ---------- Monsieur Andrée : soixante-dix ans, une moustache cirée et un monocle ---------- */
    private static final Map<Character, String> PEAU = Map.ofEntries(Map.entry('k', "#1c1210"), Map.entry('h', "#dedad2"), Map.entry('H', "#a8a29c"), Map.entry('w', "#faf7f0"), Map.entry('l', "#f0c8a4"),
        Map.entry('s', "#dca47e"), Map.entry('S', "#ac7454"), Map.entry('e', "#fdfdfd"), Map.entry('m', "#e8bc58"), Map.entry('v', "#d4ecf0"), Map.entry('g', "#c8963c"));
    private static final String[] TETE = {
        "......kkkkkkkk......", "....kkhhhhhhhhkk....", "...khhhwhhhhhhhHk...", "..khhwhhhhhhhhhhHk..", "..khhhHhhhhhhHhhHk..", "..khhHllllllllsHHk..", "..khHlllllllllssHk..",
        "..kHllllllllllssHk..", "..kHlwwwllwwwwlsHk..", "..kslllllmmmmmlsSk..", ".kslleklmvvekvmssSsk", ".kSlleklmvvekvmsSsk.", "..kslllSlmmmmmgsSk..", "..kslllSssSllllgSk..",
        "..kswwwwSSwwwwlgSk..", ".wwwwwwwwwwwwwwsgk..", "wwHwwwHkkkHwwwHwwk..", "w.kHssllllllsHsSk...", "...ksswwwwwsssSk....", "....ksswwwwssSk.....", ".....kksHHsskk......" };
    private static final int[] EPAULES = { 7, 10, 13, 15, 16, 17, 17 };

    // x : le milieu du buste ; y : le haut de la tête ; coudeG, coudeD : la ligne du buste où le bras se plie
    private void andree(int x, int y, int hauteur, boolean cligne, boolean bouche, int regard, boolean surpris, int coudeG, int coudeD) {
        int b = y + TETE.length - 1;
        for (int j = 0; j < hauteur; j++) {
            int l0 = EPAULES[Math.min(j, 6)], l = j > coudeG ? 11 : l0, d = j > coudeD ? 11 : l0;
            r(x - l - 1, b + j, l + d + 2, 1, "#1c1210");
            r(x - l, b + j, l + d, 1, "#ece6da"); r(x + d - 5, b + j, 5, 1, "#c0b8ac");   // la chemise et ses plis
            if (j > 5) { if (l > 11) r(x - 12, b + j, 1, 1, "#8c857c"); if (d > 11) r(x + 11, b + j, 1, 1, "#8c857c"); }
            int v = Math.max(0, 7 - (j >> 1)), large = Math.min(l0 - 1, 10);               // le gilet rayé, ouvert en V
            if (j > 0) for (int i = -large; i < large; i++) if (Math.abs(i + 0.5) > v) r(x + i, b + j, 1, 1, (i + 20) % 4 == 0 ? "#54506a" : i > 5 ? "#23212e" : "#332f42");
            if (j > 0 && v > 0) { r(x - v - 1, b + j, 1, 1, "#6c6888"); r(x + v, b + j, 1, 1, "#6c6888"); }
        }
        for (int j = 16; j < hauteur; j += 4) r(x, b + j, 1, 1, "#f0cc78");
        for (int i = 0; i < 8; i++) r(x + 1 + i, b + 20 + Math.round(Math.sin(i / 7.0 * Math.PI) * 2), 1, 1, "#e8bc58");   // la chaîne de montre
        for (int s : coudeD < 15 ? new int[] { -17 } : new int[] { -17, 12 }) { r(x + s, b + 13, 5, 2, "#8a2434"); r(x + s, b + 13, 5, 1, "#b84050"); }
        // Le nœud papillon
        r(x - 6, b + 1, 12, 5, "#1c1210"); r(x - 5, b + 2, 4, 3, "#a82c40"); r(x + 1, b + 2, 4, 3, "#8a2434"); r(x - 1, b + 2, 2, 3, "#d8586a"); r(x - 5, b + 2, 4, 1, "#d04c5e");
        for (int j = 0; j < TETE.length; j++) for (int i = 0; i < 20; i++) { String c = PEAU.get(TETE[j].charAt(i)); if (c != null) r(x - 10 + i, y + j, 1, 1, c); }
        // Les yeux suivent le moulin, et clignent
        r(x - 6, y + 10, 3, 2, cligne ? "#f0c8a4" : "#fdfdfd"); r(x - 1, y + 10, 5, 2, cligne ? "#dca47e" : "#d4ecf0");
        if (cligne) { r(x - 6, y + 11, 3, 1, "#ac7454"); r(x, y + 11, 3, 1, "#ac7454"); }
        else { r(x - 5 + regard, y + 10, 2, 2, "#1c1210"); r(x + 1 + regard, y + 10, 2, 2, "#1c1210"); r(x + 3, y + 10, 1, 1, "#fdfdfd"); }
        if (surpris) { r(x - 5, y + 8, 3, 1, "#f0c8a4"); r(x, y + 8, 4, 1, "#f0c8a4"); r(x - 5, y + 7, 3, 1, "#faf7f0"); r(x, y + 7, 4, 1, "#faf7f0"); }
        if (bouche) { r(x - 3, y + 17, 3, 1, "#5a1c1c"); r(x - 4, y + 16, 5, 1, "#1c1210"); }
    }
    private void main(double x, double y) { r(x - 1, y - 1, 7, 6, "#1c1210"); r(x, y, 5, 4, "#f0c8a4"); r(x, y + 3, 5, 1, "#dca47e"); }
    private void avantBras(double x0, double y0, double x1, double y1) {
        String[] c = { "#1c1210", "#b4aca0", "#ece6da" };
        int[][] f = { { -1, 6, 8 }, { 0, 4, 6 }, { 0, 4, 4 } };
        for (int q = 0; q < 3; q++) for (int k = 0; k <= 16; k++) r(x0 + (x1 - x0) * k / 16 + f[q][0], y0 + (y1 - y0) * k / 16 + f[q][0], f[q][1], f[q][2], c[q]);
        r(x1, y1, 4, 6, "#faf7f0"); r(x1 + 1, y1 + 2, 1, 1, "#e8bc58");   // la manchette et son bouton doré
    }
    private void porcelaine(double x, double y) {
        r(x - 1, y - 1, 11, 8, "#1c1210"); r(x, y, 9, 6, "#faf7f0"); r(x + 6, y, 3, 6, "#c8c0b4"); r(x, y + 2, 9, 1, "#4a6ea8"); r(x, y, 9, 1, "#e8bc58");
    }
    private void marchand(int x) {
        boolean trinque = mouture > OUVERTURE, moud = mouture >= 0;
        int y = SOL - 50 + (Math.sin(t * 1.6) > 0.4 ? 1 : 0);
        andree(x, y, SOL - y - TETE.length + 1, !trinque && t % 3.7 < 0.13, parle && (int) (t * 9) % 2 == 0, moud || Math.sin(t * 0.5) > 0.6 ? -1 : 0, mouture > 3.4, trinque ? 99 : 23, trinque ? 9 : 23);
        if (trinque) {   // il lève sa tasse au nouveau venu
            double my = SOL - 22 - Math.round(entre(mouture, OUVERTURE, OUVERTURE + 0.3) * 16);
            avantBras(x + 12, SOL - 24, x + 20, my + 3);
            main(x + 20, my); porcelaine(x + 18, my - 6);
        } else {         // il essuie sa tasse
            double va = moud ? 0 : Math.round(Math.sin(t * 5) * 2 * (Math.sin(t * 0.7) > -0.3 ? 1 : 0));
            avantBras(x - 17, SOL - 12, x - 11, SOL - 17);
            avantBras(x + 13, SOL - 12, x + 9 + va, SOL - 17);
            porcelaine(x - 6, SOL - 21);
            main(x - 8, SOL - 16);
            r(x + 2 + va, SOL - 21, 6, 11, "#1c1210"); r(x + 3 + va, SOL - 20, 4, 9, "#f4f0e6"); r(x + 4 + va, SOL - 18, 1, 7, "#c8c0b4");   // le torchon
            main(x + 5 + va, SOL - 17);
        }
    }

    private void tasse(int x) {
        r(x - 4, SOL - 2, 24, 2, "#160c06"); r(x - 3, SOL - 2, 22, 1, "#d8d0c0");
        r(x, SOL - 13, 16, 11, "#160c06"); r(x + 1, SOL - 12, 14, 9, "#e8e0d0"); r(x + 10, SOL - 12, 5, 9, "#b8ae9c"); r(x + 2, SOL - 10, 2, 6, "#ffffff");
        r(x + 1, SOL - 12, 14, 2, "#3a2014"); r(x + 3, SOL - 12, 6, 1, "#7a4a2c");
        r(x + 16, SOL - 10, 4, 1, "#160c06"); r(x + 19, SOL - 9, 1, 4, "#160c06"); r(x + 16, SOL - 5, 4, 1, "#160c06"); r(x + 16, SOL - 9, 3, 1, "#e8e0d0"); r(x + 18, SOL - 8, 1, 3, "#b8ae9c");
    }

    // Le moulin : une boîte en bois, un bol en laiton, la manivelle, et le tiroir d'où sort l'objet
    private void moulin(int cx, double tiroir, String lueur) {
        int x = cx - 16;
        r(x - 2, SOL - 3, 36, 3, "#160c06"); r(x - 1, SOL - 3, 34, 2, "#6a4020");
        r(x, SOL - 25, 32, 22, "#160c06"); r(x + 1, SOL - 24, 30, 20, "#8a5630");
        r(x + 1, SOL - 24, 30, 2, "#b87a48"); r(x + 1, SOL - 24, 2, 20, "#a66a3c"); r(x + 27, SOL - 24, 4, 20, "#64391c");
        for (int y : new int[] { 6, 11, 16 }) r(x + 4, SOL - 24 + y, 4, 1, "#744626");
        int tas = (int) Math.round(20 * entre(mouture, 0.15, 0.8) * (1 - entre(mouture, 0.9, 3)));   // les grains dans le bol
        for (int k = 0; k < 3; k++) for (int i = 0; i < tas - k * 5; i++) r(cx - (tas - k * 5 >> 1) + i, SOL - 36 - k, 1, 1, GRAINS[(i * 5 + k * 3) % 4]);
        for (int k = 0; k < 10; k++) {
            int l = 26 - k, x0 = cx - (l >> 1);
            r(x0, SOL - 35 + k, l, 1, "#160c06"); r(x0 + 1, SOL - 35 + k, l - 2, 1, k < 2 ? "#f0cc78" : "#c08e38");
            r(x0 + 3, SOL - 35 + k, 2, 1, "#f8e0a0"); r(x0 + l - 6, SOL - 35 + k, 5, 1, "#86601e");
        }
        // La manivelle, vue de côté : elle tourne à plat
        int mx = (int) Math.round(Math.cos(angle) * 17), my = (int) Math.round(Math.sin(angle) * 3), ay = SOL - 43;
        if (my < 0) bras(cx, ay, mx, my);
        r(cx - 1, ay, 3, 9, "#565c64"); r(cx - 1, ay, 1, 9, "#c8ced6");
        if (my >= 0) bras(cx, ay, mx, my);
        // Le tiroir : fermé, une lueur filtre par la fente ; ouvert, il déborde de lumière
        int d = (int) Math.round(tiroir * 6), large = 22 + (d >> 2) * 2, x0 = x + 5 - (d >> 2);
        r(x + 5, SOL - 14, 22, 11, "#160c06");
        if (lueur != null) voile(x + 6, SOL - 14, 20, 2 + d, clair(lueur, 0.35 + 0.65 * Math.max(tiroir, 0.5 + 0.5 * Math.sin(t * 22))));
        r(x0, SOL - 13 + d, large, 10, "#160c06"); r(x0 + 1, SOL - 12 + d, large - 2, 8, "#a0683a"); r(x0 + 1, SOL - 12 + d, large - 2, 1, "#d09860");
        r(cx - 2, SOL - 9 + d, 4, 3, "#e8bc58"); r(cx - 2, SOL - 9 + d, 2, 1, "#fff0b8");
    }
    private void bras(int cx, int ay, int mx, int my) {
        for (int k = 0; k <= 17; k++) r(cx + mx * k / 17.0 - 1, ay + my * k / 17.0, 2, 2, k % 5 != 0 ? "#8a9098" : "#c8ced6");
        r(cx + mx - 2, ay + my - 7, 5, 8, "#160c06"); r(cx + mx - 1, ay + my - 6, 3, 6, "#b03c28"); r(cx + mx - 1, ay + my - 6, 1, 6, "#e0705a");
    }

    /* ---------- L'objet : des rayons, puis la tenue qui sort du tiroir ---------- */
    private void rayons(double y, double force) {
        String c = objet.rarete().couleur;
        for (int k = 0; k < 12; k++) {
            double a = k * Math.PI / 6 + t * 0.35, b = a + 0.24;
            Path2D q = new Path2D.Double();
            q.moveTo(CX, y); q.lineTo(CX + Math.cos(a) * L, y + Math.sin(a) * L); q.lineTo(CX + Math.cos(b) * L, y + Math.sin(b) * L);
            g.setColor(clair(c, force * (k % 2 != 0 ? 0.16 : 0.3)));
            g.fill(q);
        }
        halo(CX, y, 56, clair(c, force * 0.6));
    }
    private void sortie() {
        double k = entre(mouture, OUVERTURE, OUVERTURE + 0.55);
        int taille = (int) Math.round(64 * k * (1 + Math.sin(k * Math.PI) * 0.25));
        double y = SOL - 12 - (SOL - 48) * k + Math.sin(t * 2) * 1.5;
        if (taille > 0) g.drawImage(Tenue.filtrer(objet.tenue(), Tenue.sprites(objet.perso(), objet.tenue()).arret(), t), (int) Math.round(CX - taille * 0.3), (int) Math.round(y - taille / 2.0), taille, taille, null);
    }

    /* ---------- Une image de l'animation ---------- */
    private void avancer(double dt) {
        t += dt;
        if (Math.random() < 7 * dt) { Poussiere p = jeter(CX + Monde.hasard(29, 37), SOL - 14, "#f4ece0", Monde.hasard(-2, 2), -9, 2.2); p.taille = 3; p.voile = 0.22; }   // la tasse fume
        if (mouture >= 0) {
            double avant = mouture, m = mouture += dt, e = elan(), tours = Math.floor(angle / Math.PI);
            if (m < 0.8) for (int k = 0; k < 2; k++) jeter(CX + Monde.hasard(-8, 8), -4, GRAINS[(int) (Math.random() * 4)], 0, 70, 0.42).poids = 160;
            angle += e * 24 * dt;
            if (e > 0.05 && Math.floor(angle / Math.PI) != tours) Son.effet("caisse-tick", 1 + 0.6 * entre(m, 0.6, 3.1));
            if (e > 0.3 && Math.random() < 30 * dt) jeter(CX + Monde.hasard(-12, 12), SOL - 36, "#a87c50", Monde.hasard(-15, 15), -14, 0.7).voile = 0.6;
            if (avant < OUVERTURE && m >= OUVERTURE) for (int k = 0; k < 90; k++) {
                double a = Monde.hasard(0, Math.PI * 2), v = Monde.hasard(30, 140);
                Poussiere p = jeter(CX, SOL - 20, k % 3 != 0 ? objet.rarete().couleur : k % 2 != 0 ? "#fff0b8" : GRAINS[k % 4], Math.cos(a) * v, Math.sin(a) * v - 40, Monde.hasard(0.9, 1.7));
                p.poids = 130; p.taille = 1 + k % 3;
            }
            if (m > OUVERTURE && Math.random() < 18 * dt) jeter(CX + Monde.hasard(-35, 35), SOL - Monde.hasard(0, 66), Math.random() < 0.5 ? "#ffffff" : objet.rarete().couleur, 0, -8, 0.7).taille = 1;
        }
        for (Poussiere p : poussieres) { p.age += dt; p.vy += p.poids * dt; p.x += p.vx * dt; p.y += p.vy * dt; }
        poussieres.removeIf(p -> p.age >= p.vie);
    }
    private void dessiner() {
        double e = elan(), tiroir = entre(mouture, 3.4, 4.2);
        boolean sorti = mouture > OUVERTURE;
        g.drawImage(fond, 0, 0, null);
        lampes();
        sac(CX - 74);
        if (tiroir == 0) marchand(CX + 62);
        tasse(CX + 25);
        if (tiroir > 0) { voile(0, 0, L, H, new Color(8, 4, 2, (int) (153 * tiroir))); rayons(sorti ? 44 : SOL - 12, sorti ? 1 : tiroir * 0.5); marchand(CX + 62); }   // (lui reste bien visible)
        // Pendant la mouture, la lueur passe par toutes les couleurs : la vraie n'apparaît qu'à l'ouverture du tiroir
        String lueur = mouture < 0.8 ? null : mouture < 3.4 ? Rarete.values()[3 + (int) (mouture * 9) % 3].couleur : objet.rarete().couleur;
        moulin(CX + (e > 0.1 ? (int) Math.round(Monde.hasard(-1.2, 1.2) * e) : 0), tiroir, lueur);
        if (sorti) sortie();
        for (Poussiere p : poussieres) voile(p.x, p.y, p.taille, p.taille, clair(p.couleur, p.voile * (1 - p.age / p.vie)));
    }
}
