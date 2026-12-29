package jeu.campagne.regles;

import static jeu.base.Dessin.*;
import java.awt.Graphics2D;
import java.awt.Shape;
import java.awt.geom.*;
import java.util.ArrayList;
import java.util.List;
import jeu.base.Donnees;
import jeu.base.Monde;
import jeu.base.Son;
import jeu.campagne.Decors;
import jeu.commandes.Manette;
import jeu.monstres.Monstre;
import jeu.partie.Dialogue;
import jeu.partie.Orateur;
import jeu.partie.Partie;
import jeu.persos.Joueur;

/** « Mèche courte » : le spécial de Mira colle des charges sur le pont ; à la dernière, tout saute, avec la horde. */
public class Charges extends Regle implements Regle.Special {
    private static final double RIVE_G = 150, RIVE_D = 84, HAUT = 20, BAS = 384;
    private static final class Vol { int i; double x0, y0, x, y, t; }
    private static final class Eclat { double x, y, vx, vy, age, duree; boolean eau; }
    private final List<Vol> vols = new ArrayList<>();
    private final List<Eclat> eclats = new ArrayList<>();
    private int posees;
    private double compte = -1, chute = -1;
    private boolean dit;

    private static double droite() { return Partie.largeurDecor("pont", Monde.largeur) - RIVE_D; }
    private int nombre() { return (int) d.nombre("nombre"); }
    private double[] place(int i) {
        List<Donnees> q = d.liste("places").get(i).liste();
        return new double[] { RIVE_G + (Monde.largeur - RIVE_D - RIVE_G) * q.get(0).nombre(), q.get(1).texte().equals("haut") ? 112 : 292 };
    }

    @Override public Special special() { return this; }
    @Override public int victimes() { return (int) mode("kills"); }
    @Override public boolean possible() { return !m.termine() && compte < 0 && posees + vols.size() < nombre(); }
    @Override public void activer() {
        Vol v = new Vol();
        v.i = posees + vols.size();
        v.x0 = Joueur.X + Joueur.CANON_X; v.y0 = p.joueur.y + Joueur.CANON_Y;
        v.x = place(v.i)[0]; v.y = place(v.i)[1];
        vols.add(v);
        p.joueur.animTir = 0.3;
        Son.effet("grenade");
    }

    @Override public boolean maj(double dt) {
        for (Vol v : List.copyOf(vols)) {
            if ((v.t += dt) < 0.7) continue;
            vols.remove(v);
            Son.effet("coupBloque");   // elle se colle au béton
            m.dire(Orateur.MIRA, d.liste("repliques").get(v.i).texte());
            if (++posees >= nombre()) { compte = 0; Son.effet("bipCharge"); }
        }
        if (compte < 0) return false;
        compte += dt;
        if (chute < 0 && compte >= d.nombre("compte")) sauter();
        if (chute < 0) return true;
        chute += dt;
        for (Eclat e : eclats) { e.x += e.vx * dt; e.y += e.vy * dt; e.vy += 300 * dt; e.age += dt; }
        eclats.removeIf(e -> e.age >= e.duree);
        if (chute > 2 && !dit) {
            dit = true;
            m.taire();
            m.raconter(Dialogue.Replique.toutes(d.de("boum")), () -> m.terminer(true));
        }
        return true;
    }
    private void eclater(double x, double y, double large, double bas, double haut, double duree, boolean eau) {
        Eclat e = new Eclat();
        e.x = x; e.y = y; e.vx = (Math.random() - 0.5) * large; e.vy = -bas - Math.random() * (haut - bas); e.duree = duree; e.eau = eau;
        eclats.add(e);
    }
    private void sauter() {
        chute = 0;
        Son.effet("explosion");
        Son.effet("eclatement");
        p.secouer(6);
        Manette.vibrer(1, 400);
        for (int i = 0; i < nombre(); i++) for (int k = 0; k < 18; k++) eclater(place(i)[0], place(i)[1], 260, 60, 260, Monde.hasard(0.8, 1.4), k % 3 == 0);
        for (Monstre z : p.monstres) for (int k = 0; k < 4; k++) eclater(z.cx(), z.y + z.taille * 0.7, 80, 80, 200, 0.7, true);   // la horde tombe à l'eau
        p.monstres.clear();
        m.taire();
    }
    @Override public boolean finale() { return chute >= 0; }
    @Override public boolean tue(Monstre z) { return true; }
    @Override public String hud() { return "💣 Charges : " + posees + " / " + nombre() + (compte >= 0 ? " · ÇA VA SAUTER !" : ""); }
    @Override public String resume() { return "Poser " + nombre() + " charges sur le pont, puis le faire sauter"; }

