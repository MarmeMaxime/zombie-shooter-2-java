package jeu.monstres;

import jeu.partie.Partie;

/** Trois balles pour l'arrêter ; elle est projetée en arrière. */
public class Tank extends Monstre {
    Tank(Partie p) { super(p, Espece.TANK); }
    @Override Cadavre.Mort mort() { return new Cadavre.Mort(Cadavre.Style.DOS, 18, "#8a0f0f", "#b01818", "#5a0808"); }
    @Override public int[][] yeux() { return oeilTank(); }
}
