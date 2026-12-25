package jeu.monstres;

import static jeu.base.Dessin.*;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import jeu.base.Images;
import jeu.base.Son;
import jeu.partie.Partie;

/** Un seul PV perdu par tir, quelle que soit l'arme ; au 2e tir son bouclier se brise et il fonce. */
public class AntiEmeute extends Monstre {
    private static final BufferedImage[] SANS = Images.serie("monstres/emeute/sans", 12);
    private boolean bouclier = true;
    private int dernierTir = -1;

    AntiEmeute(Partie p) { super(p, Espece.EMEUTE); }

    @Override public double degats(double d, int tir) {
        if (tir == dernierTir) return -1;
        dernierTir = tir;
        return 1;
    }
    @Override public void blesse() {
        if (!bouclier) return;
        double by = y + 12 + Math.random() * 30;
        for (int k = 0; k < 5; k++) p.effets.eclat(x + 15, by, 60 + Math.random() * 120, (Math.random() - 0.5) * 160, 0.2, "#ffe680");
        if (pv > 1) { Son.effet("ricochet"); return; }
        bouclier = false;
        p.effets.bouclier(x + 15, y + 30);
        Son.effet("bouclierBrise");
        p.suivi.compter("bouclierBrises", 1);
    }
    @Override double vitesseDuMoment() { return bouclier ? vitesse : mode(95, 115); }
    @Override public BufferedImage[] images() { return bouclier ? espece.marche : SANS; }
    @Override Cadavre.Mort mort() { return new Cadavre.Mort(Cadavre.Style.DOS, 12, "#8a0f0f", "#b01818", "#5a0808"); }
    @Override public int[][] yeux() { return bouclier ? oeil(24, etape % 6 == 0 || etape % 6 == 5 ? 10 : 11) : oeil(20, new int[] { 10, 11, 12, 14, 13, 11 }[etape % 6]); }
    @Override public void dessiner(Graphics2D g) {
        super.dessiner(g);
        if (!bouclier || pv == pvMax) return;
        couleur(g, "#1e2832");
        trait(g, 1);
        double a = x + 11, b = y + 22;
        ligne(g, a + 1, b, a + 4, b + 6, a + 2, b + 11, a + 5, b + 17);
        ligne(g, a + 4, b + 6, a + 6, b + 4);
    }
}
