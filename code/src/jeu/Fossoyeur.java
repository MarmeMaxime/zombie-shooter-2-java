package jeu;

import static jeu.Dessin.*;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;

/** Jette des pelletées là où est le joueur et creuse des tombes. */
class Fossoyeur extends Boss {
    private static final BufferedImage[] LANCER = Images.serie("monstres/fossoyeur/lancer", 4);
    private static final double RAYON = 38;
    private double pelletee = 2.5, seconde, tombes = 3.5, lancer;

    Fossoyeur(Partie p) { super(p, Espece.FOSSOYEUR, 5, 46); }

    private void jeter() {
        lancer = 0.4;
        etape = 0;
        p.attaques.add(new Attaque() {
            final double x0 = x + 20, y0 = y + 30, x1 = p.joueur.cx(), y1 = p.joueur.cy();
            double t;
            @Override public boolean maj(double dt) {
                if ((t += dt) < 1) return true;
                Son.effet("impactTerre");
                if (Math.hypot((p.joueur.cx() - x1) / Monde.echelleX, p.joueur.cy() - y1) < RAYON + 14) p.perdreVie();
                return false;
            }
            @Override public void dessiner(Graphics2D g) {
                alpha(g, (0.35 + 0.45 * t) * 0.35);
                couleur(g, "#5a4026"); ovale(g, x1, y1 + 18, RAYON * Monde.echelleX, RAYON * 0.45);
                alpha(g, 0.35 + 0.45 * t);
                couleur(g, "#ff3a3a"); contour(g, x1, y1 + 18, RAYON * Monde.echelleX, RAYON * 0.45, 2);
                alpha(g, 1);
                double mx = x0 + (x1 - x0) * t, my = y0 + (y1 - y0) * t - Math.sin(t * Math.PI) * 120;
                couleur(g, "#5a4026"); ovale(g, mx, my, 7, 7);
                couleur(g, "#2a1a0c"); contour(g, mx, my, 7, 7, 2);
            }
        });
        Son.effet("pelletee");
    }
    @Override void maj(double dt) {
        age += dt;
        lancer = Math.max(0, lancer - dt);
        suivreJoueur(p.joueur.cy() - taille / 2, 30, dt);
        if (seconde > 0 && (seconde -= dt) <= 0) jeter();
        if ((pelletee -= dt) <= 0) { pelletee = 2.5; jeter(); if (moitie()) seconde = 0.5; }
        if ((tombes -= dt) <= 0) {
            tombes = 7;
            for (int k = 0; k < 3; k++) {
                Monstre t = p.ajouter(Espece.TOMBE);
                t.x = Monde.largeur * Monde.hasard(0.32, 0.57);
                t.y = Monde.MARGE_HAUT + 16 + Math.random() * 300;
            }
            Son.effet("tombe");
        }
    }
    @Override double vitesseDuMoment() { return avanceJusquaSaPlace(45, 28); }
    @Override BufferedImage[] images() { return lancer > 0 ? LANCER : espece.marche; }
    @Override Cadavre.Mort mort() { return new Cadavre.Mort(Cadavre.Style.COLOSSE, 50, "#5a4026", "#2f2b38", "#9aa6a0"); }
    @Override int[][] yeux() { return lancer > 0 && etape == 1 ? new int[0][] : oeil(55, 29 + (lancer > 0 || etape % 4 < 2 ? 0 : 2)); }
    @Override void dessiner(Graphics2D g) { if (age >= 45) rougeoyer(g, "#ff3a3a"); super.dessiner(g); }
}
