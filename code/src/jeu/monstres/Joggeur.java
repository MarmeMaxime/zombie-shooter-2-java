package jeu.monstres;

import static jeu.base.Dessin.*;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import jeu.base.Images;
import jeu.base.Monde;
import jeu.base.Son;
import jeu.partie.Partie;
import jeu.persos.Joueur;

/** Aligné avec le joueur : il crie, sprinte, puis s'essouffle (jamais en hardcore). */
public class Joggeur extends Monstre {
    private enum Etat { MARCHE, CRI, COURSE, ESSOUFFLE }
    private static final BufferedImage[] COURSE = Images.serie("monstres/joggeur/course", 12), ESSOUFFLE = Images.serie("monstres/joggeur/essouffle", 2);
    private Etat etat = Etat.MARCHE;
    private double chrono, recharge, depart;
    private boolean comptee;

    Joggeur(Partie p) { super(p, Espece.JOGGEUR); }

    @Override void maj(double dt) {
        recharge = Math.max(0, recharge - dt);
        chrono -= dt;
        if (etat == Etat.COURSE && x + taille < Joueur.X) esquivee();   // il a dépassé le joueur sans le toucher
        switch (etat) {
            case MARCHE -> {
                boolean loin = x - (Joueur.X + Joueur.TAILLE) > 140 * Monde.echelleX;
                if (Math.abs(cy() - p.vise(cy()).cy()) < 16 && loin && recharge == 0 && allure == 0 && x < Monde.largeur - 20) { etat = Etat.CRI; chrono = 0.5; Son.effet("cri"); }
            }
            case CRI -> { if (chrono <= 0) { etat = Etat.COURSE; depart = x; comptee = false; } }
            case COURSE -> { if (!p.hardcore && depart - x >= 0.5 * Monde.largeur) { etat = Etat.ESSOUFFLE; chrono = 1.6; esquivee(); } }
            case ESSOUFFLE -> { if (chrono <= 0) { etat = Etat.MARCHE; recharge = 2.5; } }
        }
    }
    /** Une charge esquivée ne compte qu'une fois. */
    private void esquivee() { if (!comptee) { comptee = true; p.suivi.compter("esquives", 1); } }
    @Override public void meurt() { if (etat == Etat.COURSE) p.suivi.compter("sprintsStoppes", 1); }
    @Override double vitesseDuMoment() { return etat == Etat.COURSE ? mode(380, 500) : etat == Etat.MARCHE ? vitesse : 0; }
    @Override public double rythme() { return etat == Etat.COURSE ? 2.5 : 1; }
    @Override public BufferedImage[] images() { return etat == Etat.COURSE ? COURSE : etat == Etat.ESSOUFFLE ? ESSOUFFLE : espece.marche; }
    @Override Cadavre.Mort mort() { return etat == Etat.COURSE ? new Cadavre.Mort(Cadavre.Style.GLISSADE, 12, "#8a0f0f", "#b01818", "#5a0808") : super.mort(); }
    @Override public int[][] yeux() { return etat == Etat.COURSE ? oeil(26, new int[] { 8, 9, 10, 12, 10, 9 }[etape % 6]) : etat == Etat.ESSOUFFLE ? oeil(12, 28 + etape % 2) : oeil(new int[] { 28, 27, 26, 25, 25, 27 }[etape / 2 % 6], 8); }

    @Override public void dessiner(Graphics2D g) {
        BufferedImage img = imageDuMoment();
        if (etat == Etat.COURSE) {   // une traînée derrière lui
            alpha(g, 0.15); image(g, img, x + 22, y, taille, taille);
            alpha(g, 0.3); image(g, img, x + 11, y, taille, taille);
            alpha(g, 1);
        }
        image(g, eclairee(img), x + (etat == Etat.CRI ? (Math.random() - 0.5) * 3 : 0), y, taille, taille);
        if (etat == Etat.CRI) texte(g, "!", x + 26, y - 2, police(24, true, 0), "#ff3333", 0, "#000000");
        if (etat == Etat.ESSOUFFLE) {
            alpha(g, 0.6);
            for (int k = 0; k < 2; k++) { couleur(g, "#ffffff"); ovale(g, x + 7 - (p.horloge * 3.3 + k * 0.5) % 1 * 12, y + 33 - k * 4, 3, 3); }
            alpha(g, 1);
        }
    }
}
