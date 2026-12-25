package jeu.monstres;

import jeu.partie.Partie;

/** Le modèle de base : il marche tout droit. */
public class Zombie extends Monstre {
    public Zombie(Partie p) { super(p, Espece.NORMAL); }
}
