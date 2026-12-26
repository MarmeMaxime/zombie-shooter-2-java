package jeu.monstres;

import java.awt.image.BufferedImage;
import jeu.base.Images;
import jeu.base.Monde;
import jeu.partie.Partie;

/** Il n'avance que dans le noir ; la lumière le fige. */
public class Archiviste extends Monstre {
    private static final BufferedImage[] FIGE = Images.toutes("monstres/archiviste/fige");
    private double age;
    public boolean orage;             // venu avec l'orage du Classique : seuls les éclairs, ou le retour du beau temps, le figent
    Archiviste(Partie p) { super(p, Espece.ARCHIVISTE); }
    /** Sans lumières à éteindre ni orage (au métro, par exemple), il se fige de temps en temps. */
    public boolean fige() { return x < Monde.largeur - 40 && !p.nuit.noire() && (p.enMission() || (orage ? !p.tempete.sombre() : age % 4.5 > 2.5)); }
    @Override void maj(double dt) { age += dt; }
    @Override double vitesseDuMoment() { return fige() ? 0 : vitesse; }
    @Override public BufferedImage[] images() { return fige() ? FIGE : espece.marche; }
    @Override public double rythme() { return fige() ? 0 : 1; }
    @Override public int[][] yeux() { return oeil(26 - new int[] { 0, 1, 2, 3, 3, 1 }[etape % 6], 7); }
}
