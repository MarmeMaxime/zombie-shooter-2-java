package jeu.campagne.regles;

import static jeu.base.Dessin.*;
import java.awt.Graphics2D;
import jeu.base.Images;

/** Les objets posés dans une mission. */
final class Objet {
    static void dessiner(Graphics2D g, String nom, double x, double y, double l, double h) { image(g, Images.une("campagne/objets/" + nom), x, y, l, h); }
    private Objet() { }
}
