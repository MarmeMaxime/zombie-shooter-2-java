package jeu.campagne.regles;

import jeu.base.Monde;
import jeu.monstres.Monstre;

/** Le mur se répare tant que personne n'en approche ; sinon les ouvriers se mettent à l'abri. */
public class Chantier extends Regle {
    private double avance;
    private boolean arret;

    @Override public boolean maj(double dt) {
        double seuil = mode("seuil") * Monde.echelleX;
        arret = p.monstres.stream().anyMatch(z -> z.x < seuil);
        if (!arret) avance = Math.min(1, avance + dt / mode("duree"));
        if (avance >= 1) m.terminer(true);
        return false;
    }
    @Override public boolean tue(Monstre z) { return true; }
    @Override public String hud() { return "🔨 Mur : " + (int) (100 * avance) + " %" + (arret ? " ⏸ à l'abri !" : ""); }
    @Override public String resume() { return "Couvrir la réparation du mur"; }
}
