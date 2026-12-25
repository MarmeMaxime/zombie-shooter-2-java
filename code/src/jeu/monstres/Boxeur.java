package jeu.monstres;

import static jeu.base.Dessin.*;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import jeu.base.Boite;
import jeu.base.Images;
import jeu.base.Monde;
import jeu.base.Son;
import jeu.partie.Partie;
import jeu.persos.Tirs;

/** Hardcore : il esquive d'un pas de côté un tir qui arrive, puis reste essoufflé 4 s. */
public class Boxeur extends Monstre {
    private static final BufferedImage[] ESQUIVE = Images.serie("monstres/boxeur/esquive", 4);
    private static final double PAS = 56, DUREE = 0.22;
    private double recharge, esquive, de, vers;

    Boxeur(Partie p) { super(p, Espece.BOXEUR); }

    @Override void maj(double dt) {
        recharge = Math.max(0, recharge - dt);
        if (esquive > 0) {
            esquive = Math.max(0, esquive - dt);
            y = de + (vers - de) * Cadavre.lisse(1 - esquive / DUREE);
            return;
        }
        if (recharge > 0) return;
        Boite h = silhouette();
        for (Tirs.Projectile t : p.tirs.projectiles) {
            double ecart = h.x() - (t.x + t.l);
            if (ecart < -4 || ecart >= 190 * Monde.echelleX || t.y + t.h <= h.y() - 4 || t.y >= h.y() + h.h() + 4) continue;
            int sens = t.y + t.h / 2 < cy() ? 1 : -1;
            if (y + sens * PAS < Monde.Y_MIN || y + sens * PAS > Monde.Y_MAX) sens = -sens;
            de = y;
            vers = Monde.borner(y + sens * PAS, Monde.Y_MIN, Monde.Y_MAX);
            esquive = DUREE;
            recharge = 4;
            etape = 0;
            Son.effet("esquive");
            p.suivi.compter("esquivesBoxeur", 1);
            return;
        }
    }
    @Override public BufferedImage[] images() { return esquive > 0 ? ESQUIVE : espece.marche; }
    @Override public int[][] yeux() {
        int[] marche = { 10, 9, 9, 9, 9, 9, 10, 9, 8, 8, 8, 9 };
        int[][] pas = { { 20, 14 }, { 17, 17 }, { 17, 17 }, { 20, 14 } };
        return new int[][] { esquive > 0 ? pas[etape % 4] : new int[] { 24, marche[etape % 12] } };
    }
    @Override public void dessiner(Graphics2D g) {
        super.dessiner(g);
        if (esquive > 0 || recharge <= 0) return;
        for (int k = 0; k < 2; k++) {   // des gouttes de sueur
            double t = (p.horloge * 2.5 + k * 0.5) % 1;
            alpha(g, 1 - t);
            rect(g, x + 30 + k * 8, y + 4 + t * 10, 2, 3, "#9ad4f0");
        }
        alpha(g, 1);
    }
}
