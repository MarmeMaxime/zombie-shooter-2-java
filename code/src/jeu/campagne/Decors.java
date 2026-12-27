package jeu.campagne;

import static jeu.base.Dessin.*;
import java.awt.Graphics2D;
import java.awt.Shape;
import java.awt.geom.AffineTransform;
import java.awt.geom.Path2D;
import java.awt.geom.Rectangle2D;
import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.List;
import jeu.base.Images;
import jeu.base.Monde;
import jeu.partie.Partie;
import jeu.persos.Joueur;
import jeu.persos.Perso;
import jeu.persos.Tenue;

/** Ce qui bouge dans les décors de la campagne : le feu du camp, les réverbères, les tapis roulants, le néon du Candidat… */
public final class Decors {
    private Decors() { }

    /* ---------- Le camp ---------- */
    public static final double CAMP_BORD = 236, FEU_X = 172, FEU_Y = 318, LABO_X = 84, LABO_Y = 142, JEEP_X = 26, JEEP_Y = 214;
    private static final double[][] GUIRLANDES = { { 158, 64, 46, 144, 16 }, { 46, 144, 136, 218, 14 }, { 134, 218, 122, 350, 10 }, { 122, 350, 180, 350, 8 } };
    public static final BufferedImage JEEP = Images.une("campagne/objets/jeep"), CAMION = Images.une("campagne/objets/camion");

    /** Une image à sa vraie taille. */
    public static void poser(Graphics2D g, BufferedImage img, double x, double y) { image(g, img, Math.round(x), Math.round(y), img.getWidth(), img.getHeight()); }

    /** Le camp grandit avec la campagne : étape de 0 à 5. */
    public static void camp(Graphics2D g, double largeur, int etape) {
        Partie.dessinerDecor(g, "camp", largeur);
        if (etape > 0) poser(g, Images.une("decors/camp-etape" + etape), 0, 0);
    }
    public static void feu(Graphics2D g, double t) {
        String[] couleurs = { "#ff5a1a", "#ff8a2a", "#ffc040", "#fff0a0" };
        for (int k = 0; k < 4; k++) {
            double h = 9 - k * 2 + Math.round(Math.sin(t * 9 + k * 1.7) * 2), l = 10 - k * 2.5;
            pave(g, FEU_X - l / 2 + Math.sin(t * 7 + k) * 1.5, FEU_Y - 3 - h, Math.round(l), h, couleurs[k]);
        }
        for (int k = 0; k < 3; k++) {
            double age = (t * 0.8 + k / 3.0) % 1;
            alpha(g, 1 - age);
            pave(g, FEU_X - 2 + Math.sin(t * 3 + k * 2) * 4, FEU_Y - 12 - age * 18, 1, 1, "#ffb040");
        }
        alpha(g, 1);
    }
    /** Le Sergent respire, et la fumée de son cigare monte. */
    public static void sergent(Graphics2D g, double x, double y, double t, boolean pyjama, boolean parle) {
        double sy = y + Math.round((Math.sin(t * 2.6) + 1) / 2);
        poser(g, sergent(pyjama, parle), x, sy);
        for (int k = 0; k < 4; k++) {
            double age = (t * 0.6 + k / 4.0) % 1, c = age > 0.5 ? 2 : 1;
            alpha(g, 0.7 * (1 - age));
            pave(g, x + 42 + Math.sin(t * 2 + k * 1.7) * 2 + age * 4, sy + 12 - age * 22, c, c, "#c8c8c8");
        }
        alpha(g, 1);
    }
    static BufferedImage sergent(boolean pyjama, boolean parle) { return Images.une("campagne/sergent" + (pyjama ? "-pyjama" : "") + (parle ? "/parle" : "/repos")); }
    /** Les ampoules des guirlandes (étape 5), pour la nuit. */
    public static List<double[]> ampoules() {
        List<double[]> l = new ArrayList<>();
        for (double[] f : GUIRLANDES) for (int k = 0; k < 7; k++) {
            double p = (k + 0.5) / 7;
            l.add(new double[] { f[0] + (f[2] - f[0]) * p, f[1] + (f[3] - f[1]) * p + Math.sin(p * Math.PI) * f[4] });
        }
        return l;
    }

