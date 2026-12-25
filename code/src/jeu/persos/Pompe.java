package jeu.persos;

import jeu.base.Son;

/** Cinq plombs en éventail, de portée limitée. */
class Pompe implements Arme {
    @Override public void tirer(Tirs tirs, Joueur j) {
        Son.effet("pompe");
        for (int i = -2; i <= 2; i++) tirs.creer(j, Tirs.Sorte.PLOMB, 900, Math.toRadians(i * 5), 7, 4, 1).portee = portee();
    }
    @Override public double portee() { return 420; }
    @Override public int cibles() { return 5; }
}
