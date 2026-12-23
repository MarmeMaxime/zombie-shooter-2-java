package jeu;

/** Une touche qui appartient à l'un des joueurs : celles du mode à deux (CommandeDuo), et celles de la boxe (CommandeBoxe). */
interface Geste extends Reglable {
    /** 0 : le premier, 1 : le second. */
    int joueur();
    Commande action();
    @Override default boolean souris() { return true; }
}