    /* ---------- Effets communs ---------- */
    /** Un arc électrique qui grésille. */
    static void arc(Graphics2D g, double x1, double y1, double x2, double y2, double t, double force) {
        int n = 14, graine = (int) (t / 0.045);
        double[] points = new double[2 * n + 2];
        for (int k = 0; k <= n; k++) {
            double f = k / (double) n, bruit = k == 0 || k == n ? 0 : Math.sin((graine + k) * 12.9898) * 43758.5453 % 1 * 10;
            points[2 * k] = x1 + (x2 - x1) * f;
            points[2 * k + 1] = y1 + (y2 - y1) * f + bruit - 12 * Math.sin(f * Math.PI);
        }
        alpha(g, force);
        teinte(g, 0x78DCFF, 0.35); trait(g, 5); ligne(g, points);
        couleur(g, "#bff4ff"); trait(g, 2); ligne(g, points);
        couleur(g, "#ffffff"); trait(g, 1); ligne(g, points);
        alpha(g, 1);
    }
    /** La foudre de Lassie, de sa main à une borne : elle change à chaque image. */
    public static void brancher(Graphics2D g, double x0, double y0, double x1, double y1, int n) {
        for (int c = 0; c < 2; c++) {
            Path2D p = new Path2D.Double();
            p.moveTo(x0, y0);
            for (int k = 1; k < n; k++) p.lineTo(x0 + (x1 - x0) * k / n + (Math.random() - 0.5) * 8, y0 + (y1 - y0) * k / n + (Math.random() - 0.5) * 8);
            p.lineTo(x1, y1);
            couleur(g, c == 0 ? "#5ab0ff" : "#e8f6ff"); trait(g, c == 0 ? 4 : 1.5); alpha(g, c == 0 ? 0.35 : 0.95);
            g.draw(p);
        }
        alpha(g, 1);
    }
    public static double hasard(double i) { double v = Math.sin(i * 127.1 + 311.7) * 43758.5453; return v - Math.floor(v); }

    /** Une des filles de Mira : ronde, noire, lustrée, avec son ruban rose. */
    public static void bombe(Graphics2D g, double x, double y, double t) {
        couleur(g, "#050505"); ovale(g, x, y, 9.5, 9.5);
        couleur(g, "#1e1e24"); ovale(g, x, y, 8.5, 8.5);
        couleur(g, "#2e2e38"); ovale(g, x - 1.5, y - 1.5, 6, 6);
        couleur(g, "#45455a"); ovale(g, x - 3, y - 3, 3, 3);
        motif(g, x, y, "-5,-5,2,2,d8d8e8 -3,-6,1,1,a8a8c0 -3,-12,6,4,050505 -2,-12,4,3,6a6a72 -2,-12,4,1,9a9aa2");
        for (int k = 0; k < 6; k++) rect(g, x + k * 1.2, y - 13 - Math.round(Math.sin(k * 0.9) * 1.5), 1, 1, k % 2 == 1 ? "#a88040" : "#d8b060");
        motif(g, x, y, "6,-4,3,3,e05a98 9,-7,4,3,f07ab0 9,-1,4,3,f07ab0 10,-6,2,1,ffb0d8");
        if (Math.sin(t * 2.3) > 0.9) motif(g, x, y, "-6,-10,1,4,ffffff -8,-8,5,1,ffffff");
    }

