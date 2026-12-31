package jeu.boutique;

import java.awt.*;
import java.awt.image.BufferedImage;
import java.util.*;
import java.util.List;
import jeu.base.Confort;
import jeu.base.Monde;
import jeu.base.Son;

/** L'arrière-boutique de Monsieur Andrée, dessinée en petits pixels : le comptoir, la caisse douteuse, et tout ce qu'il n'arrive pas à vendre. */
public final class SceneCaisse extends SceneAndree {
    public static final int H = 82;
    private static final int SOL = 64, BOITE = CX - 30, LUI = CX + 34;
    private static final String NOIR = "#120c0a";

    private final BufferedImage image = new BufferedImage(L, H, BufferedImage.TYPE_INT_RGB), fond = new BufferedImage(L, H, BufferedImage.TYPE_INT_RGB);

    public SceneCaisse() { g = fond.createGraphics(); preparerFond(); g.dispose(); }

    /* ---------- Ce qui se passe tout seul, de temps en temps ---------- */
    private enum Frisson { TREMBLE, GROGNE, REGARDE }
    private Frisson frisson;
    private double ageFrisson, prochainFrisson = Monde.hasard(3, 6), dernierCri = -99, secousse = -1, gresille = -1, prochainGresille = Monde.hasard(5, 9), ombre = -1, prochaineOmbre = Monde.hasard(10, 18), touche = -1, prochaineTouche = Monde.hasard(4, 8);
    private int laquelle;
    private double sourisX, sourisVers, arret, prochaineSouris = Monde.hasard(7, 14), halte;   // sourisVers : 0 quand elle n'est pas là
    private boolean peur;

    /** On achète : il secoue la caisse. */
    public void secouer() { secousse = 0; noir = false; frisson = null; if (sourisVers != 0) peur = true; }

    private static final int[] GAMME = { 0, 2, 4, 5, 7, 9, 11 };
    private static final String[] RABAIS = { "90", "95", "99", "50" };
    private int coups, rabais;
    private final boolean[] eteintes = new boolean[2];

    @Override public List<Chose> choses() {
        List<Chose> l = new ArrayList<>();
        l.add(new Chose("stock", 0, 2, 84, 62, q -> { bruit("coupBloque", 1, 0.3); eclats(q * 84, 34, 8, "#8a7a60", "#5e442a"); }));
        l.add(new Chose("affiche", 91, 3, 26, 32, q -> bruit("caisse-tick", 0.7, 0.5)));
        l.add(new Chose("fenetre", 124, 4, 42, 31, q -> { if (ombre < 0 || ombre > 4) ombre = 0.9; bruit("grognement", 1, 0.25); }));
        l.add(new Chose("araignee", L - 15, 0, 14, 40, q -> { }));
        l.add(new Chose("ampoule", CX - 4, 4, 16, 16, q -> bruit("bouton", 1, 0.7)));
        l.add(new Chose("piano", 350, SOL - 53, 88, 52, q -> { rabais = (rabais + 1) % RABAIS.length; bruit("caisse-tick", 1.3, 0.6); }));
        l.add(new Chose("clavier", 351, SOL - 21, 86, 11, q -> {
            laquelle = Math.min(20, (int) (q * 21.5)); touche = 0;
            if (laquelle == 5 || laquelle == 13 || laquelle == 14) { bruit("coupBloque", 1.4, 0.25); return; }   // (celles qui manquent)
            bruit("piano", Math.pow(2, (GAMME[laquelle % 7] + 12 * (laquelle / 7 - 1)) / 12.0), 0.9);
            note(353 + laquelle * 4, SOL - 24);
        }));
        for (int k = 0; k < 2; k++) { int n = k; l.add(new Chose("bougie" + k, 364 + k * 52, SOL - 50, 9, 18, q -> { eteintes[n] = !eteintes[n]; bruit("pschitt", 1.5, 0.15); })); }
        l.add(new Chose("crane", 364, SOL - 63, 13, 11, q -> { for (int k = 0; k < 3; k++) bruit("caisse-tick", 0.8 + k * 0.2, 0.4); }));
        l.add(new Chose("gramophone", 297, SOL - 48, 38, 48, q -> {   // il a gardé un disque de la Diva
            Son.Voix v = Son.effet("chant"); if (v != null) { v.force(0.35); v.arreter(1.8); }
            for (int k = 0; k < 7; k++) note(294 + Monde.hasard(-8, 14), SOL - 46 + Monde.hasard(-4, 6));
        }));
        l.add(new Chose("bocal", 86, SOL - 31, 22, 31, q -> bruit("eclatement", 1.3, 0.2)));
        l.add(new Chose("enregistreuse", 111, SOL - 34, 50, 34, q -> bruit("pose", 1.2, 0.8)));
        l.add(new Chose("", LUI - 19, SOL - 52, 38, 52, null));
        l.add(new Chose("caisse", BOITE - 31, SOL - 37, 62, 41, q -> {
            if (secousse >= 0) return;
            coups++; ageFrisson = 0; prochainFrisson = Monde.hasard(5, 11);
            frisson = coups % 3 == 0 ? Frisson.GROGNE : coups % 3 == 1 ? Frisson.TREMBLE : Frisson.REGARDE;
            if (frisson == Frisson.GROGNE) { dernierCri = t; bruit("grognement", 1, 0.4); } else bruit("coupBloque", 0.9, 0.3);
            if (sourisVers != 0 && Math.abs(sourisX - BOITE) < 70) peur = true;
        }));
        if (sourisVers != 0 && sourisX > 8 && sourisX < L - 8) l.add(new Chose("souris", (int) sourisX - 11, SOL - 6, 22, 12, q -> { peur = true; bruit("couinement", 2, 0.2); }));
        return l;
    }
    /** On a éteint l'ampoule : il la rallume au bout d'un moment, ou dès qu'on achète. */
    private boolean noir;
    @Override void toucher(Chose c, double ou) { super.toucher(c, ou); if (c.nom().equals("ampoule")) noir = !noir; }

