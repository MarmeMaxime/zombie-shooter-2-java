package jeu.monstres;

import jeu.partie.Partie;

/** Petite et rapide : elle sort de la Pondeuse. */
public class Larve extends Monstre {
    private static final int[][] YEUX = { { 6, 27 }, { 6, 25 }, { 6, 24 }, { 6, 25 }, { 6, 27 }, { 6, 27 }, { 6, 27 }, { 6, 27 } };
    Larve(Partie p) { super(p, Espece.LARVE); }
    @Override Cadavre.Mort mort() { return new Cadavre.Mort(Cadavre.Style.FACE, 6, "#ece4cc", "#dbe35c", "#b8ab88"); }
    @Override public int[][] yeux() { return oeil(YEUX); }
}
