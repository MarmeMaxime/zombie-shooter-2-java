package jeu.boutique;

import java.awt.*;
import java.awt.geom.Path2D;
import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.List;
import jeu.base.Monde;
import jeu.base.Son;
import jeu.persos.Rarete;
import jeu.persos.Tenue;
import jeu.progression.Progres;

/** La réserve du torréfacteur, dessinée en petits pixels : le moulin, le sac de grains, les bocaux et Monsieur Andrée. */
public final class SceneCafe extends SceneAndree {
    static final double OUVERTURE = 4.3;          // secondes entre le départ du moulin et l'objet (calé sur le suspense)
    public static final int H = 70;
    private static final int SOL = 55;
    private static final String[] GRAINS = { "#3a2014", "#5a3420", "#7a4a2c", "#4a2a1a" };

    private final BufferedImage image = new BufferedImage(L, H, BufferedImage.TYPE_INT_RGB), fond = new BufferedImage(L, H, BufferedImage.TYPE_INT_RGB);
    private double angle, mouture = -1;        // mouture : depuis combien de temps le moulin tourne (négatif : à l'arrêt)
    private Caisse.Objet objet;
    private boolean parle;

    public SceneCafe() { g = fond.createGraphics(); preparerFond(); g.dispose(); }
    void moudre(Caisse.Objet o) { poussieres.clear(); objet = o; mouture = 0; }
    void ranger() { mouture = -1; poussieres.clear(); }

    @Override public List<Chose> choses() {
        List<Chose> l = new ArrayList<>();
        l.add(new Chose("bocauxG", 88, 4, 84, 35, q -> tinter(88 + q * 84)));
        l.add(new Chose("bocauxD", 372, 4, 80, 26, q -> tinter(372 + q * 80)));
        for (int s : new int[] { -1, 1 }) l.add(new Chose("lampe" + s, CX + s * 42 - 8, 0, 16, 17, q -> bruit("bouton", 1, 0.4)));
        l.add(new Chose("torrefacteur", 7, SOL - 53, 78, 53, q -> { bruit("fumigene", 1.4, 0.8); eclats(38, SOL - 50, 14, GRAINS); }));
        l.add(new Chose("bol", 81, SOL - 9, 19, 9, q -> { bruit("caisse-tick", 1.2, 0.5); eclats(90, SOL - 7, 8, GRAINS); }));
        l.add(new Chose("sacs", 102, SOL - 31, 50, 31, q -> { bruit("pelletee", 1, 0.25); eclats(102 + q * 50, SOL - 26, 10, GRAINS); }));
        l.add(new Chose("jute", CX - 75, SOL - 34, 36, 34, q -> { bruit("pelletee", 1.2, 0.25); eclats(CX - 57, SOL - 30, 12, GRAINS); }));
        l.add(new Chose("sacsD", 384, SOL - 15, 64, 15, q -> { bruit("pelletee", 0.9, 0.25); eclats(384 + q * 64, SOL - 13, 8, GRAINS); }));
        l.add(new Chose("percolateur", 323, SOL - 53, 50, 53, q -> { bruit("pschitt", 0.8, 0.3); vapeur(347, SOL - 50, 26, 30); }));
        l.add(new Chose("chat", 400, SOL - 28, 32, 16, q -> { bruit("ronron", 1, 1); for (int k = 0; k < 3; k++) { Poussiere p = jeter(403 + k * 8, SOL - 28 - k * 3, "#ff7a90", Monde.hasard(-2, 2), -11, 1.5); p.taille = 2; p.coeur = true; } }));
        l.add(new Chose("", CX + 43, SOL - 51, 38, 51, null));
        l.add(new Chose("tasse", CX + 20, SOL - 15, 24, 15, q -> { bruit("pschitt", 1.6, 0.12); vapeur(CX + 33, SOL - 14, 14, 14); }));
        l.add(new Chose("moulin", CX - 18, SOL - 51, 37, 51, q -> bruit("caisse-tick", 1, 0.8)));   // (un tour de manivelle pour rien)
        return l;
    }
    private void tinter(double x) { bruit("ton660", Monde.hasard(1.6, 2.4), 0.7); for (int k = 0; k < 6; k++) { Poussiere p = jeter(x + Monde.hasard(-6, 6), Monde.hasard(8, 30), "#ffffff", 0, -5, Monde.hasard(0.3, 0.7)); p.taille = 1; } }
    private void vapeur(double x, double y, int n, double force) { for (int k = 0; k < n; k++) { Poussiere p = jeter(x + Monde.hasard(-3, 3), y, "#f4ece0", Monde.hasard(-force, force) * 0.7, -force * Monde.hasard(0.4, 1.2), Monde.hasard(0.7, 1.5)); p.taille = 3; p.voile = 0.35; } }