    private void avancer(double dt) {
        t += dt;
        if (noir && depuis("ampoule") > 7) { noir = false; bruit("bouton", 1, 0.7); }
        if (secousse >= 0 && (secousse += dt) > 0.9) secousse = -1;
        if (frisson != null) { if ((ageFrisson += dt) > (frisson == Frisson.REGARDE ? 2.6 : 0.9)) frisson = null; }
        else if (secousse < 0 && (prochainFrisson -= dt) < 0) {
            prochainFrisson = Monde.hasard(5, 11);
            ageFrisson = 0;
            frisson = Frisson.values()[(int) (Math.random() * 3)];
            if (frisson == Frisson.GROGNE && t - dernierCri < 25) frisson = Frisson.REGARDE;    // (rare, sinon ça lasse)
            if (frisson == Frisson.GROGNE) { dernierCri = t; Son.Voix v = Son.effet("grognement"); if (v != null) v.force(0.12); }
            if (frisson != Frisson.REGARDE && sourisVers != 0 && Math.abs(sourisX - BOITE) < 70) peur = true;
        }
        if (gresille >= 0) { if ((gresille += dt) > 0.5) gresille = -1; } else if ((prochainGresille -= dt) < 0) { gresille = 0; prochainGresille = Monde.hasard(6, 14); }
        if (ombre >= 0) { if ((ombre += dt) > 6) ombre = -1; } else if ((prochaineOmbre -= dt) < 0) { ombre = 0; prochaineOmbre = Monde.hasard(18, 34); }
        if (touche >= 0) { if ((touche += dt) > 0.35) touche = -1; } else if ((prochaineTouche -= dt) < 0) { touche = 0; laquelle = (int) (Math.random() * 20); prochaineTouche = Math.random() < 0.5 ? 0.25 : Monde.hasard(5, 10); note(356 + laquelle * 4, SOL - 20); }
        trotter(dt);
        if (Math.random() < 0.7 * dt) note(294, SOL - 46);                                                                       // le gramophone
        if (Math.random() < 5 * dt) { Poussiere p = jeter(CX + Monde.hasard(-60, 60), Monde.hasard(10, 40), "#ffe8b0", Monde.hasard(-3, 3), 3, 3); p.taille = 1; p.voile = 0.5; }   // la poussière sous l'ampoule
        vieillir(dt);
    }
    private void note(double x, double y) { Poussiere p = jeter(x, y, Math.random() < 0.5 ? "#f0c868" : "#e8e0d0", Monde.hasard(-7, 3), -11, 1.8); p.taille = 2; p.voile = 0.9; p.note = true; }
    /** La souris de la maison traverse le comptoir : elle file, s'arrête pour renifler, et détale si la caisse bouge. */
    private void trotter(double dt) {
        if (sourisVers == 0) {
            if ((prochaineSouris -= dt) > 0) return;
            sourisVers = Math.random() < 0.5 ? 1 : -1;
            sourisX = sourisVers > 0 ? -14 : L + 14;
            halte = Monde.hasard(90, L - 90); arret = 0; peur = false;
            return;
        }
        if (peur) { peur = false; arret = 0; halte = -999; if (Math.random() < 0.6) sourisVers = -sourisVers; }
        if (arret > 0) { if ((arret -= dt) <= 0) halte = Math.random() < 0.5 ? sourisX + sourisVers * Monde.hasard(50, 130) : -999; return; }
        double avant = sourisX;
        sourisX += sourisVers * (halte == -999 ? 130 : 85) * dt;
        if ((avant - halte) * (sourisX - halte) <= 0) arret = Monde.hasard(0.9, 2);
        if (sourisX < -16 || sourisX > L + 16) { sourisVers = 0; prochaineSouris = Monde.hasard(16, 34); }
    }

