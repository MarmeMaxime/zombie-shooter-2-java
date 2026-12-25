package jeu.monstres;

import static jeu.base.Dessin.*;
import java.awt.Graphics2D;
import jeu.base.Monde;
import jeu.partie.Partie;

/** Elle se téléporte sur une autre ligne ; un cercle magique annonce où. */
public class MagicalGirl extends Monstre {
    private static final double DELAI = 2, ANNONCE = 0.6;
    private double chrono = DELAI, yCible;
    private boolean annonce;

    MagicalGirl(Partie p) { super(p, Espece.MAGICALGIRL); yCible = y; }

    @Override void maj(double dt) {
        if (x < 300 * Monde.echelleX) { annonce = false; return; }   // trop près du joueur : ce serait injuste
        chrono -= dt;
        if (!annonce && chrono <= ANNONCE) {
            do yCible = Monde.yAuHasard(); while (Math.abs(yCible - y) < 80);
            annonce = true;
        }
        if (chrono <= 0) {
            p.effets.paillettes(x + 32, y + 32);
            y = yCible;
            p.effets.paillettes(x + 32, y + 32);
            annonce = false;
            chrono = DELAI;
        }
    }
    @Override Cadavre.Mort mort() { return new Cadavre.Mort(Cadavre.Style.PAILLETTES, 12, "#ff6ec7", "#ffe14d", "#ffffff"); }
    @Override public int[][] yeux() { return oeilTank(); }

    public void dessinerAnnonce(Graphics2D g) {
        if (!annonce) return;
        double avance = 1 - Math.max(0, chrono) / ANNONCE, cy = yCible + taille - 6;
        alpha(g, (0.6 + 0.4 * avance) * 0.35);
        couleur(g, "#ff6ec7");
        ovale(g, cx(), cy, 30, 9);
        alpha(g, 0.6 + 0.4 * avance);
        contour(g, cx(), cy, 30, 9, 3);
        couleur(g, "#ffe14d");
        for (int k = 0; k < 4; k++) {
            double a = avance * Math.PI * 2 + k * Math.PI / 2;
            etoile(g, cx() + Math.cos(a) * 30, cy + Math.sin(a) * 9 - 6, 5);
        }
        alpha(g, 1);
    }
}
