package jeu;

class LanceGrenades implements Arme {
    @Override public void tirer(Tirs tirs, Joueur j) {
        Son.effet("grenade");
        tirs.creer(j, Tirs.Sorte.GRENADE, 750, 0, 10, 10, 2).portee = 650;
    }
}