    public BufferedImage image(double dt, boolean parle) {
        avancer(dt);
        g = image.createGraphics();
        g.drawImage(fond, 0, 0, null);
        fenetre();
        affiche(92, 4);
        dessusDuPiano(352);
        araignee();
        lampe(noir ? 0 : gresille < 0 || Confort.reduit ? 1 : Math.sin(gresille * 60) > 0 || gresille > 0.35 && gresille < 0.42 ? 0.25 : 1);
        tiroirCaisse(112);
        bocal(87);
        gramophone(298);
        boolean grogne = frisson == Frisson.GROGNE, remue = frisson == Frisson.TREMBLE || grogne;
        double force = secousse >= 0 ? 3 * (1 - secousse / 0.9) : remue ? 1.5 * Math.sin(Math.PI * ageFrisson / 0.9) : 0;
        int dx = (int) Math.round(Confort.doux(force * Math.sin(t * 55)));
        double ouvre = secousse >= 0 ? 0.4 + 0.6 * Math.abs(Math.sin(secousse * 16)) : remue ? 0.35 * Math.abs(Math.sin(ageFrisson * 12)) : 0;
        boolean souris = sourisVers != 0 && Math.abs(sourisX - BOITE) < 95;
        double oeil = frisson == Frisson.REGARDE ? Math.min(entre(ageFrisson, 0, 0.25), 1 - entre(ageFrisson, 2.3, 2.6)) * (Math.abs(ageFrisson - 1.4) < 0.08 ? 0 : 1) : noir ? t % 2.3 < 0.12 ? 0 : 1 : souris ? 0.7 : 0;
        marchand(parle, dx);
        caisse(BOITE + dx, SOL + 3, ouvre, oeil, souris ? sourisX < BOITE - 14 ? -1 : 1 : (int) Math.round(Math.sin(ageFrisson * 4)));
        if (secousse >= 0) for (int s : new int[] { BOITE + 24 + dx }) main(s, SOL - 26);
        if (sourisVers != 0) souris((int) Math.round(sourisX), SOL + 4);
        for (Poussiere p : poussieres) if (p.note) { Color c = clair(p.couleur, p.voile * (1 - p.age / p.vie)); voile(p.x, p.y, 2, 2, c); voile(p.x + 2, p.y - 4, 1, 5, c); voile(p.x + 3, p.y - 4, 1, 2, c); } else voile(p.x, p.y, p.taille, p.taille, clair(p.couleur, p.voile * Math.sin(Math.PI * p.age / p.vie)));
        if (noir) {                                // dans le noir, il ne reste que ce qui luit
            voile(0, 0, L, H, new Color(4, 5, 12, 165));
            oeil(BOITE + dx - 18, SOL + 3 - 17, oeil, (int) Math.round(Math.sin(t * 1.5)));
            halo(97, SOL - 13, 26, new Color(110, 230, 120, 90));
            for (int k = 0; k < 2; k++) if (!eteintes[k]) { halo(368.5 + k * 52, SOL - 46, 24, new Color(255, 180, 80, 110)); r(368 + k * 52, SOL - 47, 1, 3, "#fff0b0"); }
        }
        if (depuis("stock") < 1.2) for (int k = 0; k < 2; k++) if (depuis("stock") % 0.6 > 0.08) r(52 + k * 7, SOL - 25, 3, 2, "#e8d84a");   // tiens, c'est habité
        g.dispose();
        return image;
    }

