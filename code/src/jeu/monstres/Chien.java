package jeu.monstres;

import static jeu.base.Dessin.*;
import java.awt.Graphics2D;
import java.awt.geom.QuadCurve2D;
import jeu.base.Monde;
import jeu.base.Son;
import jeu.partie.Partie;

public class Chien extends Monstre {
    private static final int[][] COLLIER = { { 15, 23 }, { 15, 24 }, { 15, 25 }, { 15, 24 }, { 15, 23 }, { 15, 22 }, { 15, 21 }, { 15, 22 } };
    Promeneur maitre;
    double vy = 150;
    private double phase = Math.random();

    Chien(Partie p) { super(p, Espece.CHIEN); }

    @Override void maj(double dt) {
        double yMax = Monde.Y_MAX + 64 - taille;
        if (maitre != null && !p.monstres.contains(maitre)) maitre = null;
        if (maitre != null) {   // en laisse : il va et vient devant le maître
            phase += dt / 1.6;
            x = maitre.x - 72 * Monde.echelleX;
            y = Monde.borner(maitre.y + maitre.taille - taille + 50 * (1 - 4 * Math.abs(phase % 1 - 0.5)), Monde.Y_MIN, yMax);
            return;
        }
        if (Math.random() < dt * 0.6) vy = -vy;
        y += vy * dt;
        if (y < Monde.Y_MIN) { y = Monde.Y_MIN; vy = Math.abs(vy); }
        if (y > yMax) { y = yMax; vy = -Math.abs(vy); }
    }
    @Override double vitesseDuMoment() { return maitre != null ? 0 : vitesse; }
    @Override public double rythme() { return maitre != null ? 0.45 : 1; }
    @Override public void meurt() { if (maitre != null) maitre.chien = null; Son.effet("couinement"); }
    @Override Cadavre.Mort mort() { return new Cadavre.Mort(Cadavre.Style.DOS, 10, "#7a6a52", "#6a1a1a", "#4a3e30"); }
    @Override public int[][] yeux() { return oeil(10, 24); }
    @Override public void dessiner(Graphics2D g) {
        super.dessiner(g);
        if (maitre == null) return;
        int[] m = Promeneur.MAIN[maitre.etape % 6], c = COLLIER[etape % 8];
        double x0 = maitre.x + m[0], y0 = maitre.y + m[1], x1 = x + c[0], y1 = y + c[1];
        couleur(g, "#b8282a");
        trait(g, 1.5);
        g.draw(new QuadCurve2D.Double(x0, y0, (x0 + x1) / 2, Math.max(y0, y1) + 10, x1, y1));
    }
}
