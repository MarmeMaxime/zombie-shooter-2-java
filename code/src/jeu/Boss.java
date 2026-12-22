package jeu;

import static jeu.Dessin.*;
import java.awt.Graphics2D;

/** Ce que les quatre boss ont en commun. */
abstract class Boss extends Monstre {
    /** Ce qu'un boss envoie sur le joueur. maj rend false quand c'est fini. */
    interface Attaque {
        boolean maj(double dt);
        void dessiner(Graphics2D g);
    }

    double age;

    Boss(Partie p, Espece e, int pvParBoss, int pvMaximum) {
        super(p, e);
        y = (Monde.HAUTEUR - taille) / 2;
        pv = pvMax = Math.min(pvMaximum, e.pv + pvParBoss * p.bossApparus);   // chacun est plus résistant que le précédent
    }
    String nomAffiche() { return espece.nom; }
    boolean moitie() { return pv <= pvMax * 0.5; }

    final void suivreJoueur(double cible, double v, double dt) {
        cible = Monde.borner(cible, -10, Monde.HAUTEUR - taille + 10);
        y += Math.signum(cible - y) * Math.min(Math.abs(cible - y), v * dt);
    }
    // Il avance jusqu'à sa place, attend, puis avance pour de bon quand il est en colère
    final double avanceJusquaSaPlace(double colere, double vitesseColere) { return age >= colere ? vitesseColere : x > Monde.largeur * 0.55 ? vitesse : 0; }
    final void rougeoyer(Graphics2D g, String c) {
        alpha(g, 0.25 + 0.15 * Math.sin(p.horloge * 8));
        couleur(g, c);
        ovale(g, cx(), y + taille * 0.55, taille * 0.36, taille * 0.5);
        alpha(g, 1);
    }
}