    private static final String[] SOURIS = { ".......kk....", "......kPgk...", "..kkkkkggggk.", ".kggggggkggpk", ".kgggggggggk.", "..kkkkkkkkk.." };
    private void souris(int x, int bas) {
        boolean court = arret <= 0;
        int saut = court && (int) (t * 16) % 2 == 0 ? 1 : 0, nez = !court && (int) (t * 7) % 2 == 0 ? 1 : 0;
        for (int j = 0; j < SOURIS.length; j++) for (int i = 0; i < 13; i++) {
            char c = SOURIS[j].charAt(sourisVers > 0 ? i : 12 - i);
            if (c != '.') r(x - 6 + i, bas - 7 + j - saut - (nez > 0 && (sourisVers > 0 ? i : 12 - i) > 7 ? 1 : 0), 1, 1, c == 'k' ? "#1a1614" : c == 'g' ? "#9a9088" : "#e8a0a0");
        }
        for (int k = 0; k < 7; k++) r(x - sourisVers * (6 + k), bas - 3 - saut - Math.round(Math.sin(k * 0.8 + t * (court ? 20 : 4)) * 1.2), 1, 1, "#c88888");   // la queue
        if (court) { r(x - 3 + saut * 2, bas - 1, 2, 1, "#e8a0a0"); r(x + 3 - saut * 2, bas - 1, 2, 1, "#e8a0a0"); } else { r(x - 3, bas - 1, 2, 1, "#e8a0a0"); r(x + 2, bas - 1, 2, 1, "#e8a0a0"); }
    }
    /** Une fenêtre condamnée : la nuit passe entre les planches, et quelqu'un passe dans la nuit. */
    private void fenetre() {
        r(126, 5, 38, 29, NOIR); r(128, 7, 34, 25, "#1c3458"); r(144, 7, 2, 25, NOIR); r(134, 10, 5, 5, "#c8d4e0"); r(136, 10, 3, 3, "#1c3458");
        if (ombre >= 0) {
            Shape avant = g.getClip();
            g.clipRect(128, 7, 34, 25);
            int x = (int) Math.round(120 + ombre * 8), y = 12 + (Math.sin(ombre * 5) > 0 ? 1 : 0);
            r(x, y, 8, 9, "#0a1420"); r(x - 3, y + 9, 13, 14, "#0a1420"); r(x + 9, y + 10, 8, 3, "#0a1420"); r(x + 5, y + 4, 1, 1, "#d84030");
            g.setClip(avant);
        }
        for (int k = 0; k < 3; k++) for (int i = 0; i < 42; i++) { int y = 8 + k * 9 + (k == 1 ? i / 11 : -i / 13 + 2); r(124 + i, y, 1, 6, NOIR); r(124 + i, y + 1, 1, 4, "#5a4228"); r(124 + i, y + 1, 1, 1, "#765a38"); }
    }
    private void dessusDuPiano(int x) {
        int y = SOL - 54, bal = (int) Math.round(Math.sin(t * 1.1) * 1.3 + (depuis("piano") < 1.5 ? Math.sin(depuis("piano") * 14) * 3 * (1 - depuis("piano") / 1.5) : 0)), dents = frisson == Frisson.GROGNE || secousse >= 0 || depuis("crane") < 0.8 ? (int) (t * 14) % 2 : 0;
        for (int k : new int[] { 14, 66 }) {                              // les bougies
            if (eteintes[k / 60]) { double f = t * 0.7 % 1; voile(x + k + 2 + Math.sin(t * 3) * 1.5, y + 9 - f * 10, 1, 3, new Color(200, 200, 200, (int) (90 * (1 - f)))); continue; }
            double h = 3 + Math.sin(t * 11 + k) * 0.8 + Math.sin(t * 17 + k) * 0.6;
            r(x + k + 1, y + 10 - h, 3, h, "#ff9a30"); r(x + k + 2, y + 10 - h + 1, 1, h, "#fff0b0"); halo(x + k + 2.5, y + 8, 13, new Color(255, 180, 80, 80));
        }
        if (touche >= 0 && laquelle != 5 && laquelle != 13 && laquelle != 14) r(x + laquelle * 4, y + 36, 3, 6, "#8c8474");   // une touche s'enfonce toute seule
        r(x + 43 + bal / 2, y + 2, 1, 4, "#c8c0a0"); r(x + 33 + bal, y + 5, 22, 13, NOIR); r(x + 34 + bal, y + 6, 20, 11, "#e8dcb0"); r(x + 34 + bal, y + 6, 20, 1, "#fff6d0");
        pixels("moins", x + 36 + bal, y + 9, "#b02818"); pixels(RABAIS[rabais].substring(0, 1), x + 40 + bal, y + 9, "#b02818"); pixels(RABAIS[rabais].substring(1), x + 44 + bal, y + 9, "#b02818"); pixels("pourcent", x + 48 + bal, y + 9, "#b02818");
        r(366, SOL - 61 - dents, 9, 8, NOIR); r(367, SOL - 60 - dents, 7, 7, "#a8a898"); r(368, SOL - 58 - dents, 2, 2, NOIR); r(371, SOL - 58 - dents, 2, 2, NOIR); r(369, SOL - 55 - dents, 3, 1, NOIR); if (dents > 0) r(367, SOL - 55, 7, 1, "#c8c8b8");   // un crâne, qui claque des dents
    }
    private void araignee() {
        double monte = entre(depuis("araignee"), 0, 0.4) * (1 - entre(depuis("araignee"), 2.5, 4));   // elle remonte si on la touche
        int y = 5 + (int) Math.round((5 + (0.5 + 0.5 * Math.sin(t * 0.45)) * 24) * (1 - monte)), x = L - 9;
        voile(x, 3, 1, y - 3, new Color(210, 210, 210, 90));
        r(x - 1, y, 3, 3, "#0a0808"); for (int k = 0; k < 2; k++) { int b = (int) (t * 5 + k) % 2; r(x - 3, y + k * 2 - b, 2, 1, "#0a0808"); r(x + 2, y + k * 2 - 1 + b, 2, 1, "#0a0808"); } r(x, y + 2, 1, 1, "#c03828");
    }

