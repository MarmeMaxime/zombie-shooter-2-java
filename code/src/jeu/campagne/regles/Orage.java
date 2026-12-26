package jeu.campagne.regles;

import static jeu.base.Dessin.*;
import java.awt.Color;
import java.awt.GradientPaint;
import java.awt.Graphics2D;
import java.util.List;
import jeu.base.Confort;
import jeu.base.Donnees;
import jeu.base.Images;
import jeu.base.Monde;
import jeu.base.Son;
import jeu.campagne.Decors;
import jeu.monstres.Espece;
import jeu.monstres.Monstre;
import jeu.partie.Orateur;

/** « Averse » : sous la pluie, les mèches prennent l'eau et on ne voit plus le fond ; à l'éclaircie, tout explose en grand. */
public class Orage extends Regle {
    private static final double[][] FLAQUES = { { 0.22, 0.34, 46 }, { 0.41, 0.72, 60 }, { 0.58, 0.28, 38 }, { 0.7, 0.6, 54 }, { 0.86, 0.42, 42 }, { 0.33, 0.9, 40 }, { 0.92, 0.84, 50 } };
    private boolean averse, premiere = true;
    private double t, intensite, sol, eclair, prochainEclair = 1.5, tonnerre = -1, foudreX;
    private int changements;
    private Son.Voix pluie;

    private double reglage(String cle) { return d.mode(p.hardcore).nombre(cle); }
    @Override public void demarrer() { pluie = Son.boucle("pluie", 0); }
    @Override public void arreter() { if (pluie != null) pluie.arreter(0.8); pluie = null; }
    @Override public void terminer(boolean victoire) { arreter(); }
    @Override public double souffle() { return 1 - (1 - reglage("mouille")) * intensite; }
    @Override public String suffixe() { return averse ? " · 🌧 Averse" : " · ☀ Éclaircie"; }

    @Override public boolean maj(double dt) {
        t += dt;
        if (t >= (averse ? reglage("averse") : reglage("eclaircie") * (premiere ? reglage("premiere") : 1))) {
            t = 0;
            averse = !averse;
            if (averse) premiere = false;
            List<Donnees> r = d.de("repliques").liste(averse ? "averse" : "eclaircie");
            m.dire(Orateur.MIRA, r.get(changements++ / 2 % r.size()).texte());
        }
        intensite = averse ? Math.min(1, intensite + dt / 1.6) : Math.max(0, intensite - dt / 1.6);
        sol = Math.max(sol - dt / 20, intensite);
        if (pluie != null) pluie.force(0.08 + 0.92 * intensite);
        eclair = Math.max(0, eclair - dt / 0.45);
        if (intensite > 0.7 && (prochainEclair -= dt) <= 0) {
            double[] e = d.mode(p.hardcore).nombres("eclairs");
            prochainEclair = Monde.hasard(e[0], e[1]);
            eclair = 1;
            foudreX = Monde.largeur * Monde.hasard(0.45, 0.95);
            tonnerre = Monde.hasard(0.25, 0.65);
        }
        if (tonnerre >= 0 && (tonnerre -= dt) < 0) Son.effet("tonnerre");
        return false;
    }

