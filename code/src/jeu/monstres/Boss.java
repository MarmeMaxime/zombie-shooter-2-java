package jeu.monstres;

import static jeu.base.Dessin.*;
import java.awt.Graphics2D;
import jeu.base.Monde;
import jeu.campagne.Pilote;
import jeu.partie.Partie;

/** Ce que les quatre boss ont en commun. */
public abstract class Boss extends Monstre {
    /** Ce qu'un boss envoie sur le joueur. maj rend false quand c'est fini. */
    public interface Attaque {
        boolean maj(double dt);
        void dessiner(Graphics2D g);
        /** Où et quand elle frappera, pour le pilote de la difficulté Bébé. */
        Pilote.Menace menace();
    }

    public double age;
    /** Lance ce qu'il a à lancer. */
    final void envoyer(Attaque a) { if (p.scenario == null || !p.scenario.deborde()) p.attaques.add(a); }

    Boss(Partie p, Espece e, int pvParBoss, int pvMaximum) {
        super(p, e);
        y = (Monde.HAUTEUR - taille) / 2;
        pv = pvMax = Math.min(pvMaximum, e.pv + pvParBoss * p.bossApparus);   // chacun est plus résistant que le précédent
    }
    /** Ce qui traverse l'écran à hauteur fixe : de haut à bas, son avant à x, et sa longueur. Le perso occupe de 62 à 102, et de 12 à 52 sous son y. */
    static Pilote.Menace traversee(double haut, double bas, double x, double longueur, double vitesse) {
        double v = vitesse * Monde.echelleX;
        return new Pilote.Menace(haut - 52, bas - 12, (x - 102) / v, (x + longueur - 62) / v);
    }
    public String nomAffiche() { return espece.nom; }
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
