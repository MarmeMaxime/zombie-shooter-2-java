package jeu.monstres;

import static jeu.base.Dessin.*;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import jeu.base.Boite;
import jeu.base.Images;
import jeu.base.Monde;
import jeu.base.Son;
import jeu.campagne.Pilote;
import jeu.partie.Partie;

/** Crache de l'acide sur la ligne du joueur et invoque des zombies. */
public class Mastodonte extends Boss {
    private static final BufferedImage[] CHARGE = Images.serie("monstres/mastodonte/charge", 8);
    private static final int[][] YEUX = { { 23, 41 }, { 24, 40 }, { 24, 42 }, { 23, 43 }, { 23, 41 }, { 23, 41 }, { 22, 44 }, { 22, 44 } },
        YEUX_CHARGE = { { 23, 42 }, { 24, 39 }, { 23, 43 }, { 24, 41 }, { 23, 42 }, { 23, 40 }, { 22, 44 }, { 23, 42 } };
    private double chronoCrachat = 2.7, chronoInvocation = 3.25, second;
    private boolean charge;

    Mastodonte(Partie p) { super(p, Espece.MASTODONTE, 5, 36); }

    private void cracher() {
        envoyer(new Attaque() {
            double cx = x + 10;
            final double cy = p.vise(cy()).cy() - 8;
            @Override public boolean maj(double dt) {
                cx -= 290 * Monde.echelleX * dt;
                if (p.frapper(new Boite(cx, cy, 16, 16))) return false;
                return cx + 16 > 0;
            }
            @Override public Pilote.Menace menace() { return traversee(cy, cy + 16, cx, 16, 290); }
            @Override public void dessiner(Graphics2D g) {
                alpha(g, 0.4); rect(g, cx + 14, cy + 5, 14, 6, "#7dff3a"); alpha(g, 1);
                ovale(g, cx + 8, cy + 8, 10, 7);
                couleur(g, "#1f5a0a"); contour(g, cx + 8, cy + 8, 10, 7, 2);
            }
        });
        Son.effet("crachat");
    }
    @Override void maj(double dt) {
        if (second > 0 && (second -= dt) <= 0) cracher();
        chronoCrachat -= dt;
        charge = chronoCrachat <= 0.6 || second > 0;
        if (chronoCrachat <= 0) { chronoCrachat = 2.7; cracher(); if (moitie()) second = 0.5; }
        if ((chronoInvocation -= dt) <= 0) {
            chronoInvocation = 6.5;
            for (double d : new double[] { -40, taille - 24 }) {
                Monstre z = p.ajouter(Espece.NORMAL);
                z.x = x + 30;
                z.y = Monde.borner(y + d, Monde.Y_MIN, Monde.Y_MAX);
            }
        }
    }
    @Override Cadavre.Mort mort() { return new Cadavre.Mort(Cadavre.Style.COLOSSE, 60, "#6a8a2a", "#8fa83e", "#3a5a1a"); }
    @Override public int[][] yeux() { return oeil(charge ? YEUX_CHARGE : YEUX); }
    @Override public void dessiner(Graphics2D g) {
        double t = charge ? taille * (1 + 0.05 * Math.sin(p.horloge * 25)) : taille;
        if (charge) {
            alpha(g, 0.35 + 0.2 * Math.sin(p.horloge * 16));
            couleur(g, "#b8ff4a");
            ovale(g, x + taille * 0.14, y + taille * 0.45, 22, 16);
            alpha(g, 1);
        }
        image(g, eclairee((charge ? CHARGE : espece.marche)[etape]), x - (t - taille) / 2, y - (t - taille), t, t);
    }
}