    /* Une goutte, dessinée une fois à la taille de l'écran : des centaines de traits penchés coûtent bien plus cher que la même image. */
    private static java.awt.image.BufferedImage goutte;
    private static double taille;
    private static void preparer(double echelle) {
        if (goutte != null && echelle == taille) return;
        taille = echelle;
        goutte = Images.vide((int) Math.ceil(5 * echelle), (int) Math.ceil(14 * echelle));
        Graphics2D g = goutte.createGraphics();
        g.setRenderingHint(java.awt.RenderingHints.KEY_ANTIALIASING, java.awt.RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(java.awt.RenderingHints.KEY_STROKE_CONTROL, java.awt.RenderingHints.VALUE_STROKE_PURE);
        g.scale(echelle, echelle);
        couleur(g, "#b8c8d8"); trait(g, 1); ligne(g, 4, 1, 1, 13);
        g.dispose();
    }
    public static void gouttes(Graphics2D g, double l, double h, double t, int n) {
        preparer(Math.max(0.25, Math.abs(g.getTransform().getScaleX())));
        double large = goutte.getWidth() / taille, haut = goutte.getHeight() / taille;
        alpha(g, 0.55);
        for (int k = 0; k < Math.min(n, 220); k++) {
            double v = 480 + Decors.hasard(k + 0.5) * 240, y = (Decors.hasard(k) * (h + 40) + t * v) % (h + 40) - 20;
            double x = ((Decors.hasard(k * 3.1) * (l + 60) - t * v * 0.18) % (l + 60) + l + 60) % (l + 60) - 30;
            image(g, goutte, x - 4, y - 1, large, haut);
        }
        alpha(g, 1);
    }
    /** L'éclair lui-même, en haut de l'écran. */
    public static void foudre(Graphics2D g, double x) {
        double[] points = new double[14];
        points[0] = x;
        for (int k = 1; k <= 6; k++) { points[2 * k] = points[2 * k - 2] + (Decors.hasard(x + k) - 0.5) * 40; points[2 * k + 1] = k * 14; }
        couleur(g, "#f4f8ff"); trait(g, 2); ligne(g, points);
    }
    /** Le sol mouillé, et ses flaques qui font des ronds. */
    @Override public void dessinerSol(Graphics2D g) {
        if (sol <= 0.01) return;
        double l = Monde.largeur, haut = Monde.Y_MIN, place = Monde.Y_MAX - haut + 30;
        alpha(g, 0.18 * sol); rect(g, 0, 0, l, Monde.HAUTEUR, "#2a2018");
        for (int i = 0; i < FLAQUES.length; i++) {
            double x = FLAQUES[i][0] * l, y = haut + FLAQUES[i][1] * place, r = FLAQUES[i][2];
            alpha(g, 0.55 * sol);
            couleur(g, "#4a4636"); ovale(g, x, y, r * 0.5 + 3, r * 0.17 + 2);
            couleur(g, "#7c8a94"); ovale(g, x, y, r * 0.5, r * 0.17);
            couleur(g, "#c8d6de");
            if (intensite > 0.2) for (int k = 0; k < 2; k++) {
                double a = (p.temps * 1.3 + Decors.hasard(i * 7 + k)) % 1;
                alpha(g, intensite * 0.6 * (1 - a));
                contour(g, x + (Decors.hasard(i + k * 3) - 0.5) * r * 0.6, y, 2 + a * 9, 1 + a * 3, 1);
            }
        }
        alpha(g, 1);
    }
    @Override public void dessinerDessus(Graphics2D g) {
        double l = Monde.largeur, h = Monde.HAUTEUR, voile = intensite * (1 - eclair);
        if (sol > 0.05) for (Monstre z : p.monstres) if (z.espece == Espece.RAMPANT) {   // la boue sur les Rampants
            double cy = z.y + z.taille * 0.84;
            alpha(g, 0.9 * sol);
            couleur(g, "#5c4630"); ovale(g, z.cx(), cy, z.taille * 0.54, z.taille * 0.19);
            couleur(g, "#3a2b1c"); ovale(g, z.cx(), cy + 1, z.taille * 0.5, z.taille * 0.15);
            for (int k = 0; k < 3; k++) { double a = (p.temps * 2 + k / 3.0) % 1; alpha(g, 0.6 * sol * (1 - a)); rect(g, z.x + z.taille * (0.2 + 0.25 * k), z.y + z.taille * 0.82 - a * 8, 3, 3, "#6a5238"); }
        }
        alpha(g, 1);
        if (intensite > 0.01) {
            teinte(g, 0x121828, 0.32 * voile); rect(g, 0, 0, l, h);
            double x0 = l * reglage("debutVoile"), milieu = x0 + (l - x0) * 0.45, v = reglage("voile") * voile;   // le rideau de pluie
            Color rien = new Color(70, 82, 98, 0), moyen = new Color(70, 82, 98, (int) (255 * 0.75 * v)), plein = new Color(70, 82, 98, (int) (255 * v));
            g.setPaint(new GradientPaint((float) x0, 0, rien, (float) milieu, 0, moyen)); rect(g, x0, 0, milieu - x0, h);
            g.setPaint(new GradientPaint((float) milieu, 0, moyen, (float) l, 0, plein)); rect(g, milieu, 0, l - milieu, h);
            gouttes(g, l, h, p.temps, (int) Math.round(30 + 190 * intensite));
        }
        if (eclair <= 0) return;
        if (eclair > 0.55) foudre(g, foudreX);
        teinte(g, 0xEEF4FF, Confort.doux(0.45 * eclair * (eclair > 0.7 && eclair < 0.8 ? 0.4 : 1)));
        rect(g, 0, 0, l, h);
    }
}
