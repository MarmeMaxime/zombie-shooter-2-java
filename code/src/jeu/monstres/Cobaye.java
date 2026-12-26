package jeu.monstres;

import static jeu.base.Dessin.*;
import java.awt.Graphics2D;
import jeu.base.Monde;
import jeu.base.Son;
import jeu.partie.Partie;

/** Rapide, et jamais en ligne droite ; blessé, il enrage et accélère. */
public class Cobaye extends Monstre {
    private double sens = Math.random() < 0.5 ? -1 : 1, virage = Monde.hasard(0.4, 0.9);
    private boolean enrage;
    Cobaye(Partie p) { super(p, Espece.COBAYE); }
    @Override void maj(double dt) {
        if ((virage -= dt) <= 0) { virage = Monde.hasard(0.5, 1.1); sens = -sens; }
        y += sens * (enrage ? 75 : 50) * dt;
        if (y < Monde.Y_MIN) { y = Monde.Y_MIN; sens = 1; }
        if (y > Monde.Y_MAX) { y = Monde.Y_MAX; sens = -1; }
    }
    @Override public void blesse() { if (!enrage) { enrage = true; Son.effet("cri"); } }
    @Override double vitesseDuMoment() { return enrage ? vitesse * 1.4 : vitesse; }
    @Override public double rythme() { return enrage ? 1.6 : 1; }
    @Override public int[][] yeux() { return oeil(27 - new int[] { 0, 1, 2, 3, 3, 1 }[etape % 6], 8); }
    @Override public void dessiner(Graphics2D g) {
        if (enrage) { alpha(g, 0.25 + 0.15 * Math.sin(p.horloge * 18)); couleur(g, "#ff3020"); ovale(g, cx(), cy(), taille * 0.42, taille * 0.5); alpha(g, 1); }
        super.dessiner(g);
    }
}