    /* ---------- Le pont ---------- */
    @Override public void dessinerSol(Graphics2D g) {
        double t = p.temps;
        eau(g, t);
        Decors.poser(g, Decors.JEEP, -8, 300);   // en panne, et qui fume
        for (int k = 0; k < 4; k++) { double a = (t * 0.7 + k / 4.0) % 1; alpha(g, 0.5 * (1 - a)); pave(g, 62 + Math.sin(t * 2 + k) * 3 + a * 6, 330 - a * 34, 3 + a * 4, 3 + a * 4, "#9a9a9a"); }
        alpha(g, 1);
        if (chute >= 0) { effondrement(g, t); return; }
        double vitesse = compte < 0 ? 2 : 4 + compte * 8;
        for (int i = 0; i < posees; i++) charge(g, place(i)[0], place(i)[1], (int) (t * vitesse + i) % 2 == 0);
    }
    @Override public void dessinerDessus(Graphics2D g) {
        for (Vol v : vols) { double k = Math.min(1, v.t / 0.7); charge(g, v.x0 + (v.x - v.x0) * k, v.y0 + (v.y - v.y0) * k - Math.sin(k * Math.PI) * 60, true); }
    }
    private void charge(Graphics2D g, double x, double y, boolean allume) {
        AffineTransform avant = g.getTransform();
        g.translate(Math.round(x), Math.round(y));
        if (allume) { alpha(g, 0.35); couleur(g, "#ff3a2a"); ovale(g, 0, 0, 17, 17); alpha(g, 1); }
        g.scale(1.2, 1.2);
        Decors.bombe(g, 0, 0, p.temps);
        rect(g, -2, -2, 4, 4, allume ? "#ff3a2a" : "#5a1a14");
        g.setTransform(avant);
    }
    /** La rivière, de part et d'autre du tablier : des filets de courant, des reflets, et l'écume contre les piles. */
    private static void eau(Graphics2D g, double t) {
        double xG = RIVE_G, xD = droite(), l = xD - xG;
        Shape cadre = g.getClip();
        for (double[] bord : new double[][] { { 0, HAUT - 1 }, { BAS + 1, Monde.HAUTEUR } }) {
            double y0 = bord[0], h = Math.max(1, bord[1] - y0);
            g.clip(new Rectangle2D.Double(xG, y0, l, h));
            alpha(g, 0.55);
            for (int k = 0; k < l / 9; k++) {
                double lg = 6 + k * 7 % 18;
                pave(g, xG - lg + (k * 131 + t * (14 + k % 5 * 6)) % (l + lg), y0 + k * 11 % h, lg, 1, k % 4 == 0 ? "#cfe6ea" : k % 2 == 1 ? "#4a8494" : "#1e4652");
            }
            for (int k = 0; k < l / 40; k++) {
                double a = Math.sin(t * 3 + k * 1.7);
                if (a < 0.6) continue;
                alpha(g, (a - 0.6) * 2.5);
                pave(g, xG + (k * 173 + t * 10) % l, y0 + k * 13 % h, 2, 1, "#ffffff");
            }
            g.setClip(cadre);
        }
        for (double x = xG + 70; x < xD - 30; x += 150) for (double y : new double[] { HAUT - 9, BAS + 8 }) for (int k = 0; k < 5; k++) {
            alpha(g, 0.5 + 0.3 * Math.sin(t * 4 + k + x));
            pave(g, x - 6 + k * 4 + Math.sin(t * 2.5 + k) * 2, y + Math.round(Math.sin(t * 3 + k * 2)), 3, 1, "#e8f4f4");
        }
        alpha(g, 1);
    }
    /** Le tablier s'enfonce par blocs, et l'eau reprend sa place. */
    private void effondrement(Graphics2D g, double t) {
        double e = chute, xG = RIVE_G - 20, xD = droite() + 20, l = xD - xG, h = BAS - HAUT;
        alpha(g, Math.min(1, e * 3));
        rect(g, xG, HAUT - 2, l, h + 4, "#2c5e6e");
        for (int k = 0; k < 60; k++) { double lx = 10 + k * 7 % 22; pave(g, xG + (k * 131 + t * (30 + k % 5 * 8)) % (l - lx), HAUT + 4 + k * 53 % (h - 8), lx, 1, k % 3 != 0 ? "#3a7484" : "#cfe6ea"); }
        alpha(g, 1);
        Path2D restes = new Path2D.Double();   // ce qui tient encore aux rives, cassé en dents de scie
        List<double[]> cassures = new ArrayList<>();
        for (double y = HAUT - 2; y < BAS + 2; y += 6) {
            double lG = 14 + Math.round(8 + Math.sin(y * 0.37) * 6 + Math.sin(y * 1.3) * 3), lD = 14 + Math.round(8 + Math.sin(y * 0.29 + 2) * 6 + Math.sin(y * 1.7) * 3);
            restes.append(new Rectangle2D.Double(xG, y, lG, 6), false);
            restes.append(new Rectangle2D.Double(xD - lD, y, lD, 6), false);
            cassures.add(new double[] { xG + lG, y });
            cassures.add(new double[] { xD - 1 - lD, y });
        }
        Shape cadre = g.getClip();
        g.clip(restes);
        Partie.dessinerDecor(g, "pont", Monde.largeur);
        g.setClip(cadre);
        for (double[] c : cassures) rect(g, c[0], c[1], 1, 6, "#3a3a3e");
        if (e > 0.8) for (int k = 0; k < 7; k++) {
            double x = xG + 60 + k * (l - 120) / 7 + (e - 0.8) * (8 + k * 3), y = HAUT + 40 + k * 89 % (h - 80) + Math.sin(t * 2 + k) * 1.5;
            if (k == 3) { pave(g, x, y, 6, 6, "#e86a1a"); pave(g, x + 2, y + 2, 2, 2, "#f0f0e8"); continue; }
            pave(g, x, y, 10 + k % 3 * 4, 5 + k % 2 * 3, k % 2 == 1 ? "#4a4c52" : "#8e8a82");
            pave(g, x - 2, y + 6 + k % 2 * 3, 14 + k % 3 * 4, 1, "#cfe6ea");
        }
        double p1 = Math.min(1, e / 1.3), lb = l / 8;
        AffineTransform avant = g.getTransform();
        for (int b = 0; b < 8; b++) {
            double q = Monde.borner(p1 * 1.4 - b % 3 * 0.15, 0, 1);
            if (q >= 1) continue;
            g.translate(xG + b * lb + lb / 2, (HAUT + BAS) / 2 + q * 20);
            g.rotate((b % 2 == 1 ? 1 : -1) * q * 0.25);
            g.scale(1 - q * 0.5, 1 - q * 0.5);
            alpha(g, 1 - q);
            rect(g, -lb / 2 + 2, -h / 2, lb - 4, h, q > 0.4 ? "#5e5a54" : "#8e8a82");
            g.setTransform(avant);
        }
        for (int i = 0; i < nombre() && e < 0.6; i++) {
            double r = 20 + e * 160;
            alpha(g, 1 - e / 0.6);
            couleur(g, "#ffd060"); ovale(g, place(i)[0], place(i)[1], r, r);
            couleur(g, "#ff7a2a"); ovale(g, place(i)[0], place(i)[1], r * 0.6, r * 0.6);
        }
        for (Eclat c : eclats) { alpha(g, 1 - c.age / c.duree); pave(g, c.x, c.y, 3, 3, c.eau ? "#d8eef0" : "#8e8a82"); }
        alpha(g, (e - 1) * 2);   // le haut des piles qui dépasse
        for (int i = 0; i < nombre(); i++) motif(g, Math.round(place(i)[0]) - 9, Math.round(place(i)[1]) - 6, "-3,12,24,2,d8eef0 0,0,18,12,6e6a62 0,0,18,2,9e9a90 4,-3,4,3,6e6a62 12,-2,3,2,6e6a62");
        alpha(g, 1);
    }
}
