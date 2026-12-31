package jeu.monstres;

import static jeu.base.Dessin.*;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import jeu.base.Images;
import jeu.base.Monde;
import jeu.base.Son;
import jeu.campagne.Pilote;
import jeu.partie.Partie;
import jeu.persos.Joueur;

/** Jette des pelletées là où est le joueur et creuse des tombes. */
public class Fossoyeur extends Boss {
    private static final BufferedImage[] LANCER = Images.serie("monstres/fossoyeur/lancer", 4);
    private static final double RAYON = 38, PIEDS_X = -16, PIEDS_Y = 27;   // du milieu de son image à ses pieds (le fusil prend la moitié droite)
    private static final int[][] YEUX = { { 48, 20 }, { 49, 20 }, { 49, 23 }, { 48, 22 }, { 48, 21 }, { 48, 21 }, { 47, 23 }, { 47, 22 } }, YEUX_LANCER = { { 57, 22 }, { 59, 22 }, { 49, 24 }, { 47, 25 } };
    private double pelletee = 2.5, seconde, tombes = 3.5, lancer;

    Fossoyeur(Partie p) { super(p, Espece.FOSSOYEUR, 5, 46); }

    private void jeter() {
        lancer = 0.4;
        etape = 0;
        Joueur vise = p.vise(cy());
        envoyer(new Attaque() {
            final double x0 = x + 20, y0 = y + 30, x1 = vise.cx() + PIEDS_X, y1 = vise.cy() + PIEDS_Y;
            double t;
            @Override public boolean maj(double dt) {
                if ((t += dt) < 1) return true;
                Son.effet("impactTerre");
                p.frapper(j -> Math.hypot((j.cx() + PIEDS_X - x1) / Monde.echelleX, j.cy() + PIEDS_Y - y1) < RAYON);   // les pieds dans le cercle, et rien d'autre
                return false;
            }
            @Override public Pilote.Menace menace() { double y = y1 - PIEDS_Y - Joueur.TAILLE / 2; return new Pilote.Menace(y - RAYON, y + RAYON, 1 - t, 1 - t); }
            @Override public void dessiner(Graphics2D g) {
                alpha(g, (0.35 + 0.45 * t) * 0.35);
                couleur(g, "#5a4026"); ovale(g, x1, y1, RAYON * Monde.echelleX, RAYON);
                alpha(g, 0.35 + 0.45 * t);
                couleur(g, "#ff3a3a"); contour(g, x1, y1, RAYON * Monde.echelleX, RAYON, 2);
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
        suivreJoueur(p.vise(cy()).cy() - taille / 2, 30, dt);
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
    @Override public BufferedImage[] images() { return lancer > 0 ? LANCER : espece.marche; }
    @Override Cadavre.Mort mort() { return new Cadavre.Mort(Cadavre.Style.COLOSSE, 50, "#5a4026", "#2f2b38", "#9aa6a0"); }
    @Override public int[][] yeux() { return oeil(lancer > 0 ? YEUX_LANCER : YEUX); }
    @Override public void dessiner(Graphics2D g) { if (age >= 45) rougeoyer(g, "#ff3a3a"); super.dessiner(g); }
}
