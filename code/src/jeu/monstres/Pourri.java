package jeu.monstres;

import jeu.base.Monde;
import jeu.partie.Partie;
import jeu.persos.Joueur;

/** Il tombe au premier tir… mais son buste continue en Rampant (les deux font une seule victime). */
public class Pourri extends Monstre {
    Pourri(Partie p) { super(p, Espece.POURRI); }
    @Override public boolean pasDeCadavre() { return true; }
    @Override public void meurt() {
        Monstre r = p.ajouter(Espece.RAMPANT);
        r.x = x + (taille - r.taille) / 2;
        // Tout en bas, on le remonte juste assez pour que la ligne de tir la plus basse le touche encore
        double yMax = Monde.HAUTEUR - Monde.MARGE_BAS + Joueur.CANON_Y + 10 - 6 - r.taille * 0.58;
        r.y = Math.min(y + taille - r.taille, yMax);
        p.effets.jambes(this);
        for (int k = 0; k < 8; k++) p.effets.eclat(cx(), y + taille * 0.6, (Math.random() - 0.5) * 160, -40 - Math.random() * 120, 0.35, k % 2 == 1 ? "#e8e0c8" : "#6a1a1a");
    }
}