    /* ---------- Le décor fixe ---------- */
    /** Une caisse du stock : des planches, un cadre, et parfois un tampon. x : la gauche ; bas : le dessous. */
    private void stock(int x, int bas, int l, int h, int bois, String tampon) {
        String[][] tons = { { "#4a3420", "#5e442a", "#33220f" }, { "#3e3026", "#504034", "#291d16" }, { "#4c3a1c", "#665028", "#33260f" } };
        String[] c = tons[bois];
        int y = bas - h;
        r(x, y, l, h, NOIR); r(x + 1, y + 1, l - 2, h - 2, c[0]);
        for (int k = y + 5; k < bas - 2; k += 5) { r(x + 1, k, l - 2, 1, c[2]); r(x + 4 + k * 7 % Math.max(1, l - 12), k - 2, 5, 1, c[2]); }
        r(x + 1, y + 1, l - 2, 1, c[1]);
        for (int s : new int[] { x + 1, x + l - 5 }) { r(s, y + 1, 4, h - 2, c[1]); r(s + 3, y + 1, 1, h - 2, c[2]); r(s + 1, y + 3, 1, 1, "#9a9890"); r(s + 1, bas - 4, 1, 1, "#9a9890"); }
        pixels(tampon, x + l / 2 - 3, y + h / 2 - 3, "#1e140c");
    }
    private static final Map<String, String[]> TAMPONS = Map.of(
        "crane", new String[] { ".#####.", "#######", "#..#..#", "#..#..#", "###.###", ".#####.", ".#.#.#." },
        "point", new String[] { ".####..", "##..##.", "....##.", "...##..", "..##...", ".......", "..##..." },
        "haut", new String[] { "...#...", "..###..", ".#####.", "...#...", "...#...", ".......", ".#####." },
        "moins", new String[] { "...", "...", "###", "...", "..." }, "pourcent", new String[] { "#..#", "..#.", ".#..", "#...", "#..#" },
        "9", new String[] { "###", "#.#", "###", "..#", "###" }, "0", new String[] { "###", "#.#", "#.#", "#.#", "###" }, "5", new String[] { "###", "#..", "###", "..#", "###" });
    private void pixels(String nom, int x, int y, String c) {
        String[] d = TAMPONS.get(nom);
        if (d != null) for (int j = 0; j < d.length; j++) for (int i = 0; i < d[j].length(); i++) if (d[j].charAt(i) == '#') r(x + i, y + j, 1, 1, c);
    }
    /** Le piano invendu : droit, poussiéreux, avec des touches en moins et une étiquette qui n'aide pas. */
    private void piano(int x) {
        int y = SOL - 54;
        r(x, y, 84, 56, NOIR); r(x + 1, y + 1, 82, 54, "#3a1c18"); r(x - 2, y, 88, 4, NOIR); r(x - 1, y + 1, 86, 2, "#6a3428"); r(x - 1, y + 1, 86, 1, "#8a4a38");
        for (int k = 0; k < 2; k++) { r(x + 6 + k * 38, y + 8, 34, 18, "#2a120f"); r(x + 7 + k * 38, y + 9, 32, 16, "#48241d"); r(x + 7 + k * 38, y + 9, 32, 1, "#5e3026"); }
        for (int k : new int[] { 14, 66 }) { r(x + k, y + 18, 5, 2, "#b08838"); r(x + k + 1, y + 11, 3, 7, "#d8d0b8"); r(x + k + 2, y + 10, 1, 1, NOIR); }   // les bougeoirs
        r(x - 4, y + 32, 92, 12, NOIR); r(x - 3, y + 33, 90, 3, "#6a3428"); r(x - 3, y + 33, 90, 1, "#8a4a38"); r(x - 1, y + 36, 86, 6, "#d8d0bc");
        for (int k = 0; k < 21; k++) { r(x - 1 + k * 4, y + 36, 1, 6, "#8c8474"); if (k % 7 != 2 && k % 7 != 6) r(x + 2 + k * 4, y + 36, 2, 4, "#1a1412"); }
        for (int k : new int[] { 5, 13, 14 }) r(x + k * 4, y + 36, 3, 6, "#1a0e0c");   // celles qui manquent
        r(x + 4, y + 47, 76, 8, "#2a120f"); r(x + 5, y + 48, 74, 1, "#48241d");
        voile(x, y, 84, 1, new Color(210, 205, 190, 60));
    }
    /** Un avis de recherche : une ombre, un prix, et rien d'autre. */
    private void affiche(int x, int y) {
        r(x, y, 24, 30, NOIR); r(x + 1, y + 1, 22, 28, "#c8b484"); r(x + 1, y + 1, 22, 1, "#e8d8a8"); r(x + 18, y + 24, 5, 5, "#a08c60");
        r(x + 4, y + 3, 16, 2, "#7a2418"); r(x + 5, y + 7, 14, 13, "#8c7a50"); r(x + 9, y + 8, 6, 6, "#1e1610"); r(x + 6, y + 15, 12, 5, "#1e1610"); r(x + 7, y + 10, 10, 1, "#1e1610");   // un chapeau, des épaules
        r(x + 4, y + 23, 12, 2, "#3a2a1a"); r(x + 6, y + 26, 8, 1, "#7a6640"); r(x + 11, y, 2, 2, "#c03028");
        if (depuis("affiche") < 1.6) { r(x + 10, y + 11, 2, 1, "#fdfdfd"); if (depuis("affiche") < 0.8 || depuis("affiche") > 1.1) r(x + 13, y + 11, 2, 1, "#fdfdfd"); }   // l'ombre fait un clin d'œil
        if (Math.sin(t * 0.7) > 0.3) { int k = Math.sin(t * 6) > 0 ? 6 : 5; r(x + 24 - k, y + 30 - k, k, k, "#262625"); r(x + 23 - k, y + 29 - k, k - 1, k - 1, "#e8d8a8"); }   // le coin se soulève
    }
    /** La caisse enregistreuse, en laiton fatigué. */
    private void tiroirCaisse(int x) {
        int y = SOL - 33;
        r(x + 9, y, 24, 10, NOIR); r(x + 10, y + 1, 22, 8, "#1c2620"); r(x + 9, y, 24, 1, "#d8b050");
        boolean encaisse = secousse >= 0 || depuis("enregistreuse") < 0.7;
        for (int k = 0; k < 3; k++) { int n = (int) (t * (encaisse ? 25 : 0.4) + k * 2) % 4; r(x + 13 + k * 6, y + 3, 4, 4, "#c8e0b0"); if (n > 0) r(x + 13 + k * 6 + (n == 2 ? 1 : 0), y + 3 + n, n == 2 ? 3 : 2, 1, "#1c2620"); }
        for (int k = 0; k < 14; k++) { int l = 28 + k; r(x + 21 - l / 2, y + 9 + k, l, 1, NOIR); r(x + 22 - l / 2, y + 9 + k, l - 2, 1, k < 2 ? "#f0cc78" : "#a87c30"); r(x + 22 - l / 2 + l - 6, y + 9 + k, 4, 1, "#765418"); }
        for (int j = 0; j < 3; j++) for (int i = 0; i < 6; i++) { r(x + 7 - j + i * 5, y + 12 + j * 4, 3, 3, NOIR); r(x + 7 - j + i * 5, y + 12 + j * 4, 2, 2, (i + j) % 5 == 0 ? "#d04838" : "#f0e8d4"); }
        r(x - 1, y + 22, 45, 11, NOIR); r(x, y + 23, 43, 9, "#5c3a20"); r(x, y + 23, 43, 1, "#8a5c34"); int sort = encaisse ? 3 : 0; if (sort > 0) { r(x + 3, y + 25, 37, 9, NOIR); r(x + 4, y + 26, 35, 7, "#7a5030"); r(x + 6, y + 26, 31, 2, "#f0e8c8"); }
        r(x + 17, y + 26 + sort, 9, 3, "#e8bc58"); r(x + 17, y + 26 + sort, 9, 1, "#fff0b8");
        int m = encaisse ? 7 : 0; r(x + 43, y + 10, 5, 3, NOIR); r(x + 46, y + 3 + m, 3, 9 - m, "#8a9098"); r(x + 45, y + m, 5, 5, NOIR); r(x + 46, y + 1 + m, 3, 3, "#c03828");   // la manivelle
    }
    /** Un bocal qui luit : quelque chose flotte dedans, et regarde. */
    private void bocal(int x) {
        int y = SOL - 27, o = (int) Math.round(Math.sin(t * 1.3) * 2), vers = depuis("bocal") < 1.2 ? (int) Math.round(Math.sin(t * 24) * 2) : sourisVers != 0 ? sourisX < x ? -1 : 1 : (int) Math.round(Math.sin(t * 0.6) * 1.4);
        halo(x + 10, y + 14, 26, new Color(110, 230, 120, 60));
        r(x + 1, y - 3, 18, 5, NOIR); r(x + 2, y - 2, 16, 3, "#8a8070"); r(x + 2, y - 2, 16, 1, "#c0b8a4");
        r(x, y + 2, 20, 25, NOIR); r(x + 1, y + 3, 18, 23, "#2c5a38"); r(x + 1, y + 6, 18, 20, "#4a9a52"); r(x + 1, y + 6, 18, 1, "#a0e890");
        r(x + 5, y + 11 + o, 10, 8, NOIR); r(x + 4, y + 12 + o, 12, 6, NOIR); r(x + 5, y + 12 + o, 10, 6, "#f4f0dc"); r(x + 6, y + 11 + o, 8, 8, "#f4f0dc"); r(x + 8 + vers, y + 13 + o, 4, 4, "#b03828"); r(x + 9 + vers, y + 14 + o, 2, 2, NOIR); if (t % 5.3 < 0.14) { r(x + 5, y + 12 + o, 10, 7, "#c88a78"); r(x + 5, y + 15 + o, 10, 1, "#7a3a30"); }   // (il cligne aussi)
        r(x + 9, y + 19 + o, 1, 4, "#c04840"); r(x + 11, y + 19 + o, 1, 3, "#c04840");
        for (int k = 0; k < 3; k++) r(x + 4 + k * 5, y + 24 - (t * (5 + k) * (depuis("bocal") < 1.2 ? 4 : 1) + k * 7) % 17, 1, 1, "#d0ffc0");
        voile(x + 2, y + 5, 2, 19, new Color(255, 255, 255, 90));
    }
    /** Le gramophone, dont le disque tourne dans le vide. */
    private void gramophone(int x) {
        r(x, SOL - 12, 34, 12, NOIR); r(x + 1, SOL - 11, 32, 10, "#6a3c20"); r(x + 1, SOL - 11, 32, 1, "#a06a3c"); r(x + 5, SOL - 8, 24, 5, "#4c2814"); r(x + 15, SOL - 7, 4, 3, "#e8bc58");
        r(x + 2, SOL - 15, 24, 3, NOIR); r(x + 3, SOL - 14, 22, 1, "#3a3a44"); r(x + 6 + (int) (Math.abs(t * (depuis("gramophone") < 1.8 ? 6 : 1.4) % 2 - 1) * 14), SOL - 14, 3, 1, "#8a8a9a"); r(x + 12, SOL - 14, 4, 1, "#c03828");
        for (int k = 0; k < 15; k++) { r(x + 27 - k / 5, SOL - 14 - k, 4, 1, NOIR); r(x + 28 - k / 5, SOL - 14 - k, 2, 1, "#d8a848"); }   // le bras
        for (int k = 0; k < 20; k++) { int l = 6 + k * k / 16, m = x + 25 - k * 2 / 3; r(m - l / 2 - 1, SOL - 28 - k, l + 2, 1, NOIR); r(m - l / 2, SOL - 28 - k, l, 1, k > 17 ? "#ffe8a0" : "#c89038"); r(m - l / 2 + 1, SOL - 28 - k, Math.max(1, l / 4), 1, "#f0c868"); r(m + l / 4, SOL - 28 - k, l / 4, 1, "#8a5c20"); }
    }
    private void preparerFond() {
        r(0, 0, L, SOL, "#16181a");                                     // le mur de briques, sale et mal éclairé
        for (int y = 0, k = 0; y < SOL; y += 7, k++) for (int x = k % 2 * 8 - 16; x < L; x += 16) {
            int h = Math.floorMod(x * 31 + k * 57, 11);
            r(x, y, 15, 6, h < 2 ? "#2c2a28" : h < 7 ? "#262625" : "#212223"); r(x, y, 15, 1, "#302e2b");
        }
        // Le stock, à gauche, empilé sans méthode
        stock(-8, SOL, 44, 30, 1, ""); stock(38, SOL, 46, 34, 2, "point"); stock(-2, SOL - 30, 36, 26, 0, "crane"); stock(42, SOL - 34, 34, 22, 1, "haut");
        // À droite : le piano dans son coin, et ce qu'on a posé dessus
        piano(352); stock(404, SOL - 54, 27, 9, 0, "");
        for (int k = 0; k < 9; k++) { voile(L - 1 - k * 3, k, 1, 9 - k, new Color(200, 200, 200, 60)); voile(L - 27 + k * 3, 9 - k, 3, 1, new Color(200, 200, 200, 45)); }   // une toile d'araignée
        for (int x = 0; x < 80; x += 4) voile(x, 0, 4, SOL, new Color(0, 0, 0, 80 - x));   // les bords se perdent dans l'ombre
        for (int x = 0; x < 80; x += 4) voile(L - 4 - x, 0, 4, SOL, new Color(0, 0, 0, 80 - x));
        // Le comptoir : une porte couchée sur des caisses
        r(0, SOL, L, H - SOL, "#33261c"); r(0, SOL, L, 4, "#7a5a3c"); r(0, SOL, L, 1, "#a07c54"); r(0, SOL + 4, L, 2, "#150d08");
        for (int x = 6; x < L; x += 64) { r(x, SOL + 8, 54, 12, "#1c130c"); r(x + 1, SOL + 9, 52, 11, "#3e2e22"); r(x + 1, SOL + 9, 52, 1, "#54402e"); }
        for (int k = 0; k < 22; k++) r((k * 97 + 31) % L, SOL + 1 + k % 3, 6 + k % 5, 1, k % 2 == 0 ? "#64482e" : "#8c6a48");
        r(CX + 124, SOL + 10, 7, 7, NOIR); r(CX + 125, SOL + 11, 5, 5, "#c8a040"); r(CX + 125, SOL + 11, 5, 1, "#f0d080");   // la poignée est restée
    }