    /* ---------- La caserne ---------- */
    static final double BUREAU_X = 40, BUREAU_Y = 196;
    static void bureau(Graphics2D g, boolean radio) {
        double x = BUREAU_X, y = BUREAU_Y, r = x + 64;
        alpha(g, 0.3); rect(g, x + 4, y + 36, 112, 6, "#1a1814"); alpha(g, 1);
        motif(g, x, y, "0,0,112,10,7e5634 0,0,112,2,a07854 0,9,112,1,4e3420");
        for (int k = 0; k < 6; k++) rect(g, x + 6 + k * 18, y + 4 + k % 2, 10, 1, "#6e4a2a");
        motif(g, x, y, "2,10,108,28,5e3e22 2,10,108,1,3a2614");
        for (int dx : new int[] { 6, 60 }) motif(g, x + dx, y, "0,14,46,20,6e4a2a 0,14,46,1,8a6040 45,14,1,20,4a3018 20,22,6,2,d8b060 20,24,6,1,8a6a30");
        motif(g, x, y, "6,-4,24,5,d8c890 8,-7,22,4,e4d6a0 10,-9,20,3,cfc088 12,-6,9,2,b02020 6,0,24,1,a8986a 34,-7,7,7,e8e4dc 41,-5,2,3,e8e4dc 35,-7,5,1,4a2a1a 34,-1,7,1,a8a49c 48,-2,8,2,3a4a3a 51,-14,2,12,3a4a3a 46,-18,10,5,4a5e4a 47,-13,8,1,f0e8a8");
        motif(g, r, y, "0,-26,42,26,4e5a3a 0,-26,42,2,6a7650 41,-26,1,26,343e26 0,-1,42,1,343e26 3,-22,16,7,1a2018");
        rect(g, r + 4, y - 21, 14, 5, radio ? "#5aff7a" : "#2a4a2e");
        for (int k = 0; k < 4; k++) rect(g, r + 5 + k * 3, y - 20 + k % 2, 1, 3, radio ? "#1a4a22" : "#1a2a1c");
        for (int k = 0; k < 3; k++) motif(g, r + k * 6, y, "4,-11,4,4,2a2a2a 5,-11,1,2,9a9a9a");
        for (int k = 0; k < 5; k++) rect(g, r + 23, y - 22 + k * 3, 15, 1, "#2e3626");
        rect(g, r + 22, y - 7, 4, 4, radio ? "#ff4a3a" : "#5a1a14");
        motif(g, r, y, "28,-8,12,5,1e1e1e 29,-9,3,2,1e1e1e 36,-9,3,2,1e1e1e");
        for (int k = 0; k < 5; k++) rect(g, r + 41 + k, y - 4 + k % 2, 1, 1, "#1e1e1e");
        motif(g, r, y, "38,-52,1,26,2a2a2a 37,-53,3,2,5a5a5a");
    }

    /* ---------- La centrale ---------- */
    public static final double GRILLAGE = 44;
    /** La route de la ligne : l'image se répète sans raccord. */
    public static void route(Graphics2D g, double decalage, double largeur) {
        BufferedImage img = Images.une("decors/ligne");
        int l = img.getWidth();
        for (double x = -Math.round(decalage % l); x < largeur; x += l) image(g, img, x, 0, l, Monde.HAUTEUR);
    }
    public static void centrale(Graphics2D g, double x, double t) {
        poser(g, Images.une("decors/centrale"), x, 0);
        couleur(g, "#f4f4f0");
        for (double[] tour : new double[][] { { 430, 104, 62 }, { 448, 300, 58 } }) for (int k = 0; k < 7; k++) {
            double a = (t * 0.18 + k / 7.0) % 1;
            alpha(g, 0.45 * (1 - a));
            ovale(g, x + tour[0] + a * 60 + Math.sin(t + k) * 4, tour[1] - a * 30, tour[2] * (0.35 + a * 0.5), tour[2] * (0.3 + a * 0.4));
        }
        boolean allume = Math.sin(t * 23) > -0.85;
        for (double y : new double[] { 158, 272 }) {
            alpha(g, allume ? 0.25 : 0.12);
            couleur(g, "#ffe080"); ovale(g, x + GRILLAGE + 2, y, 26, 26);
            alpha(g, 1);
            pave(g, x + GRILLAGE, y - 2, 4, 4, allume ? "#fff4b0" : "#c8b060");
        }
    }