    /** Avance, puis rend l'image du moment. */
    public BufferedImage image(double dt, boolean parle) {
        this.parle = parle;
        avancer(dt);
        g = image.createGraphics();
        dessiner();
        g.dispose();
        return image;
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
        for (int y : new int[] { 19, 39 }) { etagere(4, CX - 53, y); etagere(CX + 53, L - 4, y); }
        torrefacteur(8);
        reserve(102, 0); reserve(116, 0); reserve(108, 15);
        percolateur(326); reserve(384, 0); reserve(412, 0);
        r(0, SOL, L, H - SOL, "#4c2e1a"); r(0, SOL, L, 3, "#9a6840"); r(0, SOL, L, 1, "#c89060"); r(0, SOL + 3, L, 2, "#22120a");   // le comptoir
        for (int x = CX % 30 - 30; x < L; x += 30) { r(x, SOL + 5, 1, H, "#2a170c"); r(x + 1, SOL + 5, 1, H, "#63402a"); }
        r(0, H - 5, L, 2, "#b07a34"); r(0, H - 5, L, 1, "#e8bc68");                       // le filet de cuivre
        for (int k = 0; k < 12; k++) r((k * 53 + 17) % L, SOL - 1, 2, 1, GRAINS[k % 4]);   // des grains oubliés
    }

    /** Le grand torréfacteur : un tambour de cuivre au-dessus du feu, et la trémie pleine de grains. */
    private void torrefacteur(int x) {
        int y = SOL - 52;
        for (int k = 0; k < 11; k++) { int l = 34 - k * 2; r(x + 30 - l / 2, y + k, l, 1, "#120a06"); r(x + 31 - l / 2, y + k, l - 2, 1, k < 2 ? GRAINS[k + 1] : "#7c8088"); r(x + 32 - l / 2, y + k, 3, 1, "#b8bec6"); }   // la trémie
        r(x + 68, 0, 9, SOL - 30, "#120a06"); r(x + 69, 0, 7, SOL - 30, "#5c626a"); r(x + 69, 0, 2, SOL - 30, "#949ca6"); r(x + 60, SOL - 34, 17, 8, "#120a06"); r(x + 60, SOL - 33, 16, 6, "#5c626a");   // la cheminée
        r(x, y + 10, 64, 28, "#120a06"); r(x + 1, y + 11, 62, 26, "#a85c2c");                                                      // le tambour
        for (int k = 0; k < 26; k++) r(x + 1, y + 11 + k, 62, 1, k < 2 ? "#e8a468" : k < 6 ? "#d08444" : k < 15 ? "#b46830" : k < 21 ? "#8c4c22" : "#683616");
        for (int k : new int[] { 3, 22, 42, 59 }) { r(x + k, y + 11, 2, 26, "#e8bc58"); r(x + k + 1, y + 11, 1, 26, "#8a6424"); }
        r(x + 26, y + 15, 14, 14, "#120a06"); r(x + 27, y + 16, 12, 12, "#e8bc58"); r(x + 28, y + 17, 10, 10, "#2a1810");         // le hublot
        r(x + 2, y + 38, 60, 14, "#120a06"); r(x + 3, y + 39, 58, 12, "#3c3c42"); r(x + 3, y + 39, 58, 1, "#6a6a72"); r(x + 14, y + 42, 36, 8, "#120a06");   // le foyer
        r(x + 7, y + 43, 4, 4, "#e8e0d0"); r(x + 8, y + 44, 2, 1, "#c03828"); r(x + 53, y + 43, 4, 4, "#e8bc58");
        r(x + 60, y + 24, 16, 5, "#120a06"); r(x + 60, y + 25, 15, 3, "#d08444");                                                  // le bec
    }
    /** Un sac de la réserve, couché. */
    private void reserve(int x, int leve) {
        int[] l = { 24, 30, 33, 35, 36, 36, 36, 36, 36, 36, 36, 35, 34, 32, 28 };
        for (int k = 0; k < l.length; k++) { int x0 = x + 18 - l[k] / 2; r(x0, SOL - 15 - leve + k, l[k], 1, "#160c06"); if (k > 0) { r(x0 + 1, SOL - 15 - leve + k, l[k] - 2, 1, k < 3 ? "#c8a26c" : k < 10 ? "#a88050" : "#7e5c34"); for (int i = 2 + k % 3; i < l[k] - 2; i += 5) r(x0 + i, SOL - 15 - leve + k, 1, 1, "#8c683c"); } }
        r(x + 13, SOL - 10 - leve, 10, 6, "#6a4826"); r(x + 15, SOL - 9 - leve, 6, 4, "#c8a26c"); r(x + 17, SOL - 9 - leve, 1, 4, "#5a3418");
    }
    /** Le percolateur : une cloche de cuivre, un aigle qui a connu mieux, et deux robinets. */
    private void percolateur(int x) {
        int y = SOL - 48;
        r(x + 18, y - 4, 6, 6, "#120a06"); r(x + 12, y - 3, 18, 2, "#e8bc58"); r(x + 19, y - 4, 4, 5, "#f0cc78"); r(x + 14, y - 5, 4, 2, "#e8bc58"); r(x + 24, y - 5, 4, 2, "#e8bc58");
        for (int k = 0; k < 10; k++) { int l = (int) Math.round(38 * Math.sqrt(1 - Math.pow((9 - k) / 10.0, 2))) + 4; r(x + 21 - l / 2 - 1, y + 2 + k, l + 2, 1, "#120a06"); r(x + 21 - l / 2, y + 2 + k, l, 1, "#c87840"); r(x + 21 - l / 2 + l / 6, y + 2 + k, l / 4, 1, "#f8c898"); r(x + 21 + l / 4, y + 2 + k, l / 4, 1, "#884820"); }
        r(x, y + 12, 43, 28, "#120a06"); r(x + 1, y + 13, 41, 26, "#c87840"); r(x + 6, y + 13, 9, 26, "#f0b078"); r(x + 8, y + 13, 3, 26, "#ffdcb8"); r(x + 31, y + 13, 11, 26, "#884820");
        r(x - 1, y + 14, 45, 3, "#e8bc58"); r(x - 1, y + 16, 45, 1, "#8a6424"); r(x - 1, y + 35, 45, 3, "#e8bc58"); r(x - 1, y + 37, 45, 1, "#8a6424");
        r(x + 17, y + 19, 11, 11, "#120a06"); r(x + 18, y + 20, 9, 9, "#f4ece0");  // le manomètre
        for (int k : new int[] { 5, 33 }) { r(x + k, y + 30, 6, 4, "#120a06"); r(x + k + 1, y + 31, 4, 6, "#a0a8b0"); r(x + k + 1, y + 28, 4, 3, "#2a1810"); }
        r(x - 3, y + 40, 49, 8, "#120a06"); r(x - 2, y + 41, 47, 6, "#6a4020"); r(x - 2, y + 41, 47, 1, "#a66a3c");
        for (int k : new int[] { 4, 32 }) { r(x + k, y + 37, 8, 5, "#120a06"); r(x + k + 1, y + 37, 6, 4, "#f4ece0"); r(x + k + 1, y + 37, 6, 1, "#3a2014"); }
    }

