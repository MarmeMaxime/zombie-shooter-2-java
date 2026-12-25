package jeu.persos;

import jeu.base.Son;

class Fusil implements Arme {
    @Override public void tirer(Tirs tirs, Joueur j) {
        Son.effet("fusil");
        tirs.creer(j, Tirs.Sorte.BALLE, 1200, 0, 25, 10, 1);
    }
}