    /* ---------- La préfecture ---------- */
    /** x en part de la largeur, y : deux par disjoncteur, puis les derniers à la fin. */
    public static final double[][] REVERBERES = { { 0.27, 74 }, { 0.46, 342 }, { 0.2, 342 }, { 0.6, 74 }, { 0.4, 74 }, { 0.74, 342 }, { 0.95, 74 }, { 0.92, 342 } };
    public static final double FOURGON_X = 0.79, FOURGON_Y = 74;
    public static void reverbere(Graphics2D g, double largeur, int i) {
        double x = Math.round(largeur * REVERBERES[i][0]), y = REVERBERES[i][1];
        alpha(g, 0.22);
        couleur(g, "#ffd070"); ovale(g, x, y + 8, 55.2, 36.8);
        couleur(g, "#ffe09a"); ovale(g, x, y + 8, 31.2, 20.8);
        alpha(g, 1);
        for (int d : new int[] { -13, 13 }) motif(g, x + d, y, "-4,-4,8,8,ffd070 -2,-2,5,5,fffbe0");
    }
    /** Les ondes d'un haut-parleur : k arcs qui s'éloignent vers la gauche. */
    public static void ondes(Graphics2D g, double largeur, double t, double force) {
        couleur(g, "#ffe9a0"); trait(g, 2);
        for (int k = 0; k < 3; k++) {
            double f = (t * 1.2 + k / 3.0) % 1;
            alpha(g, (1 - f) * force);
            demiCercle(g, largeur * FOURGON_X + 6, FOURGON_Y, 12 + f * 46, 100);
        }
        alpha(g, 1);
    }
    static void demiCercle(Graphics2D g, double x, double y, double r, double ouverture) { g.draw(new java.awt.geom.Arc2D.Double(x - r, y - r, 2 * r, 2 * r, 180 - ouverture / 2, ouverture, java.awt.geom.Arc2D.OPEN)); }

