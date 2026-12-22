package jeu;

import static jeu.Dessin.*;
import java.awt.Font;
import java.awt.Graphics2D;
import java.awt.geom.AffineTransform;

/** Ce que partagent les menus : le camp animé derrière, et Échap qui ramène au menu principal. */
abstract class Menu implements Ecran {
    final Fenetre f;
    private double t;

    Menu(Fenetre f) { this.f = f; }
    @Override public void dessinerFond(Graphics2D g, double dt) { t += dt; f.fond.dessiner(g, dt, f.perso); }
    @Override public void retour() { f.montrer(new MenuPrincipal(f)); }
    final double temps() { return t; }

    /** Le titre en néon rouge, qui grésille de temps en temps. */
    final void neon(Ui ui, String texte, double x, double y, double taille, double ecart, boolean blanc) {
        Graphics2D g = ui.g;
        Font police = police(taille, true, ecart);
        AffineTransform avant = g.getTransform();
        double q = t % 5 / 5, creux = Math.max(0, 1 - Math.abs(q - 0.20) / 0.02), saut = Math.max(0, 1 - Math.abs(q - 0.63) / 0.01), ombre = taille > 50 ? 4 : 3;
        alpha(g, 1 - 0.6 * creux - 0.3 * saut);
        g.translate(-3 * creux + 4 * saut, 0);
        lueur(g, texte, x, y, police, "#ff0000", 12);
        texte(g, texte, x + ombre, y + ombre, police, blanc ? "#8a0000" : "#3a0000", 0, null);
        if (!blanc) texte(g, texte, x - ombre / 2 + 0.5, y - ombre / 2 + 0.5, police, "#000000", 0, null);
        texte(g, texte, x, y, police, blanc ? "#ffffff" : "#ff2a2a", 0, null);
        alpha(g, 1);
        g.setTransform(avant);
    }
}
