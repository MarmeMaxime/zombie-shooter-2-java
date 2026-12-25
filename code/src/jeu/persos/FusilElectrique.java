package jeu.persos;

import jeu.base.Son;

class FusilElectrique implements Arme {
    @Override public void tirer(Tirs tirs, Joueur j) {
        Son.effet("foudre");
        tirs.creer(j, Tirs.Sorte.ECLAIR, 1600, 0, 22, 6, 1);
    }
    @Override public int cibles() { return 3; }
}
