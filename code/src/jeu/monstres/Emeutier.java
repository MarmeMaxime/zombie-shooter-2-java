package jeu.monstres;

import jeu.partie.Partie;

/** En tombant, il lâche des cartouches dont la fumée cache les zombies. */
public class Emeutier extends Monstre {
    Emeutier(Partie p) { super(p, Espece.EMEUTIER); }
    @Override public void meurt() { p.fumee.lacher(x + taille * 0.64, y + taille * 0.55, y + taille - 6, p.hardcore ? 3 : 2); }
    @Override public int[][] yeux() { return oeil(28, 8); }
}
