package jeu.monstres;

import jeu.base.Boite;
import jeu.partie.Partie;

public class Rampant extends Monstre {
    Rampant(Partie p) { super(p, Espece.RAMPANT); }
    @Override public Boite corps() { return new Boite(x + taille * 0.12, y + taille * 0.58, taille * 0.76, taille * 0.34); }
    @Override Cadavre.Mort mort() { return new Cadavre.Mort(Cadavre.Style.FACE, 8, "#7a8a5a", "#6a1a1a", "#e8e0c8"); }
    @Override public int[][] yeux() { return oeil(new int[] { 4, 4, 5, 4, 4, 4, 4, 4 }[etape % 8], new int[] { 28, 28, 27, 27, 28, 28, 27, 27 }[etape % 8]); }
}
