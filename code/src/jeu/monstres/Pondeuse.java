package jeu.monstres;

import jeu.base.Monde;
import jeu.base.Son;
import jeu.partie.Partie;

/** Très lente ; au premier tir, elle éclate en trois larves rapides. */
public class Pondeuse extends Monstre {
    Pondeuse(Partie p) { super(p, Espece.PONDEUSE); }
    @Override public void meurt() {
        double centre = (taille - Espece.LARVE.taille) / 2;
        for (int k = 0; k < 3; k++) {
            Monstre l = p.ajouter(Espece.LARVE);
            l.x = x + centre + k * 6;
            l.y = Monde.borner(y + centre + (k - 1) * 30, Monde.Y_MIN + centre, Monde.Y_MAX + centre);
            l.etape = k * 2;
        }
        p.effets.eclaboussure(x + 26, y + 40);
        Son.effet("eclatement");
    }
    @Override Cadavre.Mort mort() { return new Cadavre.Mort(Cadavre.Style.DOS, 26, "#dbe35c", "#c8c28c", "#8fa03a"); }
    @Override public int[][] yeux() { return oeil(new int[] { 29, 32, 29, 34, 31, 36, 32, 31, 30, 30, 35, 31 }[etape % 12], 9); }
}