    /* ---------- L'entrepôt ---------- */
    public static final double[] LIGNES = { 52, 170, 288 };              // la hauteur d'un perso au milieu de chaque tapis
    public static final double DEMI_TAPIS = 26, FIN_TAPIS = Joueur.X + Joueur.TAILLE + 10, PORTE = 142, MUR = 214;
    public static void tapis(Graphics2D g, double largeur, int k, double defile, String voyant) {
        double y = LIGNES[k] + 24, h = 44, x0 = FIN_TAPIS, pas = 28;
        rect(g, x0, y, largeur - x0, h, "#2e3237");
        rect(g, x0, y + 4, largeur - x0, h - 10, "#383d43");
        for (double x = x0 - (defile % pas + pas) % pas; x < largeur; x += pas) {
            double gauche = Math.max(x0, Math.round(x));
            if (x >= x0 - 2) { rect(g, gauche, y, 2, h, "#1e2124"); rect(g, gauche + 2, y, 1, h, "#50565d"); }
            if (x + 8 < x0) continue;
            for (int j = 0; j < 5; j++) { pave(g, x + 8 + j * 2, y + 21 - j * 2, 3, 2, "#6a7178"); pave(g, x + 8 + j * 2, y + 21 + j * 2, 3, 2, "#6a7178"); }
        }
        rect(g, x0, y, 4, h, "#8a9198"); rect(g, x0 + 1, y, 1, h, "#c8ced4");
        for (double j = y + (Math.round(defile) % 8 + 8) % 8; j < y + h; j += 8) rect(g, x0, j, 4, 1, "#4c5258");
        for (double x : new double[] { x0 + 10, Math.round((x0 + largeur) / 2), largeur - 26 }) {
            rect(g, x, y - 13, 16, 9, "#16181b");
            alpha(g, 0.25); rect(g, x - 3, y - 16, 22, 15, voyant); alpha(g, 1);
            rect(g, x + 2, y - 11, 12, 5);
            teinte(g, 0xffffff, 0.6); rect(g, x + 3, y - 11, 4, 1);
        }
    }
    /** Une caisse marquée : les deux chevrons et le point, et l'étiquette « fragile ». */
    public static final BufferedImage CAISSE = caisse();
    private static BufferedImage caisse() {
        BufferedImage img = Images.vide(34, 34);
        Graphics2D g = img.createGraphics();
        motif(g, 0, 0, "0,0,34,34,4e3418 1,1,32,32,b98a50");
        String[] planches = { "#c4965a", "#b88a4e", "#c09256", "#ae8046" };
        for (int k = 0; k < 4; k++) { rect(g, 1, 1 + k * 8, 32, 7, planches[k]); rect(g, 1, 1 + k * 8, 32, 1, "#dcb47a"); rect(g, 5 + k * 6, 4 + k * 8, 7, 1, "#9a6e38"); }
        motif(g, 0, 0, "1,1,4,32,a87a40 29,1,4,32,a87a40 1,1,1,32,dcb47a");
        for (int[] c : new int[][] { { 0, 0 }, { 28, 0 }, { 0, 28 }, { 28, 28 } }) motif(g, c[0], c[1], "0,0,6,6,5c646c 0,0,6,1,98a2ac 2,2,2,2,22262a");
        for (int x : new int[] { 9, 14 }) for (int k = 0; k < 4; k++) { rect(g, x + k, 7 + k, 2, 2, "#2e1a0c"); rect(g, x + k, 14 - k, 2, 2, "#2e1a0c"); }
        motif(g, 0, 0, "22,10,3,3,2e1a0c 8,20,18,10,c8382c 8,20,18,1,ee7a68 11,22,4,3,f8f0e4 12,25,2,2,f8f0e4 11,27,4,1,f8f0e4 17,23,7,1,f8f0e4 17,25,5,1,f8f0e4 17,27,6,1,f8f0e4");
        g.dispose();
        return img;
    }
    /** Un perso debout avec sa tenue, tourné vers la droite ou vers la gauche. */
    static void perso(Graphics2D g, Perso p, boolean marche, double x, double y, boolean versGauche, double t) {
        Tenue tenue = Tenue.portee(p);
        Tenue.Sprites s = Tenue.sprites(p, tenue);
        AffineTransform avant = g.getTransform();
        g.translate(versGauche ? x + 64 : x, y);
        if (versGauche) g.scale(-1, 1);
        Tenue.dessiner(g, tenue, marche ? s.marche()[(int) (t * 16) % 8] : s.arret(), 0, 0, 64, 0, t);
        g.setTransform(avant);
    }
    /** Brutus, coincé dans la porte du personnel : on n'en voit que ce qui passe. */
    public static void brutusCoince(Graphics2D g, double t) {
        boolean effort = Math.sin(t * 0.9) > 0.3;
        Shape cadre = g.getClip();
        g.clip(new Rectangle2D.Double(PORTE, 16, 28, 46));
        perso(g, Perso.BRUTUS, false, PORTE - 13 + (effort ? Math.round(Math.sin(t * 22)) : 0), 4 + Math.round((Math.sin(t * 2) + 1) / 2), false, t);
        g.setClip(cadre);
        if (effort) for (int[] d : new int[][] { { -6, 22 }, { -8, 32 }, { 33, 24 }, { 36, 34 } }) rect(g, PORTE + d[0], d[1] + Math.round(Math.sin(t * 9 + d[0])), 4, 1, "#e8f0f4");
    }
    /** Le pan de mur où Brutus cogne : des fissures, puis un trou (ouverture de 0 à 1). */
    public static void murBrutus(Graphics2D g, double ouverture, double secousse) {
        if (ouverture <= 0) return;
        AffineTransform avant = g.getTransform();
        g.translate(MUR + (secousse > 0 ? Math.round(Math.sin(secousse * 70) * 2) : 0), 37);
        couleur(g, "#2a1512"); trait(g, 1.5);
        for (int k = 0; k < 9; k++) {
            double a = k * 0.7 + 0.2, l = (12 + k * 7 % 11) * Math.min(1.3, 0.5 + ouverture);
            ligne(g, 0, 0, Math.cos(a) * l * 0.5 + 2, Math.sin(a) * l * 0.45 - 1, Math.cos(a) * l, Monde.borner(Math.sin(a) * l, -28, 22));
        }
        if (ouverture > 0.3) {
            double f = (ouverture - 0.3) / 0.7;
            for (int c = 0; c < 2; c++) {
                double gros = c == 0 ? 1.14 : 1;
                Path2D trou = new Path2D.Double();
                for (int k = 0; k < 14; k++) {
                    double a = k / 14.0 * Math.PI * 2, bord = 0.82 + k * 37 % 10 / 28.0, x = Math.cos(a) * 25 * f * gros * bord, y = Monde.borner(Math.sin(a) * 29 * f * gros * bord, -29, 21);
                    if (k == 0) trou.moveTo(x, y); else trou.lineTo(x, y);
                }
                trou.closePath();
                couleur(g, c == 0 ? "#b87a68" : "#0e1118"); g.fill(trou);
            }
            for (int k = 0; k < (int) (f * 12); k++) {
                double bx = -32 + k * 29 % 62, by = 24 + k * 13 % 12;
                teinte(g, 0x0E1013, 0.35); rect(g, bx + 1, by + 2, 10, 5);
                rect(g, bx, by, 10, 5, k % 2 == 1 ? "#95594d" : "#7f483f"); rect(g, bx, by, 10, 1, "#b87a68");
            }
        }
        if (secousse > 0) { alpha(g, secousse); for (int k = 0; k < 9; k++) pave(g, Math.cos(k * 2.3) * (36 - secousse * 40), Math.sin(k * 1.7) * 16 + (0.5 - secousse) * 30, 3, 3, "#d8c4b8"); alpha(g, 1); }
        g.setTransform(avant);
    }
    /** Les caisses récupérées, empilées contre le bureau. */
    public static void pile(Graphics2D g, int n) { for (int k = 0; k < n; k++) image(g, CAISSE, 1 + k % 2 * 21 + (k > 3 ? 2 : 0), 322 - k / 2 * 18, 22, 22); }
    /** La serrure du bureau (part de 0 à 1 ; négative : elle dort). */
    public static void serrure(Graphics2D g, double part, double t) {
        rect(g, 28, 194, 6, 5, part < 0 ? "#701c14" : part >= 1 || (int) (t * 4) % 2 == 1 ? "#60f070" : "#1c5a28");
        if (part < 0) return;
        for (int k = 0; k < 10; k++) rect(g, 38, 232 - k * 8, 4, 6, part * 10 > k ? "#60f070" : "#24402a");
        alpha(g, 0.18); rect(g, 32, 232 - part * 76, 14, part * 80, "#60f070"); alpha(g, 1);
    }