    /* ---------- Ce qui bouge ---------- */
    /** Le feu sous le tambour, et les grains qui y tournent. */
    private void feu(int x) {
        int y = SOL - 52;
        for (int k = 0; k < 9; k++) { double h = (depuis("torrefacteur") < 1.6 ? 2 : 0) + 3 + 2.5 * Math.sin(t * 9 + k * 2.1) + 1.5 * Math.sin(t * 14 + k); r(x + 15 + k * 4, y + 50 - h, 3, h, "#e85a1c"); if (h > 3) r(x + 16 + k * 4, y + 50 - h + 2, 1, h - 2, "#ffd060"); }
        halo(x + 32, y + 46, 30, new Color(255, 120, 40, 70));
        for (int k = 0; k < 9; k++) { double a = t * 1.8 + k * 0.7; r(x + 32.5 + Math.cos(a) * 3.6, y + 21.5 + Math.sin(a) * 3.6, 2, 2, GRAINS[k % 4]); }
    }
    /** L'aiguille du manomètre, toujours un peu dans le rouge. */
    private void aiguille(int x) {
        double a = -0.6 + Math.sin(t * 1.3) * 0.5 + Math.sin(t * 23) * 0.12 + (mouture >= 0 || depuis("percolateur") < 1.5 ? 0.9 : 0);
        for (int k = 0; k < 4; k++) r(x + 22 + Math.sin(a) * k, SOL - 24 - Math.cos(a) * k, 1, 1, "#c03828");
    }
    private void bol(int x) { r(x, SOL - 7, 17, 7, "#120a06"); r(x + 1, SOL - 6, 15, 5, "#8a9098"); r(x + 1, SOL - 6, 15, 1, "#c8ced6"); for (int k = 0; k < 13; k++) r(x + 2 + k, SOL - 7 - (k > 3 && k < 9 ? 1 : 0), 1, 1, GRAINS[k * 5 % 4]); }
    private static final String[] CHAT = {
        "..k...k...................", ".kok.kok..................", ".kokkkok....kkkkkkk.......", ".koooook..kkoooooookk.....", "koooooookkooOoooOooookk...", "kokkokkookoOoooOoooOoook..",
        "koooooookooOoooOoooOooook.", "kowwpwwooooooooooooooooook", ".kowwwookoooooooooooooooOk", "..kkkkkwwwooooooooooooooOk", "....kwwwwwkkkkkkkkkkkkkkk." };
    /** Le chat de la maison dort sur les sacs. Il a tout vu. */
    private void chat(int x) {
        int y = SOL - 25, souffle = Math.sin(t * 1.7) > 0 ? 1 : 0;
        for (int j = 0; j < CHAT.length; j++) for (int i = 0; i < 26; i++) {
            char q = CHAT[j].charAt(i);
            if (q != '.') r(x + i, y + j - (i > 9 && j < 5 ? souffle : 0), 1, q != 'k' && i > 9 && j == 4 ? 2 : 1, q == 'k' ? "#1c1210" : q == 'o' ? "#d08838" : q == 'O' ? "#9c5c20" : q == 'w' ? "#f4e8d4" : "#d87878");
        }
        if (mouture >= 0 || t % 13 > 11 || depuis("chat") < 3) { r(x + 2, y + 5, 2, 1, "#c8f060"); r(x + 6, y + 5, 2, 1, "#c8f060"); }   // il ouvre un œil quand ça moud
        if (t % 7 < 0.3) { r(x + 6, y, 1, 1, "#4c2e1a"); r(x + 7, y + 1, 2, 1, "#1c1210"); }                    // une oreille remue
        double q = Math.sin(t * 0.9) > 0.7 ? Math.sin(t * 8) * 2 : 0;   // la queue, qui pend et bat de temps en temps
        for (int k = 0; k < 11; k++) { double dx = q * k / 11; r(x + 24 + dx, y + 8 + k, 4, 1, "#1c1210"); r(x + 25 + dx, y + 8 + k, 2, 1, k % 4 == 2 ? "#9c5c20" : "#d08838"); }
    }
    private void lampes() {
        for (int s : new int[] { -1, 1 }) {
            double x = CX + s * 42 + Math.round(Math.sin(t * 0.9 + s) * 1.2 + (depuis("lampe" + s) < 2.5 ? Math.sin(depuis("lampe" + s) * 7) * 5 * (1 - depuis("lampe" + s) / 2.5) : 0));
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
        if (Math.random() < 5 * dt) { Poussiere p = jeter(341 + Monde.hasard(-3, 3), SOL - 50, "#f4ece0", Monde.hasard(-6, 6), -14, 1.4); p.taille = 3; p.voile = 0.28; }   // le percolateur soupire
        for (int x : new int[] { 334, 362 }) if (Math.random() < 1.6 * dt) { Poussiere p = jeter(x, SOL - 13, "#5a3018", 0, 20, 0.16); p.taille = 1; }   // et goutte dans les tasses
        if (Math.random() < (mouture >= 0 ? 16 : 5) * dt) { Poussiere p = jeter(84, SOL - 25, GRAINS[(int) (Math.random() * 4)], Monde.hasard(4, 12), 0, 0.52); p.poids = 150; }   // les grains grillés tombent du bec
        if (Math.random() < 3 * dt) { Poussiere p = jeter(38 + Monde.hasard(-12, 12), SOL - 52, GRAINS[(int) (Math.random() * 4)], Monde.hasard(-6, 6), -28, 0.4); p.poids = 140; }   // et sautent dans la trémie
        if (mouture < 0 && depuis("moulin") < 0.55) angle += 12 * dt;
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
        vieillir(dt);
    }
    private void dessiner() {
        double e = elan(), tiroir = entre(mouture, 3.4, 4.2);
        boolean sorti = mouture > OUVERTURE;
        g.drawImage(fond, 0, 0, null);
        feu(8);
        aiguille(326);
        bol(82);
        chat(402);
        lampes();
        sac(CX - 74);
        if (tiroir == 0) marchand(CX + 62);
        tasse(CX + 25);
        if (tiroir > 0) { voile(0, 0, L, H, new Color(8, 4, 2, (int) (153 * tiroir))); rayons(sorti ? 36 : SOL - 12, sorti ? 1 : tiroir * 0.5); marchand(CX + 62); }   // (lui reste bien visible)
        // Pendant la mouture, la lueur passe par toutes les couleurs : la vraie n'apparaît qu'à l'ouverture du tiroir
        String lueur = mouture < 0.8 ? null : mouture < 3.4 ? Rarete.values()[3 + (int) (mouture * 9) % 3].couleur : objet.rarete().couleur;
        moulin(CX + (e > 0.1 ? (int) Math.round(Monde.hasard(-1.2, 1.2) * e) : 0), tiroir, lueur);
        if (sorti) sortie();
        dessinerPoussieres();
    }
}