    /* ---------- Ce qui bouge ---------- */
    /** L'ampoule nue, au bout de son fil. force : 1 allumée, 0 éteinte. */
    private void lampe(double force) {
        int x = CX + 4 + (int) Math.round(Math.sin(t * 0.8) * 1.5);
        r(CX + 4, 0, 1, 7, "#08080a"); r(x - 1, 6, 4, 4, "#3a3a3e"); r(x - 1, 6, 4, 1, "#6a6a70");
        r(x - 2, 10, 6, 6, force > 0.5 ? "#fff0b0" : "#8a7440"); r(x - 1, 16, 4, 1, force > 0.5 ? "#fff0b0" : "#8a7440"); r(x, 11, 2, 3, force > 0.5 ? "#ffffff" : "#c08a30");
        if (force <= 0) return;
        halo(x, 14, 26, new Color(255, 236, 170, (int) (120 * force)));
        halo(x, 40, 170, new Color(255, 196, 110, (int) (86 * force)));
    }
    private void marchand(boolean parle, int dx) {
        int y = SOL - 51 + (Math.sin(t * 1.6) > 0.4 ? 1 : 0);
        double tour = t % 11;   // il regarde autour de lui, et surveille tout ce qui remue
        int regard = secousse >= 0 || frisson != null ? -1 : sourisVers != 0 ? sourisX < LUI ? -1 : 1 : tour > 9.5 ? 1 : tour > 5 && tour < 6.6 ? -1 : 0;
        boolean surpris = frisson == Frisson.GROGNE || sourisVers != 0 && Math.abs(sourisX - LUI) < 40;
        andree(LUI, y, SOL - y - TETE.length + 1, t % 3.7 < 0.13, parle && (int) (t * 9) % 2 == 0, regard, surpris, secousse >= 0 ? 9 : 23, 23);
        if (secousse >= 0) avantBras(LUI - 17, SOL - 26, BOITE + 28 + dx, SOL - 27);
        else { avantBras(LUI - 17, SOL - 12, LUI - 13, SOL - 7); }
        avantBras(LUI + 13, SOL - 12, LUI + 9, SOL - 7);
        int tape = sourisVers == 0 && t % 6 > 4.4 && (int) (t * 7) % 2 == 0 ? 1 : 0;   // il pianote
        if (secousse < 0) main(LUI - 10, SOL - 4);
        main(LUI + 6, SOL - 4 - tape);
    }

