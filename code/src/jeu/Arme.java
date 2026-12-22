package jeu;

/** Une arme sait faire une chose : créer ses projectiles. Chaque personnage a la sienne (Perso). */
interface Arme {
    void tirer(Tirs tirs, Joueur j);
}
