package jeu.monstres;

import static jeu.base.Dessin.*;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import jeu.base.Images;
import jeu.base.Monde;
import jeu.base.Son;
import jeu.partie.Partie;

/** Hardcore : la Diva s'arrête et chante ; si elle finit son air, une horde accourt. */
public class Chanteuse extends Monstre {
    private static final BufferedImage[] CHANT = Images.serie("monstres/chanteuse/chant", 4);
    private static final int[][] BOUCHE = { { 31, 16 }, { 36, 16 }, { 32, 16 }, { 36, 16 } };
    private static final double DUREE = 4.5;
    private boolean chante;
    private double chrono, recharge;
    private Son.Voix voix;

    Chanteuse(Partie p) { super(p, Espece.CHANTEUSE); }
    public boolean chante() { return chante; }

    @Override void maj(double dt) {
        recharge = Math.max(0, recharge - dt);
        if (!chante) {
            if (x > Monde.largeur * 0.35 && x <= Monde.largeur * 0.55 && recharge == 0 && p.enCours) {
                chante = true;
                chrono = 0;
                etape = 0;
                voix = Son.chanter(DUREE);
            }
            return;
        }
        chrono += dt;
        if (Math.random() < dt * 7) { int[] b = BOUCHE[etape % 4]; p.effets.note(x + b[0], y + b[1]); }
        if (chrono < DUREE) return;
        taire();
        recharge = 9;
        for (int k = 0; k < 5; k++) {
            Monstre h = p.ajouter(Espece.NORMAL);
            h.x = Monde.largeur + k * 26 * Monde.echelleX;
            h.y = Monde.borner(y + (k - 2) * 38, Monde.Y_MIN, Monde.Y_MAX);
        }
        p.secouer(1);
        Son.effet("grognement");
    }
    private void taire() { chante = false; if (voix != null) voix.arreter(); voix = null; }
    @Override double vitesseDuMoment() { return chante ? 0 : vitesse; }
    @Override public BufferedImage[] images() { return chante ? CHANT : espece.marche; }
    @Override public double rythme() { return chante ? 0.6 : 1; }
    @Override public void meurt() { taire(); }
    @Override Cadavre.Mort mort() { return new Cadavre.Mort(Cadavre.Style.DOS, 16, "#7a1a2a", "#e8e0d0", "#6a1a1a"); }
    @Override public int[][] yeux() { return oeil(29, 10); }
    @Override public void dessiner(Graphics2D g) {
        super.dessiner(g);
        if (!chante) return;
        double part = Math.min(1, chrono / DUREE), l = taille - 16;
        rect(g, x + 7, y - 13, l + 2, 6, "#140a14");
        rect(g, x + 8, y - 12, l * part, 4, part > 0.75 && (int) (p.horloge * 8) % 2 == 1 ? "#ffffff" : "#ff6ec7");
    }
}
