package jeu.persos;

import jeu.base.Son;

class LanceGrenades implements Arme {
    @Override public void tirer(Tirs tirs, Joueur j) {
        Son.effet("grenade");
        tirs.creer(j, Tirs.Sorte.GRENADE, 750, 0, 10, 10, 2).portee = portee();
    }
    @Override public double portee() { return 650; }
    @Override public int cibles() { return 5; }   // (tous ceux qui sont dans le souffle)
}