    /** La caisse douteuse, avec sa tête de mort. cx : son milieu ; bas : le dessous ; ouverte : de combien le couvercle se soulève ; oeil : de fermé (0) à grand ouvert (1). */
    private void caisse(int cx, int bas, double ouverte, double oeil, int pupille) {
        int l = 58, h = 38, x = cx - l / 2, y = bas - h;
        voile(x - 3, bas - 1, l + 6, 2, new Color(0, 0, 0, 120));
        r(x, y, l, h, NOIR); r(x + 1, y + 1, l - 2, h - 2, "#8a5a2c");
        for (int k = 0; k < 4; k++) { int py = y + 9 + k * 7; r(x + 1, py, l - 2, 6, k % 2 == 0 ? "#94622f" : "#825328"); r(x + 1, py, l - 2, 1, "#b07a40"); r(x + 1, py + 6, l - 2, 1, "#2a160a"); r(x + 12 + k * 13 % 30, py + 3, 9, 1, "#6a421e"); }
        // Le couvercle, un peu de travers
        int leve = (int) Math.round(ouverte * 6);
        if (leve > 0) { r(x + 1, y + 5 - leve, l - 2, leve + 3, "#080404"); r(x + 3, y + 7 - leve / 2, l - 6, Math.max(1, leve / 2), "#c8e85a"); halo(cx, y + 4, 34, new Color(200, 232, 90, (int) (110 * ouverte))); y -= leve; }
        r(x - 2, y - 1, l + 4, 8, NOIR); r(x - 1, y, l + 2, 6, "#a87038"); r(x - 1, y, l + 2, 1, "#d49a58"); r(x - 1, y + 5, l + 2, 1, "#6a421e");
        y += leve;
        for (int s : new int[] { x + 1, x + l - 8 }) {                  // les ferrures
            r(s, y + 7, 7, h - 8, "#5c4426"); r(s, y + 7, 1, h - 8, "#8a6a3e"); r(s + 6, y + 7, 1, h - 8, "#33220f");
            for (int k : new int[] { 10, 22, 33 }) { r(s + 2, y + k, 2, 2, "#c8c0a8"); r(s + 3, y + k + 1, 1, 1, "#7a7464"); }
        }
        r(cx - 8, y + 11, 16, 18, NOIR); r(cx - 7, y + 12, 14, 16, "#c8a86a"); r(cx - 7, y + 12, 14, 1, "#ecd094");   // l'étiquette
        pixels("crane", cx - 3, y + 16, "#3a1810");
        oeil(x + 11, y + 21, oeil, pupille);
    }
    /** Quelqu'un regarde entre deux planches. */
    private void oeil(int ox, int oy, double ouvert, int pupille) {
        if (ouvert <= 0) return;
        int o = (int) Math.round(ouvert * 3);
        r(ox - 1, oy - o, 10, 2 * o + 1, "#0a0505");
        if (o > 0) { r(ox, oy - o + 1, 8, 2 * o - 1, "#e8d84a"); r(ox + 3 + pupille * 2, oy - o + 1, 2, 2 * o - 1, "#120808"); r(ox + 1, oy - o + 1, 1, 1, "#fffbc0"); }
    }
}
