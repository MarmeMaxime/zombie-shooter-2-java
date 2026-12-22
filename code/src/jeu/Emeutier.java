package jeu;

/** En tombant, il lâche des cartouches dont la fumée cache les zombies. */
class Emeutier extends Monstre {
    Emeutier(Partie p) { super(p, Espece.EMEUTIER); }
    @Override void meurt() { p.fumee.lacher(x + taille * 0.64, y + taille * 0.55, y + taille - 6, p.hardcore ? 3 : 2); }
    @Override int[][] yeux() { return oeil(28, 8); }
}
