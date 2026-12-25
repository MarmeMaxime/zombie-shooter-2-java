package jeu.monstres;

import jeu.partie.Partie;

/** Petite et rapide : elle sort de la Pondeuse. */
public class Larve extends Monstre {
    Larve(Partie p) { super(p, Espece.LARVE); }
    @Override Cadavre.Mort mort() { return new Cadavre.Mort(Cadavre.Style.FACE, 6, "#ece4cc", "#dbe35c", "#b8ab88"); }
    @Override public int[][] yeux() { return oeil(7, 28); }
}