    /* ---------- La salle des fêtes ---------- */
    public static final double[][] BOITIERS = { { 0.5, 92 }, { 0.53, 205 }, { 0.46, 318 } };   // part de la largeur (coin gauche), hauteur du milieu
    static final double ESTRADE = 132;
    private static final String SLOGAN = "RENDEZ LA LUMIERE";
    private static final java.util.Map<Character, String> LETTRES = java.util.Map.of('A', "010101111101101", 'D', "110101101101110", 'E', "111100110100111", 'I', "111010010010111",
        'L', "100100100100111", 'M', "101111111101101", 'N', "110101101101101", 'R', "110101110101101", 'U', "101101101101111", 'Z', "111001010100111");
    public static double neonX(double largeur) { return Math.round(largeur * 0.5 - 134); }
    /** Le slogan allumé : une lettre fatigue de temps en temps. */
    public static void neonGala(Graphics2D g, double largeur, double t) {
        double x0 = neonX(largeur), lueur = 0.16 + 0.03 * Math.sin(t * 5);
        alpha(g, lueur); rect(g, x0 - 14, 8, 296, 32, "#ffd860");
        alpha(g, lueur * 0.5); rect(g, x0 - 24, 41, 316, 26);
        alpha(g, 1);
        for (int k = 0; k < SLOGAN.length(); k++) {
            String l = LETTRES.get(SLOGAN.charAt(k));
            if (l == null || k == 11 && Math.sin(t * 3) + Math.sin(t * 17) > 1.2) continue;
            for (int i = 0; i < 15; i++) if (l.charAt(i) == '1') motif(g, x0 + k * 16 + i % 3 * 4, 15 + i / 3 * 4, "0,0,4,4,ffb428 1,1,2,2,fff6cc");
        }
        rect(g, x0 + 227, 10, 5, 3, "#ffe898");   // l'accent
    }
}
