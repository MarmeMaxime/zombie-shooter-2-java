package jeu.persos;

/** Une arme sait faire une chose : créer ses projectiles. Chaque personnage a la sienne (Perso). */
interface Arme {
    void tirer(Tirs tirs, Joueur j);
    /** Jusqu'où va un tir (tout l'écran, sauf mention contraire), et combien de zombies il peut toucher : pour la fiche du perso. */
    default double portee() { return Double.POSITIVE_INFINITY; }
    default int cibles() { return 1; }
}
