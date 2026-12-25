package jeu.boxe;

import static jeu.base.Dessin.*;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.List;
import jeu.base.Dessin;
import jeu.base.Images;
import jeu.base.Monde;

/** Le ring, son public et ce qui vole au-dessus : partagé par le combat contre Gégé et la boxe à deux. */
public final class Ring {
    public static final double SOL = 334;
    private static final double HAUT = 222, BAS = 350;
    private static final String[] CORDES = { "#c83030", "#ece6da", "#2a4e9a" };
    private record Spectateur(double x, double y, double ech, BufferedImage bas, BufferedImage haut, double phase) { }
    private static final class Mot { String t, c; double x, y, taille, duree, age; }
    private static final class Eclat { double x, y, age; boolean gros; }

    private final List<Mot> mots = new ArrayList<>();
    private final List<Eclat> eclats = new ArrayList<>();
    private final List<Spectateur> foule = new ArrayList<>(), dos = new ArrayList<>();
    private double t, ferveur = 0.3;

    public Ring() {
        double[][] rangs = { { 1.35, 168 }, { 1.5, 184 }, { 1.65, 202 } };
        for (int i = 0; i < 3; i++) for (double x = -10 + i * 11; x < Monde.largeur + 20; x += 24 * rangs[i][0] * 0.62 + Math.random() * 6) {
            if (i == 2 && Math.abs(x - Monde.largeur / 2) < 30) continue;
            String gens = "campagne/foule/spectateur" + (1 + (int) (Math.random() * 14));
            foule.add(new Spectateur(x, rangs[i][1], rangs[i][0], Images.une(gens + "-bas"), Images.une(gens + "-haut"), Math.random() * 6));
        }
        for (double x = 10; x < Monde.largeur; x += 46 + Math.random() * 16) {
            BufferedImage q = Images.une("campagne/foule/dos" + (1 + (int) (Math.random() * 5)));
            dos.add(new Spectateur(x, 412, 2.25, q, q, Math.random() * 6));
        }
    }
    public void mot(String s, double x, double y, String c, double taille, double duree) {
        Mot q = new Mot();
        q.t = s; q.x = x; q.y = y; q.c = c; q.taille = taille; q.duree = duree;
        mots.add(q);
    }
    public void eclat(double x, double y, boolean gros) { Eclat e = new Eclat(); e.x = x; e.y = y; e.gros = gros; eclats.add(e); }
    /** Le public s'emballe (1 : il est debout). */
    public void chauffer(double n) { ferveur = Math.min(1, ferveur + n); }

    public void maj(double dt) {
        t += dt;
        ferveur = Math.max(0.25, ferveur - dt * 0.12);
        for (Mot q : mots) q.age += dt;
        mots.removeIf(q -> q.age >= q.duree);
        for (Eclat e : eclats) e.age += dt;
        eclats.removeIf(e -> e.age >= 0.3);
    }

    /* ---------- Dessin ---------- */
    public void derriere(Graphics2D g) { foule(g, foule); cordes(g, false); }
    public void devant(Graphics2D g) { cordes(g, true); foule(g, dos); }
    private void foule(Graphics2D g, List<Spectateur> gens) {
        for (Spectateur s : gens) {
            double saut = Math.max(0, Math.sin(t * (4 + ferveur * 6) + s.phase)) * (1 + ferveur * 4), l = Math.round(24 * s.ech);
            Dessin.image(g, ferveur > 0.45 && Math.sin(t * 3 + s.phase * 2) > 0.1 ? s.haut : s.bas, Math.round(s.x - l / 2), Math.round(s.y - l - saut), l, l);
        }
    }
    private static void cordes(Graphics2D g, boolean devant) {
        double x0 = Monde.largeur / 2 - 270, x1 = Monde.largeur / 2 + 270, base = devant ? BAS : HAUT;
        for (double x : new double[] { x0, x1 }) { rect(g, x - 4, base - 64, 8, 66, "#1a1a1e"); rect(g, x - 5, base - 66, 10, 8, devant ? "#c83030" : "#2a4e9a"); }
        for (int i = 0; i < 3; i++) {
            double y = base - 56 + i * 16;
            teinte(g, 0, 0.35); rect(g, x0, y + 3, x1 - x0, 3);
            rect(g, x0, y, x1 - x0, 3, CORDES[i]);
            if (devant) continue;
            trait(g, 3);   // celles de côté, en perspective
            ligne(g, x0, HAUT - 56 + i * 16, x0 - 14, BAS - 56 + i * 16);
            ligne(g, x1, HAUT - 56 + i * 16, x1 + 14, BAS - 56 + i * 16);
        }
    }
    public void eclats(Graphics2D g) {
        for (Eclat e : eclats) {
            double rayon = (e.gros ? 18 : 11) * (0.5 + e.age / 0.3);
            alpha(g, 1 - e.age / 0.3);
            for (int k = 0; k < 8; k++) pave(g, e.x + Math.cos(k * Math.PI / 4) * rayon - 2, e.y + Math.sin(k * Math.PI / 4) * rayon - 2, 4, 4, "#fff6c0");
        }
        alpha(g, 1);
    }
    /** Il voit des étoiles. */
    public void etoiles(Graphics2D g, double cx, double cy) {
        for (int k = 0; k < 4; k++) {
            double a = t * 5 + k * Math.PI / 2, x = cx + Math.cos(a) * 22, y = cy + Math.sin(a) * 6;
            pave(g, x - 1, y - 3, 2, 6, k % 2 == 1 ? "#ffd060" : "#ffffff");
            pave(g, x - 3, y - 1, 6, 2, k % 2 == 1 ? "#ffd060" : "#ffffff");
        }
    }
    public void mots(Graphics2D g) {
        for (Mot q : mots) { alpha(g, Math.min(1, (q.duree - q.age) / 0.25)); cerne(g, q.t, q.x, q.y - q.age * 30, q.taille, 4, q.c, 0); }
        alpha(g, 1);
    }
    /** La vie d'un boxeur : à droite, elle se vide vers le bord. */
    public static void jauge(Graphics2D g, double x, double l, double part, String c, String nom, boolean droite) {
        double y = 124, x0 = droite ? x + l * (1 - part) : x;
        teinte(g, 0, 0.6); rect(g, x - 2, y - 2, l + 4, 14);
        rect(g, x, y, l, 10, "#3a1010");
        rect(g, x0, y, l * part, 10, c);
        teinte(g, 0xffffff, 0.35); rect(g, x0, y, l * part, 2);
        cerne(g, nom, droite ? x + l : x, y - 6, 12, 3, "#ffffff", droite ? 1 : -1);
    }
}
